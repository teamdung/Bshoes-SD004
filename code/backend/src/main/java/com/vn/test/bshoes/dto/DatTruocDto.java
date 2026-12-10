package com.vn.test.bshoes.dto;

import lombok.Data;

import java.math.BigDecimal;

/** Phiếu đặt trước — shape cho cả màn quản lý và trang cửa hàng. */
@Data
public class DatTruocDto {
    private Integer id;
    private String ma;
    // sản phẩm
    private Integer idSanPhamChiTiet;
    private String tenSanPham;
    private String mauSize;
    private String imageUrl;
    private BigDecimal gia;
    private Integer ton;
    // khách
    private Integer idKhachHang;
    private String tenKhachHang;
    private String soDienThoai;
    private String email;
    // phiếu
    private Integer soLuong;
    private String ngayDangKy;
    private String ngayDuKien;
    private Integer trangThai;       // 0 Chờ hàng về, 1 Đã báo khách, 2 Đã tạo đơn, 3 Đã hủy
    private String tenTrangThai;
    private String ghiChu;
    private String diaChi;
    // tiền cọc (UC-AD-31)
    private BigDecimal tongTien;      // đơn giá × số lượng
    private BigDecimal tienCoc;
    private BigDecimal tienCocToiThieu;
    private Integer trangThaiCoc;     // 0 Chưa nhận cọc, 1 Đã nhận cọc, 2 Đã hoàn cọc
    private String tenTrangThaiCoc;
    // Chỉ điền trong kết quả chuyển đơn (CSDL mới không lưu id_hoa_don trên phiếu).
    private Integer idHoaDon;
    private String maHoaDon;
    /** #276: đường dẫn QR mô phỏng trả cọc (chỉ có trong kết quả đăng ký khi QR mô phỏng bật và chưa nhận cọc). */
    private String qrGiaLap;
}
