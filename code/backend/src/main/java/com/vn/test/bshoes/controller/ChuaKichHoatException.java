package com.vn.test.bshoes.controller;

/**
 * #271: email / SĐT trùng hồ sơ khách CHƯA CÓ MẬT KHẨU (cửa hàng tạo khi mua tại quầy, hoặc tạo bằng Google).
 * Trả 409 {error, message, kichHoat, email?}: kichHoat = "email" (OTP qua email rồi đặt mật khẩu), "sms" (đăng nhập
 * SMS rồi đặt mật khẩu ở Tài khoản), "google" (đăng nhập Google). `email` chỉ gửi lại email người dùng vừa tự nhập.
 */
public class ChuaKichHoatException extends RuntimeException {
    private final String cach;
    private final String email;

    public ChuaKichHoatException(String message, String cach, String email) {
        super(message);
        this.cach = cach;
        this.email = email;
    }

    public String cach() { return cach; }

    public String email() { return email; }
}
