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

/** Chương trình giảm giá theo sản phẩm (UC-AD-25). loai_giam_gia: 0 = %, 1 = số tiền. */
@Getter
@Setter
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "chuong_trinh_giam_gia", schema = "dbo")
public class ChuongTrinhGiamGia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_chuong_trinh", nullable = false)
    private Integer id;

    @Column(name = "ma_chuong_trinh", length = 20, nullable = false)
    private String maChuongTrinh;

    @Nationalized
    @Column(name = "ten_chuong_trinh", length = 150, nullable = false)
    private String tenChuongTrinh;

    @Column(name = "loai_giam_gia", nullable = false)
    private Integer loaiGiamGia;

    @Column(name = "gia_tri_giam", nullable = false)
    private BigDecimal giaTriGiam;

    @Column(name = "giam_toi_da")
    private BigDecimal giamToiDa;

    @Column(name = "don_toi_thieu")
    private BigDecimal donToiThieu;

    @Column(name = "so_luong")
    private Integer soLuong;

    @Column(name = "thoi_gian_bat_dau", nullable = false)
    private Instant thoiGianBatDau;

    @Column(name = "thoi_gian_ket_thuc", nullable = false)
    private Instant thoiGianKetThuc;

    @ColumnDefault("1")
    @Column(name = "trang_thai", nullable = false)
    private Boolean trangThai;

    @ColumnDefault("0")
    @Column(name = "trang_thai_xoa", nullable = false)
    private Boolean trangThaiXoa;

    @Nationalized
    @Column(name = "nguoi_tao", length = 50)
    private String nguoiTao;

    @Nationalized
    @Column(name = "nguoi_cap_nhat", length = 50)
    private String nguoiCapNhat;

    @ColumnDefault("getdate()")
    @Column(name = "ngay_tao", nullable = false)
    private Instant ngayTao;

    @ColumnDefault("getdate()")
    @Column(name = "ngay_cap_nhat", nullable = false)
    private Instant ngayCapNhat;
}
