package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.KhachHangDto;

import java.util.List;

public interface KhachHangService {
    List<KhachHangDto> findAll();
    KhachHangDto findById(int id);
    List<KhachHangDto> search(String keyword);
    /** Nhân viên tạo khách ở M-11 / quầy. {@code nguoiThucHien} = mã NV, ghi vào nguoi_tao_ma. */
    KhachHangDto create(KhachHangDto dto, String nguoiThucHien);
    KhachHangDto update(KhachHangDto dto, String nguoiThucHien);
    void delete(int id);
    /** #184: công tắc Hoạt động ⇄ Không hoạt động. */
    KhachHangDto doiTrangThai(int id, boolean hoatDong, String nguoiThucHien);

    // --- tài khoản khách (UC-TK-01..03) ---

    /** Đăng ký: cần tên, mật khẩu và ít nhất một trong email / SĐT (dùng làm tên đăng nhập). */
    KhachHangDto register(KhachHangDto dto, String password);
    /** Đăng nhập bằng email hoặc SĐT; null khi sai, đã xóa hoặc bị khóa. */
    KhachHangDto login(String username, String password);

    /** Tài khoản khách (email / SĐT / tên đăng nhập) có / đã tắt / hoạt động. */
    TrangThaiTaiKhoan trangThaiTaiKhoan(String username);

    /** #271: hồ sơ chưa có mật khẩu → lỗi 409 hướng dẫn kích hoạt (dùng ở đăng nhập). */
    com.vn.test.bshoes.controller.ChuaKichHoatException loiChuaKichHoat(String username, boolean dangKy);
    /** Khách tự sửa hồ sơ: chỉ ten, gioi_tinh, so_dien_thoai, email. */
    KhachHangDto updateProfile(int idKhachHang, KhachHangDto dto);
    /** Đổi mật khẩu; tài khoản chưa có mật khẩu (tạo bằng Google) thì đặt mới, không cần mật khẩu cũ. */
    void doiMatKhau(int idKhachHang, String matKhauCu, String matKhauMoi);

    /**
     * UC-AD-62: đăng nhập Google (email đã được Google xác minh). Theo thứ tự: khách đã liên kết
     * google_sub này → khách có cùng email (liên kết luôn) → tạo khách mới không mật khẩu.
     * Khách đã xóa / bị khóa → lỗi.
     */
    KhachHangDto dangNhapGoogle(String googleSub, String email, String ten);

    /** UC-AD-70: đăng nhập bằng SĐT đã xác minh OTP — SĐT mới thì tạo tài khoản (giống các trang TMĐT). */
    KhachHangDto dangNhapOtp(String soDienThoai);

    /** UC-AD-70: đăng nhập Zalo — đã liên kết zaloId thì dùng lại, chưa thì tạo khách mới. */
    KhachHangDto dangNhapZalo(String zaloId, String ten);

    /** Tài khoản có mật khẩu chưa / đã liên kết Google chưa — trang Tài khoản dùng. */
    java.util.Map<String, Object> baoMat(int idKhachHang);
}
