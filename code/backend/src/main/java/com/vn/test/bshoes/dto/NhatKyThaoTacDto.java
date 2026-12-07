package com.vn.test.bshoes.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NhatKyThaoTacDto {
    private Integer id;
    private String nguoiThaoTac;
    private String hanhDong;
    private String hanhDongHienThi;
    private String doiTuong;
    private String doiTuongId;
    private String giaTriCu;
    private String giaTriMoi;
    private String moTa;
    private Instant thoiGian;
}
