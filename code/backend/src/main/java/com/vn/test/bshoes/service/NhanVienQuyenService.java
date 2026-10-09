package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.NhanVienQuyenDto;

import java.util.List;

/**
 * Quyền của nhân viên suy ra từ vai trò (UC-AD-17, phương án b — xem
 * {@link com.vn.test.bshoes.security.HardcodedPermissions}). Chỉ đọc: CSDL mới không
 * có bảng nhan_vien_quyen nên không lưu quyền riêng cho từng người.
 */
public interface NhanVienQuyenService {

    /** Quyền dạng CSV cho LoginResponse.quyen; ADMIN -> "*" (useAuth tự giãn). */
    String quyenCsv(int idNhanVien);

    /** Bảng phân quyền (chỉ xem): mọi nhân viên + quyền theo vai trò của họ. */
    List<NhanVienQuyenDto> bangQuyen();
}
