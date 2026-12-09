package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.NhanVienDto;

import java.util.List;

public interface NhanVienService {
    List<NhanVienDto> findAll();
    NhanVienDto findById(int id);
    List<NhanVienDto> search(String ten, String gioiTinh);
    NhanVienDto create(NhanVienDto dto);
    NhanVienDto update(NhanVienDto dto);
    void delete(int id);
    /** #182: công tắc Đang làm ⇄ Đã nghỉ ở danh sách (đã nghỉ = khóa đăng nhập). */
    NhanVienDto doiTrangThai(int id, boolean dangLam);
    /** #270: nhân viên tự đổi mật khẩu (phải đúng mật khẩu hiện tại). */
    void doiMatKhau(int id, String matKhauCu, String matKhauMoi);
    /** #270: nhân viên tự đổi ảnh đại diện (đường dẫn upload); rỗng = bỏ ảnh. */
    NhanVienDto doiAnh(int id, String anh);
}
