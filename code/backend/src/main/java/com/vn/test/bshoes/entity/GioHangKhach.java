package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Một dòng giỏ hàng lưu trên server của khách đã đăng nhập (UC-AD-57). */
@Getter
@Setter
@Entity
@NoArgsConstructor
@Table(name = "gio_hang_khach", schema = "dbo")
public class GioHangKhach {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_gio_hang_khach", nullable = false)
    private Integer id;

    @Column(name = "id_khach_hang", nullable = false)
    private Integer idKhachHang;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_san_pham_chi_tiet", nullable = false)
    private SanPhamChiTiet idSanPhamChiTiet;

    @Column(name = "so_luong", nullable = false)
    private Integer soLuong;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private Instant ngayCapNhat;
}
