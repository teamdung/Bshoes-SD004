package com.vn.test.bshoes.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class HoaDonChiTietDto {
    private Integer id;
    private Integer idSanPhamChiTiet;   // variant id — lets the POS sync its cart from the server
    private String ten;
    private String sku;                 // snapshot hoa_don_chi_tiet.sku — còn đúng khi biến thể đã hết tồn
    private Integer soLuong;
    private BigDecimal donGia;
    private BigDecimal thanhTien;
    private String anh;                 // #188: ảnh sản phẩm (theo màu) — chỉ có ở API chi tiết một hóa đơn
}
