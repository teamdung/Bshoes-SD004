package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Nationalized;

import java.time.LocalDateTime;

/**
 * Hàng khách gửi trả về (bảng san_pham_tra_ve). trang_thai: 0 Chờ kiểm tra,
 * 1 Nhập lại kho, 2 Trả nhà máy — xem TraHangCodes.
 */
@Getter
@Setter
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "san_pham_tra_ve", schema = "dbo")
public class SanPhamTraVe {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_san_pham_tra_ve", nullable = false)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_phieu_tra_hang_chi_tiet", nullable = false)
    private PhieuTraHangChiTiet phieuTraHangChiTiet;

    @Column(name = "id_san_pham_chi_tiet", nullable = false)
    private Integer idSanPhamChiTiet;

    @Column(name = "sku", length = 50, nullable = false)
    private String sku;

    @Column(name = "so_luong", nullable = false)
    private Integer soLuong;

    @Column(name = "ngay_tra_ve", nullable = false)
    private LocalDateTime ngayTraVe;

    @Column(name = "id_nv_kiem_tra")
    private Integer idNvKiemTra;

    @Nationalized
    @Column(name = "ghi_chu")
    private String ghiChu;

    @Column(name = "trang_thai", nullable = false)
    private Integer trangThai;
}
