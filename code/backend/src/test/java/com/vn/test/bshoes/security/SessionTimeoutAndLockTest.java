package com.vn.test.bshoes.security;

import com.vn.test.bshoes.controller.AuthController;
import com.vn.test.bshoes.dto.KhachHangDto;
import com.vn.test.bshoes.dto.LoginRequest;
import com.vn.test.bshoes.dto.LoginResponse;
import com.vn.test.bshoes.service.AuthService;
import com.vn.test.bshoes.service.KhachHangService;
import com.vn.test.bshoes.service.LoginLockService;
import com.vn.test.bshoes.service.NhatKyThaoTacService;
import com.vn.test.bshoes.service.QuenMatKhauService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * UC-AD-66: Kiểm thử khóa đăng nhập khi sai 5 lần và hết hạn phiên không hoạt động.
 */
class SessionTimeoutAndLockTest {

    private MutableClock clock;
    private LoginLockService loginLockService;
    private SessionRegistry sessions;
    private AuthService authService;
    private KhachHangService khachService;
    private QuenMatKhauService quenMatKhauService;
    private NhatKyThaoTacService nhatKyThaoTacService;
    private AuthController authController;

    static class MutableClock extends Clock {
        private final AtomicReference<Instant> now;
        private final ZoneId zone;

        MutableClock(Instant start, ZoneId zone) {
            this.now = new AtomicReference<>(start);
            this.zone = zone;
        }

        @Override public ZoneId getZone() { return zone; }
        @Override public Clock withZone(ZoneId zone) { return new MutableClock(now.get(), zone); }
        @Override public Instant instant() { return now.get(); }

        public void advance(Duration duration) {
            now.updateAndGet(i -> i.plus(duration));
        }
    }

    @BeforeEach
    void setUp() {
        clock = new MutableClock(Instant.parse("2026-10-29T10:00:00Z"), ZoneId.of("UTC"));
        loginLockService = new LoginLockService(clock);
        sessions = new SessionRegistry(Duration.ofMinutes(30), clock);
        authService = mock(AuthService.class);
        khachService = mock(KhachHangService.class);
        quenMatKhauService = mock(QuenMatKhauService.class);
        nhatKyThaoTacService = mock(NhatKyThaoTacService.class);

        authController = new AuthController(
                authService,
                khachService,
                sessions,
                quenMatKhauService,
                loginLockService,
                nhatKyThaoTacService
        );
    }

    @Test
    @DisplayName("Nhân viên nhập sai mật khẩu 5 lần thì tài khoản bị khóa tạm thời 15 phút")
    void nhanVien_nhapSai5Lan_khoaTaiKhoan() {
        when(authService.login(anyString(), anyString())).thenReturn(null);

        LoginRequest req = new LoginRequest("admin", "wrong_pass");

        // 4 lần đầu: trả 401 kèm số lần thử còn lại
        for (int i = 1; i <= 4; i++) {
            ResponseEntity<?> res = authController.login(req);
            assertThat(res.getStatusCode().value()).isEqualTo(401);
            Map<?, ?> body = (Map<?, ?>) res.getBody();
            assertThat(body.get("message").toString()).contains("Còn " + (5 - i) + " lần thử");
        }

        // Lần thứ 5: bị khóa (HTTP 423 Locked)
        ResponseEntity<?> res5 = authController.login(req);
        assertThat(res5.getStatusCode().value()).isEqualTo(423);
        Map<?, ?> body5 = (Map<?, ?>) res5.getBody();
        assertThat(body5.get("locked")).isEqualTo(true);
        assertThat(body5.get("message").toString()).contains("tạm khóa 15 phút");

        // Lần thứ 6 (khi đang bị khóa): bị chặn ngay trước cả khi gọi authService
        reset(authService);
        ResponseEntity<?> res6 = authController.login(req);
        assertThat(res6.getStatusCode().value()).isEqualTo(423);
        verify(authService, never()).login(anyString(), anyString());

        // Ghi log kiểm toán cho việc khóa tài khoản
        verify(nhatKyThaoTacService, atLeastOnce()).ghiLog(eq("Hệ thống"), eq("KHOA_TAI_KHOAN"), eq("NHAN_VIEN"), eq("admin"), isNull(), anyString(), anyString());
    }

    @Test
    @DisplayName("Sau 15 phút tài khoản tự động được mở khóa")
    void sau15Phut_tuDongMoKhoa() {
        when(authService.login("admin", "wrong")).thenReturn(null);
        LoginRequest req = new LoginRequest("admin", "wrong");

        for (int i = 0; i < 5; i++) {
            authController.login(req);
        }
        assertThat(loginLockService.isLocked("admin")).isTrue();

        // Tiến thời gian 16 phút
        clock.advance(Duration.ofMinutes(16));
        assertThat(loginLockService.isLocked("admin")).isFalse();

        // Bây giờ đăng nhập đúng thì thành công
        LoginResponse okResp = new LoginResponse(1, "NV01", "Admin", "Quản trị viên", 1, "*");
        when(authService.login("admin", "correct")).thenReturn(okResp);

        ResponseEntity<?> res = authController.login(new LoginRequest("admin", "correct"));
        assertThat(res.getStatusCode().value()).isEqualTo(200);
        assertThat(loginLockService.getFailedCount("admin")).isEqualTo(0);
    }

    @Test
    @DisplayName("Đăng nhập thành công xóa bỏ số lần sai trước đó")
    void dangNhapThanhCong_resetSoLanSai() {
        when(authService.login("admin", "wrong")).thenReturn(null);
        LoginRequest wrongReq = new LoginRequest("admin", "wrong");

        // Sai 3 lần
        authController.login(wrongReq);
        authController.login(wrongReq);
        authController.login(wrongReq);
        assertThat(loginLockService.getFailedCount("admin")).isEqualTo(3);

        // Lần 4 đúng
        LoginResponse okResp = new LoginResponse(1, "NV01", "Admin", "Quản trị viên", 1, "*");
        when(authService.login("admin", "correct")).thenReturn(okResp);
        ResponseEntity<?> res = authController.login(new LoginRequest("admin", "correct"));
        assertThat(res.getStatusCode().value()).isEqualTo(200);

        // Số lần sai đã reset về 0
        assertThat(loginLockService.getFailedCount("admin")).isEqualTo(0);
    }

    @Test
    @DisplayName("Khách hàng nhập sai 5 lần cũng bị khóa tạm 15 phút")
    void khachHang_nhapSai5Lan_khoaTaiKhoan() {
        when(khachService.login(anyString(), anyString())).thenReturn(null);
        LoginRequest req = new LoginRequest("khach@gmail.com", "wrong");

        for (int i = 1; i <= 5; i++) {
            authController.loginKhach(req);
        }
        assertThat(loginLockService.isLocked("khach@gmail.com")).isTrue();

        ResponseEntity<?> res6 = authController.loginKhach(req);
        assertThat(res6.getStatusCode().value()).isEqualTo(423);
        verify(khachService, times(5)).login(anyString(), anyString());
    }

    @Test
    @DisplayName("Token phiên hết hạn sau 30 phút không hoạt động (idle timeout)")
    void phien_hetHanSauIdleTimeout() {
        String token = sessions.create(1, "NV01", "Admin", "Quản trị viên", "*");
        assertThat(sessions.get(token)).isNotNull();

        // 10 phút sau: hoạt động tiếp -> phiên vẫn còn và được gia hạn lastSeen
        clock.advance(Duration.ofMinutes(10));
        assertThat(sessions.get(token)).isNotNull();

        // Thêm 20 phút sau (tổng 20 phút kể từ lần cuối): vẫn còn
        clock.advance(Duration.ofMinutes(20));
        assertThat(sessions.get(token)).isNotNull();

        // Sau đó không hoạt động trong 31 phút (> idle timeout 30 phút)
        clock.advance(Duration.ofMinutes(31));

        // Phiên đã hết hạn, trả về null
        assertThat(sessions.get(token)).isNull();
    }

    @Test
    @DisplayName("Phiên khách hàng cũng tự hết hạn sau 30 phút không hoạt động")
    void phienKhach_hetHanSauIdleTimeout() {
        String token = sessions.createKhach(10, "KH001", "Khách Demo");
        assertThat(sessions.getKhach(token)).isNotNull();

        clock.advance(Duration.ofMinutes(31));
        assertThat(sessions.getKhach(token)).isNull();
    }
}
