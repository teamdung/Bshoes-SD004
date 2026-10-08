package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.Nationalized;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Một lần thanh toán của hóa đơn (một hóa đơn có thể trả nhiều lần / nhiều phương thức).
 * trang_thai: 0 Chờ thanh toán, 1 Thành công, 2 Thất bại, 3 Hoàn tiền.
 */
@Getter
@Setter
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "thanh_toan_hoa_don", schema = "dbo")
public class ThanhToanHoaDon {
    public static final int CHO_THANH_TOAN = 0;
    public static final int THANH_CONG = 1;
    public static final int THAT_BAI = 2;
    public static final int HOAN_TIEN = 3;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_thanh_toan", nullable = false)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_hoa_don", nullable = false)
    private HoaDon idHoaDon;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_phuong_thuc_thanh_toan", nullable = false)
    private PhuongThucThanhToan idPhuongThucThanhToan;

    @Column(name = "so_tien", nullable = false)
    private BigDecimal soTien;

    @Column(name = "ma_giao_dich", length = 100)
    private String maGiaoDich;

    @Column(name = "ma_tra_soat", length = 100)
    private String maTraSoat;

    @ColumnDefault("getdate()")
    @Column(name = "thoi_gian_thanh_toan", nullable = false)
    private Instant thoiGianThanhToan;

    @ColumnDefault("0")
    @Column(name = "trang_thai", nullable = false)
    private Integer trangThai;

    @Nationalized
    @Column(name = "ghi_chu")
    private String ghiChu;

    @Nationalized
    @Column(name = "nguoi_tao", length = 50)
    private String nguoiTao;

    @ColumnDefault("getdate()")
    @Column(name = "ngay_tao", nullable = false)
    private Instant ngayTao;
}
