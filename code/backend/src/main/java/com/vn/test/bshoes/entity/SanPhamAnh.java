package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Ảnh sản phẩm (UC-AD-47). id_mau_sac null = ảnh chung cho mọi màu; có giá trị = ảnh riêng
 * của màu đó. Thứ tự hiển thị theo thu_tu.
 */
@Getter
@Setter
@Entity
@NoArgsConstructor
@Table(name = "san_pham_anh", schema = "dbo")
public class SanPhamAnh {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_san_pham_anh", nullable = false)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_san_pham", nullable = false)
    private SanPham idSanPham;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_mau_sac")
    private MauSac idMauSac;

    @Column(name = "duong_dan", nullable = false, length = 500)
    private String duongDan;

    @Column(name = "thu_tu", nullable = false)
    private Integer thuTu;

    @Column(name = "ngay_tao", nullable = false)
    private Instant ngayTao;
}
