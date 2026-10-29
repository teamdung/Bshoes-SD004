package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Nationalized;

import java.time.Instant;

/**
 * Một lần tồn kho của biến thể thay đổi (UC-AD-58). Bảng do trigger TR_spct_bien_dong_ton
 * ghi — ứng dụng chỉ đọc. Loại: KHOI_TAO, NHAP, DIEU_CHINH, XUAT, HOAN.
 */
@Getter
@Setter
@Entity
@NoArgsConstructor
@Table(name = "bien_dong_ton_kho", schema = "dbo")
public class BienDongTonKho {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_bien_dong_ton_kho", nullable = false)
    private Integer id;

    @Column(name = "id_san_pham_chi_tiet", nullable = false)
    private Integer idSanPhamChiTiet;

    @Column(name = "loai", nullable = false, length = 20)
    private String loai;

    @Column(name = "so_luong_thay_doi", nullable = false)
    private Integer soLuongThayDoi;

    @Column(name = "ton_truoc", nullable = false)
    private Integer tonTruoc;

    @Column(name = "ton_sau", nullable = false)
    private Integer tonSau;

    @Nationalized
    @Column(name = "tham_chieu", length = 50)
    private String thamChieu;

    @Nationalized
    @Column(name = "nguoi_thuc_hien", length = 100)
    private String nguoiThucHien;

    @Column(name = "thoi_gian", nullable = false)
    private Instant thoiGian;
}
