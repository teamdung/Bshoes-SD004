package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Một mã giảm giá khách đã bấm "Lưu" vào ví (UC-AD-54). */
@Getter
@Setter
@Entity
@NoArgsConstructor
@Table(name = "vi_voucher", schema = "dbo")
public class ViVoucher {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_vi_voucher", nullable = false)
    private Integer id;

    @Column(name = "id_khach_hang", nullable = false)
    private Integer idKhachHang;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_phieu_giam_gia", nullable = false)
    private PhieuGiamGia idPhieuGiamGia;

    @Column(name = "ngay_luu", nullable = false)
    private Instant ngayLuu;
}
