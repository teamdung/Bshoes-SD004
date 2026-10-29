package com.vn.test.bshoes.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PosSanPhamDto {
    private Integer id;              // id_san_pham_chi_tiet (biến thể)
    // Mã thật của biến thể (san_pham_chi_tiet.sku) — dùng cho quét QR / nhập mã.
    // Trước đây DTO không có trường này nên POS tự bịa 'SP1', 'SP2'... rồi tra
    // /san-pham-chi-tiet/by-ma/sp1 và luôn nhận 404.
    private String ma;
    private Integer idSanPham;       // sản phẩm cha — storefront cần để mở trang chi tiết
    private String maSanPham;        // mã sản phẩm cha — để tạo đường dẫn /san-pham/<slug>-<mã> (UC-AD-63)
    private String ten;
    private String mau;
    private String size;
    private Integer ton;
    private BigDecimal gia;          // giá đang bán (giá sau giảm nếu có chương trình, UC-AD-25)
    private BigDecimal giaGoc;       // don_gia của biến thể
    private String chuongTrinh;      // tên chương trình giảm giá đang áp dụng, nếu có
    private String imageUrl;
    private Integer idLoaiSanPham;   // danh mục sản phẩm — storefront cần để lọc theo danh mục
    private String loaiSP;           // tên danh mục hiển thị
    private String thuongHieu;       // thương hiệu thật — storefront lọc theo hãng
    private Integer trangThai;       // 0 Ngừng bán, 1 Đang bán, 2 Hết hàng, 3 Đặt trước
    private LocalDate ngayDuKienRaMat;
    private LocalDate ngayDuKienCoHang; // storefront hiện cho khách đặt trước
    private Integer thoiHanBaoHanh;  // số tháng bảo hành của sản phẩm cha
}
