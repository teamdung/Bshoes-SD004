package com.vn.test.bshoes.dto;

import lombok.Data;

import java.util.List;

/**
 * Khách đặt hàng từ trang cửa hàng (giỏ hàng nằm ở trình duyệt, không có bảng gio_hang).
 * Không cần đăng nhập: chỉ tên/SĐT/địa chỉ là đủ; idKhachHang tuỳ chọn nếu khách đã có hồ sơ.
 */
@Data
public class CheckoutRequest {
    private Integer idKhachHang;
    private String tenNguoiNhan;
    private String soDienThoai;
    private String diaChi;
    private String ghiChu;
    /** Mã phiếu giảm giá khách nhập (tuỳ chọn), kiểm tra bằng VoucherRules lúc đặt. */
    private String maPhieuGiamGia;
    /** UC-AD-54: mã miễn phí vận chuyển (tuỳ chọn) — một đơn tối đa 1 mã giảm giá + 1 mã freeship. */
    private String maPhieuFreeship;
    /** UC-AD-60: số điểm khách đăng nhập muốn dùng (0 / null = không dùng). */
    private Integer diemSuDung;
    /** "COD" (mặc định) hoặc "BANK" — chuyển khoản VietQR, nhân viên xác nhận sau (UC-MH-03). */
    private String hinhThucThanhToan;
    /** #190: đơn COD phải cọc — cọc bằng "BANK" (mặc định) hoặc "VNPAY". */
    private String hinhThucCoc;
    /** #215: hinhThucThanhToan = CARD — id ngân hàng / thẻ khách đã liên kết (chỉ khách đăng nhập). */
    private Integer idLienKet;
    /** Dùng lại AddItemRequest của POS — cùng shape (idSanPhamChiTiet + soLuong). */
    private List<AddItemRequest> items;
}
