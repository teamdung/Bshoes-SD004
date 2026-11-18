package com.vn.test.bshoes.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PhieuGiamGiaDto {
    private Integer id;
    private String ma;
    private String ten;
    private Integer loai;
    private BigDecimal giaTri;
    private BigDecimal donToiThieu;
    private BigDecimal giamToiDa;
    private Integer soLuong;
    private String batDau;
    private String ketThuc;
    private Boolean trangThai;
    // #186: 0 công khai / 1 cá nhân, mô tả, khách nhận phiếu (cá nhân), số khách đã dùng
    private Integer loaiPhieu;
    private String moTa;
    private java.util.List<Integer> idKhachHangs;
    private Integer soDaDung;
    /** Chỉ có ở danh sách cho khách (UC-AD-29): dùng được ngay lúc này hay không, và vì sao. */
    private Boolean conHieuLuc;
    private String lyDo;
}
