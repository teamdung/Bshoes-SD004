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

    /** UC-AD-89: hóa đơn chờ tại quầy của một thu ngân (null = mọi thu ngân). */
    List<HoaDonDto> findCart(Integer idNhanVien);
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

    /** #188: ghiChu khác rỗng thì ghi vào lịch sử thay cho mô tả mặc định. */
    HoaDonDto xacNhan(int idHoaDon, Integer idNhanVien, String ghiChu);

    /** #188: Đã xác nhận → Đang xử lý. */
    HoaDonDto xuLy(int idHoaDon, Integer idNhanVien, String ghiChu);

    HoaDonDto dangGiao(int idHoaDon, Integer idNhanVien, String ghiChu);

    HoaDonDto daGiao(int idHoaDon, Integer idNhanVien, String ghiChu);

    /** #188: Đã giao → Hoàn thành. */
    HoaDonDto hoanThanh(int idHoaDon, Integer idNhanVien, String ghiChu);

    /** #188: lịch sử đổi trạng thái của hóa đơn (cũ → mới), cho trang chi tiết. */
    List<com.vn.test.bshoes.dto.LichSuTrangThaiDto> lichSu(int idHoaDon);

    /** Bắt đầu giao: Đã xác nhận (1) → Đang giao (2). */
    HoaDonDto dangGiao(int idHoaDon, Integer idNhanVien);

    /** Giao xong: Đã xác nhận (1) / Đang giao (2) → Hoàn thành (3). */
    HoaDonDto daGiao(int idHoaDon, Integer idNhanVien);

    /**
     * UC-AD-96: shipper báo giao thất bại cho đơn Đang giao — ghi một lần giao kèm lý do, ghi chú, ngày hẹn
     * giao lại. Đơn vẫn Đang giao; lần thất bại thứ 3 hoặc khách từ chối nhận thì chuyển Đang hoàn hàng.
     */
    HoaDonDto giaoThatBai(int idHoaDon, String lyDo, String ghiChu, java.time.LocalDate ngayHenGiaoLai, Integer idNhanVien);

    /**
     * UC-AD-98: nhân viên đã nhận lại hàng của đơn Đang hoàn hàng — cộng lại tồn, trả suất khuyến mãi,
     * lượt voucher, điểm khách đã dùng (không cộng điểm thưởng); chuyển Đã hoàn hàng.
     */
    HoaDonDto nhanLaiHang(int idHoaDon, Integer idNhanVien);

    /** UC-AD-99: nhân viên đã hoàn tiền cho đơn trả trước đã hoàn hàng — các dòng thanh toán chuyển Hoàn tiền. */
    HoaDonDto xacNhanHoanTien(int idHoaDon, Integer idNhanVien);

    /** UC-AD-99: khách đến cửa hàng lấy hàng của đơn quầy Chờ khách lấy — thu nốt phần còn thiếu, Hoàn thành. */
    HoaDonDto khachLayHang(int idHoaDon, Integer idNhanVien);

    /** UC-AD-99: đơn quầy Chờ khách lấy quá hạn {@code bayGio} — hoàn phần đã trả, trả kho / voucher / suất, hủy. */
    int huyDonQuaHanLayHang(java.time.Instant bayGio);

    /**
     * UC-AD-97: khách tự cập nhật đơn đang giao lại (đã có lần giao thất bại): SĐT người nhận, địa chỉ cụ thể
     * (giữ tỉnh / thành — không đổi phí ship), ngày hẹn giao lại. Chủ đơn: tài khoản (idKhachHang) hoặc SĐT
     * đang ghi trên đơn. Đơn đã chuyển hoàn hàng thì không sửa được. Tham số null = không đổi.
     */
    HoaDonDto khachCapNhatGiaoLai(int idHoaDon, Integer idKhachHang, String soDienThoaiXacThuc,
                                  String soDienThoaiMoi, String diaChiCuThe, java.time.LocalDate ngayHenGiaoLai);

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
    /** #186 */
    List<PhieuGiamGiaDto> phieuChoKhach(Integer idKhachHang);
    /** #186 */
    PhieuGiamGiaDto kiemTraPhieu(String ma, java.math.BigDecimal tongTien, Integer idKhachHang);

    /**
     * Ghi tiền cọc đặt trước đã nhận vào đơn (UC-AD-31): một dòng chuyển khoản Thành công,
     * cộng vào đã thanh toán và trừ khỏi còn thiếu (phần còn lại thu khi giao).
     */
    HoaDonDto ghiTienCoc(int idHoaDon, BigDecimal soTien, String ghiChu);

    /**
     * Nhân viên xác nhận đã nhận tiền chuyển khoản: dòng thanh toán Chờ (0) → Thành công (1),
     * cộng vào tong_tien_da_thanh_toan, giảm tien_con_thieu (UC-MH-03). Hóa đơn còn là giỏ tại quầy
     * (#157) thì chỉ đánh dấu dòng đã trả — tổng tiền tính lúc chốt ở thanhToan().
     */
    HoaDonDto xacNhanThanhToan(int idThanhToan, String maGiaoDich, Integer idNhanVien);

    /**
     * #157: bán tại quầy chuyển khoản / kết hợp — tạo (hoặc thay) dòng chuyển khoản Chờ đúng {@code soTien}
     * cho hóa đơn đang ở quầy, trả { idThanhToan, soTien, qrGiaLap } (qrGiaLap null khi tắt QR mô phỏng).
     */
    java.util.Map<String, Object> taoChoChuyenKhoan(int idHoaDon, java.math.BigDecimal soTien);

    /** #157: thu ngân hủy QR — xóa dòng chuyển khoản Chờ của hóa đơn tại quầy. */
    void huyChoChuyenKhoan(int idHoaDon);

    /** Không nhận được chuyển khoản: dòng Chờ (0) → Thất bại (2); đơn thu COD như thường. */
    HoaDonDto thanhToanThatBai(int idThanhToan, Integer idNhanVien);

    /** Khách tra cứu đơn: chỉ trả đơn khớp cả SĐT lẫn một trong các mã đơn đưa vào. */
    List<HoaDonDto> traCuu(String soDienThoai, List<String> maHoaDon);

    /** Khách xác nhận đã nhận: phải đúng SĐT chủ đơn và đơn đang giao. */
    HoaDonDto khachNhanHang(int idHoaDon, String soDienThoai);

    /**
     * Khách tự hủy đơn online còn Chờ xác nhận (UC-AD-41). Chủ đơn xác định bằng id khách đang
     * đăng nhập, không đăng nhập thì bằng SĐT đặt hàng. Hoàn kho, trả suất khuyến mãi, đánh dấu
     * cần hoàn tiền như nhân viên hủy; lịch sử ghi lý do.
     */
    HoaDonDto khachHuyDon(int idHoaDon, Integer idKhachHang, String soDienThoai, String lyDo, String chiTiet);

    /** Đơn của một khách (đơn online + hoá đơn tại quầy đã chốt), mới nhất trước. */
    List<HoaDonDto> donCuaKhach(int idKhachHang);

    /**
     * UC-AD-42: hủy các đơn chuyển khoản tạo trước {@code moc} mà khách chưa trả: hoàn kho, trả
     * suất khuyến mãi, dòng chờ → Thất bại, ghi lịch sử "Hệ thống". Trả về số đơn đã hủy.
     */
    int tuHuyChuyenKhoanQuaHan(java.time.Instant moc);

    /** #174: tự hủy đơn COD còn Chờ xác nhận đặt trước {@code moc}; trả về số đơn đã hủy. */
    int tuHuyCodQuaHanXacNhan(java.time.Instant moc);

    /** #196: tự hủy đơn Chờ khách chọn (thiếu hàng) đã quá hạn chọn tính tới {@code bayGio}; trả về số đơn đã hủy. */
    int tuHuyChoKhachChonQuaHan(java.time.Instant bayGio);

    /** #196: đơn Đợi hàng về đã đủ tồn → quay về Chờ xác nhận; trả về số đơn. */
    int donDoiHangDaVe();

    /** #196: khách chọn đợi hàng về cho đơn Chờ khách chọn. Chủ đơn: id khách trong phiên hoặc SĐT đặt hàng. */
    HoaDonDto khachDoiHang(int idHoaDon, Integer idKhachHang, String soDienThoai);

    /**
     * #212: đơn trả trước chưa trừ kho — kho còn đủ để thanh toán không. Đủ (hoặc đơn đã trừ kho) → null;
     * thiếu → câu báo "… vừa hết hàng" để chặn mở QR / VNPay.
     */
    String thieuHangDeThanhToan(int idHoaDon);

    /** UC-AD-49: khách bỏ VNPay, trả khi nhận hàng — dòng VNPay đang chờ → Thất bại; phải đúng SĐT chủ đơn. */
    HoaDonDto doiSangCod(int idHoaDon, String soDienThoai);

    /**
     * UC-AD-51: chuyển Hoàn thành các đơn Đang giao từ trước {@code moc} mà khách không khiếu nại,
     * ghi lịch sử "Hệ thống". Trả về số đơn đã hoàn thành. #161 UC-AD-95: chỉ đơn đã thu đủ tiền; đơn
     * còn COD chưa thu giữ Đang giao (không ghi khống tiền mặt), lịch sử ghi một lần "Cần đối soát".
     */
    int tuHoanThanhDonDaGiao(java.time.Instant moc);

    /** #161 UC-AD-95: đơn COD Đang giao từ trước {@code moc} còn tiền chưa thu — nhân viên cần đối soát. */
    List<HoaDonDto> canDoiSoat(java.time.Instant moc);

    /**
     * Trả cả hóa đơn đã Hoàn thành: hoàn kho, chuyển Đã hủy (4) để rút khỏi doanh thu,
     * ghi lịch sử. CSDL mới không còn trạng thái "Trả hàng"; đổi trả từng sản phẩm đi
     * qua phieu_tra_hang (UC-AD-24).
     */
    HoaDonDto traHang(int idHoaDon, Integer idNhanVien);
}
