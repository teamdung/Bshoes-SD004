package com.vn.test.bshoes.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** UC-AD-70: OTP đăng nhập bằng số điện thoại (đồng hồ giả lập để test hết hạn / gửi lại). */
class OtpDangNhapServiceTest {

    /** Đồng hồ chỉnh được. */
    static class DongHo extends Clock {
        Instant now = Instant.parse("2026-11-03T08:00:00Z");
        public ZoneOffset getZone() { return ZoneOffset.UTC; }
        public Clock withZone(java.time.ZoneId z) { return this; }
        public Instant instant() { return now; }
    }

    private final DongHo dongHo = new DongHo();
    private final OtpDangNhapService otp = new OtpDangNhapService(dongHo, true);

    private String gui(String sdt) {
        Map<String, Object> kq = otp.gui(sdt);
        return (String) kq.get("maMoPhong");
    }

    @Test
    @DisplayName("Gửi mã 6 số (mô phỏng trả mã về), nhập đúng → SĐT chuẩn hóa, mã dùng xong bị hủy")
    void dung() {
        String ma = gui("+84 912 345 678");
        assertThat(ma).matches("\\d{6}");
        assertThat(otp.xacNhan("0912345678", ma)).isEqualTo("0912345678");
        assertThatThrownBy(() -> otp.xacNhan("0912345678", ma)).hasMessageContaining("hết hạn hoặc chưa được gửi");
    }

    @Test
    @DisplayName("Sai báo còn bao nhiêu lần; sai 5 lần thì mã bị hủy, phải gửi lại")
    void sai() {
        String ma = gui("0912345678");
        String sai = ma.equals("000000") ? "111111" : "000000";
        assertThatThrownBy(() -> otp.xacNhan("0912345678", sai)).hasMessageContaining("Còn 4 lần");
        for (int i = 0; i < 3; i++) assertThatThrownBy(() -> otp.xacNhan("0912345678", sai)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> otp.xacNhan("0912345678", sai)).hasMessageContaining("quá 5 lần");
        assertThatThrownBy(() -> otp.xacNhan("0912345678", ma)).hasMessageContaining("hết hạn hoặc chưa được gửi");
    }

    @Test
    @DisplayName("Gửi lại phải chờ 60 giây; mã hết hạn sau 5 phút")
    void thoiGian() {
        String ma = gui("0912345678");
        assertThatThrownBy(() -> gui("0912345678")).hasMessageContaining("chờ");
        dongHo.now = dongHo.now.plus(Duration.ofSeconds(61));
        String ma2 = gui("0912345678");
        dongHo.now = dongHo.now.plus(Duration.ofMinutes(5).plusSeconds(1));
        assertThatThrownBy(() -> otp.xacNhan("0912345678", ma2)).hasMessageContaining("hết hạn");
        assertThat(ma).isNotNull();
    }

    @Test
    @DisplayName("SĐT không hợp lệ bị chặn; tắt mô phỏng thì không trả mã về và báo chưa có dịch vụ SMS")
    void khac() {
        assertThatThrownBy(() -> gui("12345")).hasMessageContaining("không hợp lệ");
        OtpDangNhapService that = new OtpDangNhapService(dongHo, false);
        assertThatThrownBy(() -> that.gui("0912345678")).hasMessageContaining("Chưa cấu hình dịch vụ gửi SMS");
    }

    @Test
    @DisplayName("Zalo: hồ sơ thiếu id / báo lỗi bị từ chối; mô phỏng gắn với SĐT")
    void zalo() {
        assertThat(ZaloOAuthService.hoSo(Map.of("id", "123456", "name", "An"))).isEqualTo(new ZaloOAuthService.ZaloUser("123456", "An"));
        assertThatThrownBy(() -> ZaloOAuthService.hoSo(Map.of("error", -501, "message", "x"))).hasMessageContaining("từ chối");
        assertThatThrownBy(() -> ZaloOAuthService.hoSo(Map.of("name", "An"))).hasMessageContaining("Không lấy được");
        ZaloOAuthService giaLap = new ZaloOAuthService("", "", true);
        assertThat(giaLap.giaLap()).isTrue();
        assertThat(giaLap.giaLap("0912 345 678", "An").id()).isEqualTo("gia-lap-0912345678");
        ZaloOAuthService that = new ZaloOAuthService("app1", "bimat", true);
        assertThat(that.giaLap()).isFalse();
        assertThat(that.appId()).isEqualTo("app1");
        assertThatThrownBy(() -> that.giaLap("0912345678", "An")).hasMessageContaining("tắt");
    }
}
