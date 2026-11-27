package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.Nationalized;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

@Getter
@Setter
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "khach_hang", schema = "dbo")
public class KhachHang {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_khach_hang", nullable = false)
    private Integer id;

    @Column(name = "ma_khach_hang", length = 20)
    private String maKhachHang;

    @Nationalized
    @Column(name = "ten_khach_hang", length = 100)
    private String tenKhachHang;

    @Nationalized
    @Column(name = "gioi_tinh", length = 10)
    private String gioiTinh;

    // Cột DDL là varchar, không @Nationalized (xem ghi chú cùng chỗ ở HoaDon).
    @Column(name = "so_dien_thoai", length = 20)
    private String soDienThoai;

    @Nationalized
    @Column(name = "dia_chi")
    private String diaChi;

    /** #184: ngày sinh (không bắt buộc). */
    @Column(name = "ngay_sinh")
    private java.time.LocalDate ngaySinh;

    /** #184: ảnh đại diện. */
    @Nationalized
    @Column(name = "anh", length = 500)
    private String anh;

    // UC-AD-60: điểm thưởng hiện có. Khởi tạo 0 vì Hibernate gửi giá trị trường (kể cả null),
    // DEFAULT 0 của CSDL không có tác dụng. Chỉ đổi qua KhachHangRepository.congDiem (không âm).
    @Column(name = "diem_tich_luy", nullable = false)
    private Integer diemTichLuy = 0;

    /** UC-MH-04: lúc quản lý gỡ hạn chế COD — chỉ đếm đơn boom hàng sau mốc này. */
    @Column(name = "go_han_che_cod_luc")
    private java.time.Instant goHanCheCodLuc;

    @Column(name = "email", length = 100)
    private String email;

    /** #198: email đã xác thực bằng OTP (hoặc Google). Chỉ tính là đã xác thực khi trùng email hiện tại. */
    @Column(name = "email_da_xac_thuc", length = 100)
    private String emailDaXacThuc;

    /** #198: email hiện tại đã được xác thực chưa (đổi email thì phải xác thực lại). */
    public boolean daXacThucEmail() {
        return email != null && !email.isBlank() && emailDaXacThuc != null && emailDaXacThuc.equalsIgnoreCase(email.trim());
    }

    @Column(name = "mat_khau", length = 255)
    private String matKhau;

    @Nationalized
    @Column(name = "nguoi_tao_ma", length = 50)
    private String nguoiTaoMa;

    @Nationalized
    @Column(name = "nguoi_cap_nhat", length = 50)
    private String nguoiCapNhat;

    @ColumnDefault("getdate()")
    @Column(name = "ngay_tao_ma")
    private Instant ngayTaoMa;

    @ColumnDefault("getdate()")
    @Column(name = "ngay_cap_nhat")
    private Instant ngayCapNhat;

    @Column(name = "trang_thai")
    private Boolean trangThai;

    @ColumnDefault("0")
    @Column(name = "trang_thai_xoa")
    private Boolean trangThaiXoa;

    /** UC-AD-62: mã tài khoản Google ("sub") đã liên kết; null = chưa đăng nhập Google lần nào. */
    @Column(name = "google_sub", length = 64)
    private String googleSub;

    /** UC-AD-70: id người dùng Zalo đã liên kết; null = chưa đăng nhập Zalo lần nào. */
    @Column(name = "zalo_id", length = 64)
    private String zaloId;

    /** UC-AD-84: tên đăng nhập (tùy chọn, không trùng) — đăng nhập ngoài email / số điện thoại. */
    @Column(name = "ten_dang_nhap", length = 50)
    private String tenDangNhap;

    @OneToMany(mappedBy = "idKhachHang")
    private Set<DiaChi> diaChis = new LinkedHashSet<>();

    @OneToMany(mappedBy = "idKhachHang")
    private Set<HoaDon> hoaDons = new LinkedHashSet<>();

}