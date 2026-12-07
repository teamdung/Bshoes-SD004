package com.vn.test.bshoes.dto;

/** #188: một dòng lịch sử đổi trạng thái hóa đơn cho trang chi tiết (nhân viên). */
public record LichSuTrangThaiDto(Integer id, Integer trangThaiCu, Integer trangThaiMoi, String trangThai,
                                 String thoiGian, String maNhanVien, String tenNhanVien, String moTa) {
}
