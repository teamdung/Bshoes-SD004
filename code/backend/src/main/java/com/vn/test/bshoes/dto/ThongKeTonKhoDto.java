package com.vn.test.bshoes.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** Một dòng báo cáo tồn kho theo biến thể (UC-AD-23). */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ThongKeTonKhoDto {
    private Integer idSanPhamChiTiet;
    private String sku;
    private String tenSanPham;
    private String mauSac;
    private String kichCo;
    private Integer soLuongTon;
    private Integer daBan30Ngay;     // đã bán trong 30 ngày (hóa đơn Hoàn thành)
    private BigDecimal donGia;
    private BigDecimal giaTriTon;    // soLuongTon × donGia
    private Boolean sapHet;          // soLuongTon <= ngưỡng cảnh báo
}
