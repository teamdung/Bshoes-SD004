package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Một sản phẩm khách đã đăng nhập bấm tim (UC-AD-56). */
@Getter
@Setter
@Entity
@NoArgsConstructor
@Table(name = "yeu_thich", schema = "dbo")
public class YeuThich {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_yeu_thich", nullable = false)
    private Integer id;

    @Column(name = "id_khach_hang", nullable = false)
    private Integer idKhachHang;

    @Column(name = "id_san_pham", nullable = false)
    private Integer idSanPham;

    @Column(name = "ngay_tao", nullable = false)
    private Instant ngayTao;
}
