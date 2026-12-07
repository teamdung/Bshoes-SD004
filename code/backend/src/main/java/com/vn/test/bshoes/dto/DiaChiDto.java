package com.vn.test.bshoes.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DiaChiDto {
    private Integer id;
    private Integer idKhachHang;
    private Boolean diaChiMacDinh;   // true = địa chỉ giao hàng mặc định (cờ BIT, không phải chuỗi)
    private String thanhPho;
    private String phuong;
    private String diaChiThem;       // số nhà, đường
    private Boolean trangThai;
    private String nguoiTao;
    private java.time.Instant ngayTao;
    private String nguoiCapNhat;
    private java.time.Instant ngayCapNhat;
    private Integer maTinh;          // UC-AD-40: mã tỉnh / thành phố (danh mục 2025)
    private Integer maPhuong;        // UC-AD-40: mã phường / xã; null = địa chỉ cũ nhập tay
    private String tenNguoiNhan;     // #184
    private String sdtNguoiNhan;     // #184
}
