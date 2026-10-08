package com.vn.test.bshoes.dto;

import lombok.Data;


/** Request body to finalize (pay) a POS invoice. */
@Data
public class ThanhToanRequest {
    private Integer idNhanVien;
    private Integer idKhachHang;
    private Integer idPhieuGiamGia;
    private String tenNguoiNhan;
    private String soDienThoai;
    private String diaChi;
    private String phuongThucThanhToan;   // cũ: "Tiền mặt" / "Chuyển khoản" / "Thẻ" — dùng khi không gửi thanhToans
    private String ghiChu;
    /** Các dòng thanh toán (UC-AD-09). Trống thì trả đủ bằng phuongThucThanhToan. */
    private java.util.List<ThanhToanDong> thanhToans;
    private Boolean giaoHang;             // true → delivery order (status "Đã xác nhận"), else counter sale
}
