package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.DatTruocDto;
import com.vn.test.bshoes.dto.DatTruocRequest;

import java.util.List;

public interface DatTruocService {
    List<DatTruocDto> findAll();
    DatTruocDto findById(int id);

    /** Khách đăng ký đặt trước một biến thể đang hết hàng. */
    DatTruocDto dangKy(DatTruocRequest req);

    /** Đổi trạng thái: 0 Đang chờ / 1 Đã thông báo / 3 Hủy (2 chỉ qua chuyenDon). */
    DatTruocDto capNhatTrangThai(int id, Integer trangThai);

    /** Chuyển phiếu đặt trước thành hóa đơn chờ (giữ hàng cho khách). */
    DatTruocDto chuyenDon(int id, Integer idNhanVien);

    /** Số phiếu đang chờ hàng của một biến thể. */
    long demChoHang(int idSanPhamChiTiet);

    /** Nhân viên xác nhận đã nhận tiền cọc chuyển khoản (UC-AD-31). */
    DatTruocDto xacNhanCoc(int id);

    void softDelete(int id);
}
