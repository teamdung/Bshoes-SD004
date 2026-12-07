package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.Nationalized;

import java.time.Instant;

@Getter
@Setter
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "dia_chi", schema = "dbo")
public class DiaChi {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_dia_chi", nullable = false)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_khach_hang")
    private com.vn.test.bshoes.entity.KhachHang idKhachHang;

    // BIT: địa chỉ giao hàng mặc định của khách (mỗi khách tối đa 1). KHÔNG phải số nhà / đường —
    // phần đó nằm ở dia_chi_them.
    @Column(name = "dia_chi_mac_dinh", nullable = false)
    private Boolean diaChiMacDinh;

    @Nationalized
    @Column(name = "thanh_pho", length = 100)
    private String thanhPho;

    @Nationalized
    @Column(name = "phuong", length = 100)
    private String phuong;

    // UC-AD-40: mã tỉnh / mã phường-xã theo danh mục hành chính 2025 (resources/dvhc). Tên ở
    // thanh_pho / phuong được lấy từ danh mục theo mã. NULL = địa chỉ cũ nhập tay, vẫn hiển thị.
    @Column(name = "ma_tinh")
    private Integer maTinh;

    @Column(name = "ma_phuong")
    private Integer maPhuong;

    /** #184: người nhận + SĐT người nhận (NULL = dùng tên / SĐT của khách). */
    @Nationalized
    @Column(name = "ten_nguoi_nhan", length = 100)
    private String tenNguoiNhan;

    @Column(name = "sdt_nguoi_nhan", length = 20)
    private String sdtNguoiNhan;

    // Số nhà, đường, ghi chú giao hàng.
    @Nationalized
    @Column(name = "dia_chi_them")
    private String diaChiThem;

    @Nationalized
    @Column(name = "nguoi_tao", length = 50)
    private String nguoiTao;

    @Nationalized
    @Column(name = "nguoi_cap_nhat", length = 50)
    private String nguoiCapNhat;

    @ColumnDefault("getdate()")
    @Column(name = "ngay_tao")
    private Instant ngayTao;

    @ColumnDefault("getdate()")
    @Column(name = "ngay_cap_nhat")
    private Instant ngayCapNhat;

    @Column(name = "trang_thai")
    private Boolean trangThai;

    @ColumnDefault("0")
    @Column(name = "trang_thai_xoa")
    private Boolean trangThaiXoa;

}