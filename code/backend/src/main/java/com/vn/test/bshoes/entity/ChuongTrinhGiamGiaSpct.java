package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Biến thể được gán vào chương trình giảm giá: giá gốc / giá sau giảm chụp lúc gán, giới hạn
 * số suất (NULL = không giới hạn) và số đã bán (UC-AD-25).
 */
@Getter
@Setter
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "chuong_trinh_giam_gia_spct", schema = "dbo")
public class ChuongTrinhGiamGiaSpct {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_chuong_trinh_spct", nullable = false)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_chuong_trinh", nullable = false)
    private ChuongTrinhGiamGia idChuongTrinh;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_san_pham_chi_tiet", nullable = false)
    private SanPhamChiTiet idSanPhamChiTiet;

    @Column(name = "gia_goc", nullable = false)
    private BigDecimal giaGoc;

    @Column(name = "gia_sau_giam", nullable = false)
    private BigDecimal giaSauGiam;

    @Column(name = "gioi_han_so_luong")
    private Integer gioiHanSoLuong;

    @ColumnDefault("0")
    @Column(name = "so_luong_da_ban", nullable = false)
    private Integer soLuongDaBan;

    @ColumnDefault("1")
    @Column(name = "trang_thai", nullable = false)
    private Boolean trangThai;

    @ColumnDefault("0")
    @Column(name = "trang_thai_xoa", nullable = false)
    private Boolean trangThaiXoa;

    @ColumnDefault("getdate()")
    @Column(name = "ngay_tao", nullable = false)
    private Instant ngayTao;

    @ColumnDefault("getdate()")
    @Column(name = "ngay_cap_nhat", nullable = false)
    private Instant ngayCapNhat;
}
