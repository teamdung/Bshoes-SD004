package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.LoginResponse;

public interface AuthService {
    LoginResponse login(String taiKhoan, String matKhau);

    /** Tài khoản nhân viên có / đã tắt / hoạt động (đã xóa = không tồn tại). */
    TrangThaiTaiKhoan trangThaiTaiKhoan(String taiKhoan);
}
