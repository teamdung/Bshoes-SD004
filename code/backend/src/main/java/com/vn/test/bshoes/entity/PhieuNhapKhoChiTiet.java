package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Một dòng của phiếu nhập kho: biến thể + số lượng + giá nhập (có thể bỏ trống). */
@Getter
@Setter
@Entity
@NoArgsConstructor
@Table(name = "phieu_nhap_kho_chi_tiet", schema = "dbo")
public class PhieuNhapKhoChiTiet {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_phieu_nhap_kho_chi_tiet", nullable = false)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_phieu_nhap_kho", nullable = false)
    private PhieuNhapKho idPhieuNhapKho;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_san_pham_chi_tiet", nullable = false)
    private SanPhamChiTiet idSanPhamChiTiet;

    @Column(name = "so_luong", nullable = false)
    private Integer soLuong;

    @Column(name = "gia_nhap", precision = 19, scale = 2)
    private BigDecimal giaNhap;
}
