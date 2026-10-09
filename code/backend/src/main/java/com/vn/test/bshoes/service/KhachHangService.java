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

    // --- tài khoản khách (UC-TK-01..03) ---

    /** Đăng ký: cần tên, mật khẩu và ít nhất một trong email / SĐT (dùng làm tên đăng nhập). */
    KhachHangDto register(KhachHangDto dto, String password);
    /** Đăng nhập bằng email hoặc SĐT; null khi sai, đã xóa hoặc bị khóa. */
    KhachHangDto login(String username, String password);
    /** Khách tự sửa hồ sơ: chỉ ten, gioi_tinh, so_dien_thoai, email. */
    KhachHangDto updateProfile(int idKhachHang, KhachHangDto dto);
    void doiMatKhau(int idKhachHang, String matKhauCu, String matKhauMoi);
}
