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
 * Phiếu đăng ký đặt trước (pre-order) một biến thể chưa có hàng.
 *
 * CSDL mới: không còn ma_dat_truoc / id_hoa_don / ngày tạo-cập nhật / trang_thai_xoa;
 * id_khach_hang bắt buộc; ten/sdt/email là snapshot thông tin khách lúc đăng ký.
 */
@Getter
@Setter
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "dat_truoc", schema = "dbo")
public class DatTruoc {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_dat_truoc", nullable = false)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_san_pham_chi_tiet", nullable = false)
    private SanPhamChiTiet idSanPhamChiTiet;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_khach_hang", nullable = false)
    private KhachHang idKhachHang;

    @Nationalized
    @Column(name = "ten_khach_hang", length = 100, nullable = false)
    private String tenKhachHang;

    @Column(name = "so_dien_thoai", length = 20)
    private String soDienThoai;

    @Column(name = "email", length = 100)
    private String email;

    @ColumnDefault("getdate()")
    @Column(name = "ngay_dang_ky", nullable = false)
    private Instant ngayDangKy;

    @Column(name = "ngay_du_kien")
    private Instant ngayDuKien;

    @ColumnDefault("1")
    @Column(name = "so_luong", nullable = false)
    private Integer soLuong;

    /** Xem {@link TrangThaiDatTruoc}: 0 Đang chờ, 1 Đã thông báo, 2 Đã chuyển đơn, 3 Hủy. */
    @ColumnDefault("0")
    @Column(name = "trang_thai", nullable = false)
    private Integer trangThai;

    @Nationalized
    @Column(name = "ghi_chu")
    private String ghiChu;

    /** Tiền cọc, tối thiểu 15% giá trị phiếu (UC-AD-31, xem DatCocRules). */
    @ColumnDefault("0")
    @Column(name = "tien_coc", nullable = false, precision = 18, scale = 2)
    private BigDecimal tienCoc;

    /** 0 Chưa nhận cọc, 1 Đã nhận cọc, 2 Đã hoàn cọc. */
    @ColumnDefault("0")
    @Column(name = "trang_thai_coc", nullable = false)
    private Integer trangThaiCoc;

    /** Địa chỉ giao khi tạo đơn; trống = nhận tại cửa hàng. */
    @Nationalized
    @Column(name = "dia_chi")
    private String diaChi;

    /** Hiển thị: DT0001… (CSDL mới không còn cột mã nên suy ra từ id). */
    public String getMa() {
        return id == null ? null : String.format("DT%04d", id);
    }

    @PrePersist
    void macDinh() {
        if (ngayDangKy == null) ngayDangKy = Instant.now();
        if (soLuong == null) soLuong = 1;
        if (trangThai == null) trangThai = TrangThaiDatTruoc.DANG_CHO;
        if (tienCoc == null) tienCoc = BigDecimal.ZERO;
        if (trangThaiCoc == null) trangThaiCoc = 0;
    }
}
