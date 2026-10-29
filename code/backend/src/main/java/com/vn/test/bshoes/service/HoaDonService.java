package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.CheckoutRequest;
import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.dto.PhieuGiamGiaDto;
import com.vn.test.bshoes.dto.PosSanPhamDto;
import com.vn.test.bshoes.dto.ThanhToanRequest;

import java.math.BigDecimal;
import java.util.List;

public interface HoaDonService {
    List<HoaDonDto> findAll();
    HoaDonDto findById(int id);
    List<HoaDonDto> findCart();
    List<PosSanPhamDto> posProducts();
    List<PhieuGiamGiaDto> vouchersActive();
    BigDecimal tinhGiamGia(int idPhieu, BigDecimal tongTien);
    HoaDonDto create(HoaDonDto dto);

    /** Tạo hóa đơn chờ ở quầy (trang_thai 0, POS). Tối đa 3 hóa đơn chờ cùng lúc. */
    HoaDonDto createEmpty(Integer idNhanVien);

    /** Add a variant to the cart (INSERT line + decrement stock + recompute totals). */
    HoaDonDto addItem(int idHoaDon, AddItemRequest req);

    /** Set a line's quantity (adjusts stock by the delta); qty &lt;= 0 removes the line. */
    HoaDonDto updateItemQuantity(int idChiTiet, int soLuong);

    /** Remove a line and return its units to stock. */
    HoaDonDto removeItem(int idChiTiet);

    /**
     * Thanh toán hóa đơn chờ ở quầy: bán tại quầy → Hoàn thành (3); đơn giao hàng tạo
     * tại quầy → Đã xác nhận (1). Ghi lịch sử.
     */
    HoaDonDto thanhToan(int idHoaDon, ThanhToanRequest req);

    /** Hủy hóa đơn Chờ xác nhận / Đã xác nhận: hoàn kho, trạng thái Đã hủy (4), ghi lịch sử. */
    HoaDonDto huy(int idHoaDon, Integer idNhanVien);

    /** Nhân viên xác nhận đơn online: Chờ xác nhận (0) → Đã xác nhận (1). */
    HoaDonDto xacNhan(int idHoaDon, Integer idNhanVien);

    /** Bắt đầu giao: Đã xác nhận (1) → Đang giao (2). */
    HoaDonDto dangGiao(int idHoaDon, Integer idNhanVien);

    /** Giao xong: Đã xác nhận (1) / Đang giao (2) → Hoàn thành (3). */
    HoaDonDto daGiao(int idHoaDon, Integer idNhanVien);

    /**
     * Khách đặt hàng online từ giỏ hàng: tạo hoá đơn Online "Chờ xác nhận" (COD, chưa
     * thanh toán), trừ kho atomically từng dòng. Không đi qua {@link #createEmpty} vì giới
     * hạn 3 hoá đơn chờ là quy tắc của quầy, không áp cho khách.
     */
    HoaDonDto datHangOnline(CheckoutRequest req);

    /**
     * Khách kiểm tra mã giảm giá trước khi đặt: hợp lệ thì trả thông tin phiếu để màn hình
     * tính tiền giảm (utils/voucher.js); không hợp lệ thì báo lý do (400).
     */
    PhieuGiamGiaDto kiemTraPhieu(String ma, BigDecimal tongTien);

    /**
     * Mã giảm giá cho khách xem ở giỏ hàng (UC-AD-29): mọi phiếu chưa xoá, phiếu còn hiệu lực
     * đứng trước; phiếu hết hiệu lực kèm lý do (hết hạn, hết lượt...).
     */
    List<PhieuGiamGiaDto> phieuChoKhach();

    /**
     * Ghi tiền cọc đặt trước đã nhận vào đơn (UC-AD-31): một dòng chuyển khoản Thành công,
     * cộng vào đã thanh toán và trừ khỏi còn thiếu (phần còn lại thu khi giao).
     */
    HoaDonDto ghiTienCoc(int idHoaDon, BigDecimal soTien, String ghiChu);

    /**
     * Nhân viên xác nhận đã nhận tiền chuyển khoản: dòng thanh toán Chờ (0) → Thành công (1),
     * cộng vào tong_tien_da_thanh_toan, giảm tien_con_thieu (UC-MH-03).
     */
    HoaDonDto xacNhanThanhToan(int idThanhToan, String maGiaoDich, Integer idNhanVien);

    /** Không nhận được chuyển khoản: dòng Chờ (0) → Thất bại (2); đơn thu COD như thường. */
    HoaDonDto thanhToanThatBai(int idThanhToan, Integer idNhanVien);

    /** Khách tra cứu đơn: chỉ trả đơn khớp cả SĐT lẫn một trong các mã đơn đưa vào. */
    List<HoaDonDto> traCuu(String soDienThoai, List<String> maHoaDon);

    /** Khách xác nhận đã nhận: phải đúng SĐT chủ đơn và đơn đang giao. */
    HoaDonDto khachNhanHang(int idHoaDon, String soDienThoai);

    /** Lý do hủy chọn sẵn cho khách (UC-AD-41); "Khác" cho phép ghi thêm. */
    List<String> LY_DO_KHACH_HUY = List.of("Đổi ý, không muốn mua nữa", "Đặt nhầm size / màu",
            "Muốn đổi địa chỉ nhận hàng", "Tìm được giá tốt hơn", "Khác");

    /**
     * UC-AD-41: khách tự hủy đơn online còn Chờ xác nhận. Chủ đơn xác định bằng id khách của
     * phiên ({@code idKhachHangPhien}) hoặc, với khách vãng lai, SĐT nhận hàng. Hoàn kho, trả
     * suất khuyến mãi, dòng chờ thanh toán → Thất bại, dòng đã thu → Hoàn tiền (cần hoàn cho
     * khách), lịch sử ghi lý do.
     */
    HoaDonDto khachHuyDon(int idHoaDon, Integer idKhachHangPhien, String soDienThoai, String lyDo);

    /** Đơn của một khách (đơn online + hoá đơn tại quầy đã chốt), mới nhất trước. */
    List<HoaDonDto> donCuaKhach(int idKhachHang);

    /**
     * UC-AD-42: hủy các đơn chuyển khoản tạo trước {@code moc} mà khách chưa trả: hoàn kho, trả
     * suất khuyến mãi, dòng chờ → Thất bại, ghi lịch sử "Hệ thống". Trả về số đơn đã hủy.
     */
    int tuHuyChuyenKhoanQuaHan(java.time.Instant moc);

    /** UC-AD-49: khách bỏ VNPay, trả khi nhận hàng — dòng VNPay đang chờ → Thất bại; phải đúng SĐT chủ đơn. */
    HoaDonDto doiSangCod(int idHoaDon, String soDienThoai);

    /**
     * UC-AD-51: chuyển Hoàn thành các đơn Đang giao từ trước {@code moc} mà khách không khiếu nại:
     * thu COD còn thiếu như daGiao, ghi lịch sử "Hệ thống". Trả về số đơn đã hoàn thành.
     */
    int tuHoanThanhDonDaGiao(java.time.Instant moc);

    /**
     * Trả cả hóa đơn đã Hoàn thành: hoàn kho, chuyển Đã hủy (4) để rút khỏi doanh thu,
     * ghi lịch sử. CSDL mới không còn trạng thái "Trả hàng"; đổi trả từng sản phẩm đi
     * qua phieu_tra_hang (UC-AD-24).
     */
    HoaDonDto traHang(int idHoaDon, Integer idNhanVien);
}
