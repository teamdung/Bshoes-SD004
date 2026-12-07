package com.vn.test.bshoes.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class KhachHangDto {
    private Integer id;
    private String ma;
    private String ten;
    private String gioiTinh;
    private String sdt;
    private String email;
    private String diaChi;
    private Boolean trangThai;
    private String nguoiTaoMa;
    private java.time.Instant ngayTaoMa;
    private String nguoiCapNhat;
    private java.time.Instant ngayCapNhat;
    // #184: ngày sinh yyyy-MM-dd (không bắt buộc), ảnh đại diện
    private String ngaySinh;
    private String anh;
    // #198: email hiện tại đã xác thực (OTP / Google) — điều kiện dùng COD
    private Boolean emailDaXacThuc;
}
