package com.vn.test.bshoes.service;

import com.vn.test.bshoes.entity.KhachHang;
import com.vn.test.bshoes.entity.NhanVien;
import com.vn.test.bshoes.repository.KhachHangRepository;
import com.vn.test.bshoes.repository.NhanVienRepository;
import com.vn.test.bshoes.security.SessionRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit test luồng Quên mật khẩu bằng OTP email (UC-AD-46).
 */
class QuenMatKhauServiceTest {

    private KhachHangRepository khachHangRepo;
    private NhanVienRepository nhanVienRepo;
    private EmailService emailService;
    private SessionRegistry sessions;
    private QuenMatKhauService service;

    @BeforeEach
    void setUp() {
        khachHangRepo = mock(KhachHangRepository.class);
        nhanVienRepo = mock(NhanVienRepository.class);
        emailService = mock(EmailService.class);
        sessions = mock(SessionRegistry.class);
        service = new QuenMatKhauService(khachHangRepo, nhanVienRepo, emailService, sessions);
    }

    @Test
    @DisplayName("Email không tồn tại vẫn trả cùng một thông báo chung (không lộ thông tin tài khoản)")
    void emailKhongTonTai_vanBaoThanhCong() {
        when(khachHangRepo.findActiveByEmail("la@gmail.com")).thenReturn(null);

        Map<String, Object> res = service.guiOtp("la@gmail.com", "KHACH");

        assertThat(res.get("ok")).isEqualTo(true);
        assertThat(res.get("message")).toString().contains("Nếu email tồn tại trong hệ thống");
        // Không gửi email nếu tài khoản không có thật
        verify(emailService, never()).gui(anyString(), anyString(), anyString());
        // Không lưu OTP
        assertThat(service.getOtpEntryForTesting("KHACH", "la@gmail.com")).isNull();
    }

    @Test
    @DisplayName("Email khách có thật: tạo OTP, lưu mã đã hash, gửi email")
    void emailKhachTonTai_taoOtpVaGuiEmail() {
        KhachHang kh = new KhachHang();
        kh.setId(10);
        kh.setTenKhachHang("Nguyễn Văn An");
        kh.setEmail("an@gmail.com");
        when(khachHangRepo.findActiveByEmail("an@gmail.com")).thenReturn(kh);

        Map<String, Object> res = service.guiOtp("an@gmail.com", "KHACH");

        assertThat(res.get("ok")).isEqualTo(true);

        ArgumentCaptor<String> ndCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService, times(1)).gui(eq("an@gmail.com"), eq("[BShoes] Mã xác nhận đặt lại mật khẩu"), ndCaptor.capture());
        String noiDung = ndCaptor.getValue();
        assertThat(noiDung).contains("Nguyễn Văn An");
        assertThat(noiDung).contains("Khách hàng");

        // Tìm OTP 6 số trong email
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\b(\\d{6})\\b").matcher(noiDung);
        assertThat(m.find()).isTrue();
        String rawOtp = m.group(1);

        // Kiểm tra OTP đã được lưu dưới dạng hash
        var entry = service.getOtpEntryForTesting("KHACH", "an@gmail.com");
        assertThat(entry).isNotNull();
        assertThat(entry.hashedOtp()).isNotEqualTo(rawOtp);
        assertThat(entry.hashedOtp()).isEqualTo(QuenMatKhauService.hashOtp("KHACH", "an@gmail.com", rawOtp));
    }

    @Test
    @DisplayName("Đặt lại mật khẩu thành công: băm BCrypt, hủy các phiên cũ, xóa OTP không cho dùng lại")
    void datLaiMatKhau_thanhCong() {
        KhachHang kh = new KhachHang();
        kh.setId(10);
        kh.setTenKhachHang("An");
        kh.setEmail("an@gmail.com");
        kh.setMatKhau("old_pass_hash");
        when(khachHangRepo.findActiveByEmail("an@gmail.com")).thenReturn(kh);

        // Gửi OTP để có mã trong storage
        service.guiOtp("an@gmail.com", "KHACH");
        ArgumentCaptor<String> ndCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).gui(anyString(), anyString(), ndCaptor.capture());
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\b(\\d{6})\\b").matcher(ndCaptor.getValue());
        m.find();
        String rawOtp = m.group(1);

        // Đặt lại mật khẩu với OTP hợp lệ
        Map<String, Object> res = service.datLaiMatKhau("an@gmail.com", "KHACH", rawOtp, "matKhauMoi123");
        assertThat(res.get("ok")).isEqualTo(true);

        // Mật khẩu mới phải được băm bằng BCrypt
        assertThat(kh.getMatKhau()).startsWith("$2");
        assertThat(PasswordHasher.matches("matKhauMoi123", kh.getMatKhau())).isTrue();
        verify(khachHangRepo).save(kh);

        // Hủy mọi phiên cũ của khách hàng 10
        verify(sessions).revokeAllForKhach(10);

        // OTP đã bị xóa -> gọi lại lần 2 bằng chính OTP đó phải lỗi (dùng rồi không dùng lại được)
        assertThatThrownBy(() -> service.datLaiMatKhau("an@gmail.com", "KHACH", rawOtp, "matKhauMoi123"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("không hợp lệ hoặc đã hết hạn");
    }

    @Test
    @DisplayName("Đặt lại mật khẩu cho nhân viên: băm BCrypt và hủy phiên nhân viên")
    void datLaiMatKhau_nhanVien() {
        NhanVien nv = new NhanVien();
        nv.setId(5);
        nv.setTenNhanVien("Trần Staff");
        nv.setEmail("staff@bshoes.vn");
        nv.setTrangThai(true);
        when(nhanVienRepo.findActiveByEmail("staff@bshoes.vn")).thenReturn(nv);

        service.guiOtp("staff@bshoes.vn", "NHAN_VIEN");
        ArgumentCaptor<String> ndCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).gui(anyString(), anyString(), ndCaptor.capture());
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\b(\\d{6})\\b").matcher(ndCaptor.getValue());
        m.find();
        String rawOtp = m.group(1);

        service.datLaiMatKhau("staff@bshoes.vn", "NHAN_VIEN", rawOtp, "staffPass678");

        assertThat(PasswordHasher.matches("staffPass678", nv.getMatKhau())).isTrue();
        verify(sessions).revokeAllForNhanVien(5);
    }

    @Test
    @DisplayName("Nhập sai OTP: đếm số lần sai; sai quá 5 lần thì khóa và hủy OTP")
    void nhapSaiOtp_demSoLanVaKhoa() {
        KhachHang kh = new KhachHang();
        kh.setId(1);
        kh.setEmail("test@gmail.com");
        when(khachHangRepo.findActiveByEmail("test@gmail.com")).thenReturn(kh);

        service.guiOtp("test@gmail.com", "KHACH");

        // 4 lần nhập sai
        for (int i = 1; i <= 4; i++) {
            final int lan = i;
            assertThatThrownBy(() -> service.datLaiMatKhau("test@gmail.com", "KHACH", "000000", "matKhau123"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Bạn còn " + (5 - lan) + " lần thử");
        }

        // Lần thứ 5 sai -> báo bị khóa và xóa OTP
        assertThatThrownBy(() -> service.datLaiMatKhau("test@gmail.com", "KHACH", "000000", "matKhau123"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("đã bị khóa do nhập sai quá 5 lần");

        // Đã bị xóa hoàn toàn khỏi storage
        assertThat(service.getOtpEntryForTesting("KHACH", "test@gmail.com")).isNull();
    }

    @Test
    @DisplayName("Mật khẩu mới ngắn hơn 6 ký tự: báo lỗi")
    void matKhauNgan_baoLoi() {
        KhachHang kh = new KhachHang();
        kh.setId(1);
        kh.setEmail("test@gmail.com");
        when(khachHangRepo.findActiveByEmail("test@gmail.com")).thenReturn(kh);

        service.guiOtp("test@gmail.com", "KHACH");

        assertThatThrownBy(() -> service.datLaiMatKhau("test@gmail.com", "KHACH", "123456", "12345"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ít nhất 6 ký tự");
    }
}
