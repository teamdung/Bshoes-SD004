package com.vn.test.bshoes.security;

import com.vn.test.bshoes.controller.AuthController;
import com.vn.test.bshoes.dto.KhachHangDto;
import com.vn.test.bshoes.dto.LoginRequest;
import com.vn.test.bshoes.service.AuthService;
import com.vn.test.bshoes.service.KhachHangService;
import com.vn.test.bshoes.service.LoginLockService;
import com.vn.test.bshoes.service.NhatKyThaoTacService;
import com.vn.test.bshoes.service.QuenMatKhauService;
import com.vn.test.bshoes.service.TrangThaiTaiKhoan;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Thông báo đăng nhập (Dũng chốt 08/12/2026), cho cả nhân viên và khách:
 *  sai tài khoản → "Tài khoản không tồn tại"; tài khoản đã tắt → báo đã tắt dù mật khẩu đúng hay sai;
 *  đúng tài khoản sai mật khẩu → "Sai mật khẩu" (đếm lượt khóa tạm). Hai trường hợp đầu không kiểm mật khẩu, không đếm lượt.
 */
class ThongBaoDangNhapTest {

    LoginLockService lock;
    AuthService nv;
    KhachHangService khach;
    AuthController c;

    @BeforeEach
    void setUp() {
        lock = new LoginLockService(Clock.systemUTC());
        nv = mock(AuthService.class);
        khach = mock(KhachHangService.class);
        c = new AuthController(nv, khach, new SessionRegistry(Duration.ofMinutes(30), Clock.systemUTC()),
                mock(QuenMatKhauService.class), lock, mock(NhatKyThaoTacService.class));
    }

    static String msg(ResponseEntity<?> r) {
        return String.valueOf(((Map<?, ?>) r.getBody()).get("message"));
    }

    @Test
    @DisplayName("Nhân viên: sai tài khoản → Tài khoản không tồn tại (401), không kiểm mật khẩu, không đếm lượt")
    void nvKhongTonTai() {
        when(nv.trangThaiTaiKhoan("khongco")).thenReturn(TrangThaiTaiKhoan.KHONG_TON_TAI);
        ResponseEntity<?> r = c.login(new LoginRequest("khongco", "123456"));
        assertThat(r.getStatusCode().value()).isEqualTo(401);
        assertThat(msg(r)).isEqualTo("Tài khoản không tồn tại.");
        verify(nv, never()).login(anyString(), anyString());
        assertThat(lock.recordFailure("khongco")).isEqualTo(1);
    }

    @Test
    @DisplayName("Nhân viên: tài khoản đã tắt → báo đã tắt (403) dù mật khẩu đúng hay sai")
    void nvDaTat() {
        when(nv.trangThaiTaiKhoan("hieu")).thenReturn(TrangThaiTaiKhoan.DA_TAT);
        for (String mk : new String[]{"123456", "sai"}) {
            ResponseEntity<?> r = c.login(new LoginRequest("hieu", mk));
            assertThat(r.getStatusCode().value()).isEqualTo(403);
            assertThat(msg(r)).contains("Hệ thống đã tắt sử dụng tài khoản");
        }
        verify(nv, never()).login(anyString(), anyString());
    }

    @Test
    @DisplayName("Nhân viên: đúng tài khoản sai mật khẩu → Sai mật khẩu, còn 4 lần thử")
    void nvSaiMatKhau() {
        when(nv.trangThaiTaiKhoan("dung")).thenReturn(TrangThaiTaiKhoan.HOAT_DONG);
        when(nv.login("dung", "sai")).thenReturn(null);
        ResponseEntity<?> r = c.login(new LoginRequest("dung", "sai"));
        assertThat(r.getStatusCode().value()).isEqualTo(401);
        assertThat(msg(r)).startsWith("Sai mật khẩu.").contains("Còn 4 lần thử");
    }

    @Test
    @DisplayName("Khách: 3 trường hợp không tồn tại / đã tắt / sai mật khẩu; đúng hết thì đăng nhập được")
    void khach() {
        when(khach.trangThaiTaiKhoan("0900000000")).thenReturn(TrangThaiTaiKhoan.KHONG_TON_TAI);
        when(khach.trangThaiTaiKhoan("tat@gmail.com")).thenReturn(TrangThaiTaiKhoan.DA_TAT);
        when(khach.trangThaiTaiKhoan("nhathuy")).thenReturn(TrangThaiTaiKhoan.HOAT_DONG);
        when(khach.login("nhathuy", "sai")).thenReturn(null);
        KhachHangDto k = new KhachHangDto();
        k.setId(11); k.setMa("KH011"); k.setTen("Nhật Huy");
        when(khach.login("nhathuy", "123456")).thenReturn(k);

        assertThat(msg(c.loginKhach(new LoginRequest("0900000000", "123456")))).isEqualTo("Tài khoản không tồn tại.");
        ResponseEntity<?> tat = c.loginKhach(new LoginRequest("tat@gmail.com", "bat-ky"));
        assertThat(tat.getStatusCode().value()).isEqualTo(403);
        assertThat(msg(tat)).contains("Hệ thống đã tắt sử dụng tài khoản");
        assertThat(msg(c.loginKhach(new LoginRequest("nhathuy", "sai")))).startsWith("Sai mật khẩu.");
        assertThat(c.loginKhach(new LoginRequest("nhathuy", "123456")).getStatusCode().value()).isEqualTo(200);
    }
}
