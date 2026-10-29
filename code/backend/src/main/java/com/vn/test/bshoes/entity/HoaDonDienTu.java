package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Nationalized;

import java.math.BigDecimal;
import java.time.Instant;

/** Hóa đơn điện tử mô phỏng của một hóa đơn Hoàn thành (UC-AD-67). Số tiền chốt lúc lập. */
@Getter
@Setter
@Entity
@NoArgsConstructor
@Table(name = "hoa_don_dien_tu", schema = "dbo")
public class HoaDonDienTu {
    public static final int EMAIL_CHUA_GUI = 0;
    public static final int EMAIL_DA_GUI = 1;
    public static final int EMAIL_LOI = 2;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_hoa_don_dien_tu", nullable = false)
    private Integer id;

    @Column(name = "id_hoa_don", nullable = false)
    private Integer idHoaDon;

    @Column(name = "ky_hieu", length = 10, nullable = false)
    private String kyHieu;

    @Column(name = "so_hoa_don", nullable = false)
    private Integer soHoaDon;

    @Column(name = "ma_tra_cuu", length = 20, nullable = false)
    private String maTraCuu;

    @Nationalized
    @Column(name = "ten_don_vi", length = 200, nullable = false)
    private String tenDonVi;

    @Column(name = "ma_so_thue", length = 14, nullable = false)
    private String maSoThue;

    @Nationalized
    @Column(name = "dia_chi", nullable = false)
    private String diaChi;

    @Column(name = "email", length = 100, nullable = false)
    private String email;

    @Column(name = "tien_truoc_thue", nullable = false)
    private BigDecimal tienTruocThue;

    @Column(name = "thue_suat", nullable = false)
    private Integer thueSuat;

    @Column(name = "tien_thue", nullable = false)
    private BigDecimal tienThue;

    @Column(name = "tong_thanh_toan", nullable = false)
    private BigDecimal tongThanhToan;

    @Column(name = "trang_thai_email", nullable = false)
    private Integer trangThaiEmail = EMAIL_CHUA_GUI;

    @Column(name = "ngay_lap", nullable = false)
    private Instant ngayLap;

    @Nationalized
    @Column(name = "nguoi_tao", length = 50)
    private String nguoiTao;
}
