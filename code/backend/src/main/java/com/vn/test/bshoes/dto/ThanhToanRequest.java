package com.vn.test.bshoes.dto;

import lombok.Data;


/** Request body to finalize (pay) a POS invoice. */
@Data
public class ThanhToanRequest {
    private Integer idNhanVien;
    private Integer idKhachHang;
    private Integer idPhieuGiamGia;
    /** UC-AD-60: số điểm của khách đã chọn muốn dùng (0 / null = không dùng). */
    private Integer diemSuDung;
    private String tenNguoiNhan;
    private String soDienThoai;
    private String diaChi;
    private String phuongThucThanhToan;   // cũ: "Tiền mặt" / "Chuyển khoản" / "Thẻ" — dùng khi không gửi thanhToans
    private String ghiChu;
    /** Các dòng thanh toán (UC-AD-09). Trống thì trả đủ bằng phuongThucThanhToan. */
    private java.util.List<ThanhToanDong> thanhToans;
    private Boolean giaoHang;             // true → delivery order (status "Đã xác nhận"), else counter sale
    /** UC-AD-91: đơn giao chọn hãng vận chuyển — server báo giá lại theo tỉnh / phường + hãng. */
    private Integer maTinh;
    private Integer maPhuong;
    private String hangVanChuyen;
}
