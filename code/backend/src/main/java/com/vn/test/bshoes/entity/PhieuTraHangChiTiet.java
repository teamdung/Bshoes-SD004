package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Nationalized;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Một dòng hàng trong phiếu trả hàng / bảo hành, chụp lại sku/tên/đơn giá lúc tạo phiếu. */
@Getter
@Setter
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "phieu_tra_hang_chi_tiet", schema = "dbo")
public class PhieuTraHangChiTiet {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_phieu_tra_hang_chi_tiet", nullable = false)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_phieu_tra_hang", nullable = false)
    private PhieuTraHang phieuTraHang;

    @Column(name = "id_hoa_don_chi_tiet", nullable = false)
    private Integer idHoaDonChiTiet;

    @Column(name = "id_san_pham_chi_tiet", nullable = false)
    private Integer idSanPhamChiTiet;

    @Column(name = "sku", length = 50, nullable = false)
    private String sku;

    @Nationalized
    @Column(name = "ten_san_pham", length = 100, nullable = false)
    private String tenSanPham;

    @Column(name = "don_gia", nullable = false)
    private BigDecimal donGia;

    @Column(name = "so_luong", nullable = false)
    private Integer soLuong;

    @Column(name = "so_tien_hoan", nullable = false)
    private BigDecimal soTienHoan;

    @Nationalized
    @Column(name = "ly_do")
    private String lyDo;

    @Nationalized
    @Column(name = "ghi_chu")
    private String ghiChu;

    @Column(name = "ngay_tao", nullable = false)
    private LocalDateTime ngayTao;
}
