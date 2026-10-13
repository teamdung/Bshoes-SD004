package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.DiaChiDto;

import java.util.List;

/**
 * Hai nhóm thao tác:
 * <ul>
 *   <li>Nhân viên (M-11, /api/dia-chi): làm trên địa chỉ của khách bất kỳ.</li>
 *   <li>Khách (M-19, /api/khach/dia-chi, UC-TK-04): {@code idKhachHang} lấy từ phiên đăng
 *       nhập, KHÔNG từ client; địa chỉ của khách khác coi như không tồn tại.</li>
 * </ul>
 * Mỗi khách có tối đa 1 địa chỉ mặc định; địa chỉ đầu tiên tự thành mặc định.
 */
public interface DiaChiService {
    List<DiaChiDto> findAll();
    DiaChiDto findById(int id);
    List<DiaChiDto> findByKhachHang(int idKhachHang);
    DiaChiDto create(DiaChiDto dto, String nguoiThucHien);
    DiaChiDto update(int id, DiaChiDto dto, String nguoiThucHien);
    void delete(int id);

    // --- khách tự quản lý (UC-TK-04) ---
    DiaChiDto createOfKhach(int idKhachHang, DiaChiDto dto);
    DiaChiDto updateOfKhach(int idKhachHang, int id, DiaChiDto dto);
    void deleteOfKhach(int idKhachHang, int id);
    DiaChiDto datMacDinh(int idKhachHang, int id);
}
