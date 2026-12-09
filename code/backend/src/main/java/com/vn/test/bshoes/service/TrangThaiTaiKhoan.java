package com.vn.test.bshoes.service;

/**
 * Trạng thái tài khoản khi đăng nhập (xét trước mật khẩu): không tồn tại → "Tài khoản không tồn tại";
 * đã tắt → "Hệ thống đã tắt sử dụng tài khoản" (không cần biết mật khẩu đúng / sai); hoạt động → mới kiểm mật khẩu.
 */
public enum TrangThaiTaiKhoan {
    KHONG_TON_TAI, DA_TAT, HOAT_DONG,
    /** #271: hồ sơ khách chưa có mật khẩu (cửa hàng tạo / Google) — hướng dẫn kích hoạt thay vì báo sai mật khẩu. */
    CHUA_CO_MAT_KHAU
}
