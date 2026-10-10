package com.vn.test.bshoes.dto;

import lombok.Data;

/** Một lô hàng khách trả về (san_pham_tra_ve) cho tab "Sản phẩm trả về" của M-21. */
@Data
public class SanPhamTraVeDto {
    private Integer id;
    private Integer idPhieu;
    private String maPhieu;
    private Integer idSanPhamChiTiet;
    private String sku;
    private String tenSanPham;
    private Integer soLuong;
    private String ngayTraVe;
    private Integer idNvKiemTra;
    private String ghiChu;
    private Integer trangThai;
    private String trangThaiText;
}
