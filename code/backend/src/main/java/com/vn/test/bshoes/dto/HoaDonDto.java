package com.vn.test.bshoes.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class HoaDonDto {
    private Integer id;
    private String ma;
    private String khach;
    private String nhanVien;
    private String emailKhach;          // #188: email khách (trang chi tiết)
    private String maNhanVien;          // #187: mã NV hiển thị dưới tên ở màn Hóa đơn
    private String ngayTao;
    private BigDecimal tongTien;
    private String trangThai;
    private List<HoaDonChiTietDto> chiTiet;

    // --- POS / receipt fields ---
    private Integer trangThaiCode;      // 0 Chờ xác nhận, 1 Đã xác nhận, 2 Đang giao, 3 Hoàn thành, 4 Đã hủy
    private Boolean online;             // loai_hoa_don: false = POS, true = Online
    private String soDienThoai;
    /** Người nhận hàng (đơn giao) — in trên phiếu giao (UC-AD-64). */
    private String tenNguoiNhan;
    private String diaChi;
    private String phuongThucThanhToan;
    private String ghiChu;
    private BigDecimal tongTienBanDau;   // sum of line thanhTien before voucher
    private BigDecimal tienGiamGia;      // voucher discount amount
    /** UC-AD-39: phí vận chuyển (đã cộng trong tongTien) và ngày giao dự kiến yyyy-MM-dd. */
    private BigDecimal phiShip;
    /** UC-AD-54: tiền giảm phí ship nhờ mã freeship (phiShip đã trừ) và mã đó. */
    private BigDecimal tienGiamPhiShip;
    private String maPhieuFreeship;
    private Integer diemSuDung;          // UC-AD-60: điểm khách đã dùng cho đơn
    private BigDecimal tienGiamDiem;     // UC-AD-60: tiền được trừ nhờ điểm
    private String ngayGiaoDuKien;
    private String donViVanChuyen;       // UC-AD-91: hãng vận chuyển của đơn giao tại quầy
    private BigDecimal tongTienDaThanhToan;
    private BigDecimal tienConThieu;
    private List<ThanhToanDto> thanhToans;
    /** UC-AD-42: hạn chuyển khoản (Instant ISO) — quá hạn đơn tự hủy; null nếu không áp dụng. */
    private String hanThanhToan;
    /** UC-AD-69: đường dẫn trang thanh toán QR mô phỏng cho khoản chuyển khoản đang chờ (null = tắt / không có). */
    private String qrGiaLap;
    /** UC-AD-51: hạn khách được yêu cầu trả hàng (Instant ISO) — chỉ có với đơn Hoàn thành. */
    private String hanTraHang;
    /** UC-AD-96: các lần giao (thất bại / thành công) và số lần giao thất bại. */
    private List<LanGiaoHangDto> lanGiao;
    private Integer soLanGiaoThatBai;
    /** UC-AD-97: sau lần giao thất bại gần nhất khách đã tự cập nhật SĐT / địa chỉ / ngày hẹn. */
    private Boolean khachDaCapNhat;
    /** UC-AD-99: chi phí giao thất bại (ship 2 chiều), tiền phải hoàn / lúc đã hoàn, hạn khách đến lấy hàng (ISO). */
    private BigDecimal chiPhiHoanHang;
    private BigDecimal tienHoan;
    private BigDecimal tienCoc;         // #190: cọc bắt buộc của đơn COD vượt ngưỡng
    private Boolean chuaTruKho;         // #196: đơn COD chưa trừ tồn kho (trừ khi nhân viên xác nhận)
    private String hanChonThieuHang;    // #196: hạn khách chọn Hủy / Đợi hàng về (ISO), chỉ khi Chờ khách chọn
    private String hetHangThanhToan;    // #212: đơn chờ chuyển khoản / VNPay mà kho vừa hết → câu báo, ẩn QR
    private String ngayHoanTien;
    private String hanLayHang;
    /** UC-MH-04: số đơn khách này / SĐT này đã boom (chỉ tính cho đơn online đang chờ xác nhận / đã xác nhận). */
    private Integer soLanBoom;
    /** #174: hạn nhân viên phải xác nhận đơn COD (quá hạn hệ thống tự hủy); null nếu không áp dụng. */
    private String hanXacNhan;
}
