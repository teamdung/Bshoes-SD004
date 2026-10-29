package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Nationalized;

import java.math.BigDecimal;
import java.time.Instant;

/** Phiếu nhập kho (UC-AD-58): một lần hàng về, gồm nhiều dòng biến thể. */
@Getter
@Setter
@Entity
@NoArgsConstructor
@Table(name = "phieu_nhap_kho", schema = "dbo")
public class PhieuNhapKho {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_phieu_nhap_kho", nullable = false)
    private Integer id;

    @Column(name = "ma_phieu_nhap", nullable = false, length = 20)
    private String maPhieuNhap;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_nhan_vien")
    private NhanVien idNhanVien;

    @Column(name = "ngay_nhap", nullable = false)
    private Instant ngayNhap;

    @Nationalized
    @Column(name = "ghi_chu")
    private String ghiChu;

    @Column(name = "tong_so_luong", nullable = false)
    private Integer tongSoLuong;

    @Column(name = "tong_tien", nullable = false, precision = 19, scale = 2)
    private BigDecimal tongTien;

    @Nationalized
    @Column(name = "nguoi_tao", length = 100)
    private String nguoiTao;
}
