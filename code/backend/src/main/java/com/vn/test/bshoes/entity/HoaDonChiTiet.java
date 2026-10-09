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
 * Bảng hoa_don_chi_tiet theo CSDL mới. sku / ten_san_pham / don_gia là SNAPSHOT lúc
 * bán: đổi giá hay đổi tên sản phẩm sau này không làm sai hóa đơn cũ. CSDL mới không
 * còn xóa mềm dòng hàng (bỏ trang_thai, trang_thai_xoa).
 */
@Getter
@Setter
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "hoa_don_chi_tiet", schema = "dbo")
public class HoaDonChiTiet {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_hoa_don_chi_tiet", nullable = false)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_hoa_don", nullable = false)
    private HoaDon idHoaDon;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_san_pham_chi_tiet", nullable = false)
    private com.vn.test.bshoes.entity.SanPhamChiTiet idSanPhamChiTiet;

    @Column(name = "sku", length = 50, nullable = false)
    private String sku;

    @Nationalized
    @Column(name = "ten_san_pham", length = 100, nullable = false)
    private String tenSanPham;

    @Column(name = "don_gia", nullable = false)
    private BigDecimal donGia;

    @Column(name = "so_luong", nullable = false)
    private Integer soLuong;

    @Column(name = "tien_giam", nullable = false)
    private BigDecimal tienGiam = BigDecimal.ZERO;

    @Column(name = "thanh_tien", nullable = false)
    private BigDecimal thanhTien;

    @ColumnDefault("getdate()")
    @Column(name = "ngay_tao", nullable = false)
    private Instant ngayTao;
}
