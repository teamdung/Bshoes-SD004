package com.vn.test.bshoes.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NhanVienDto {
    private Integer id;
    private String ma;
    private String ten;
    private String taiKhoan;
    private String email;
    private String sdt;
    private String cccd;
    private String chucVu;
    private String gioiTinh;
    private String vaiTro;
    private Boolean trangThai;
    private Integer idVaiTro;
    private String matKhau;
    // #159: mật khẩu hệ thống vừa sinh — chỉ có trong phản hồi tạo nhân viên, để admin xem / sao chép 1 lần.
    private String matKhauTuSinh;
    // #182: ngày sinh yyyy-MM-dd, địa chỉ "số nhà đường, phường / xã, tỉnh / thành", ảnh đại diện
    private String ngaySinh;
    private String diaChi;
    private String anh;
}
