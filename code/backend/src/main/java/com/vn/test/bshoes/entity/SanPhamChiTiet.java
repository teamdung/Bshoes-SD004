package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.Nationalized;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

@Getter
@Setter
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "san_pham_chi_tiet", schema = "dbo")
public class SanPhamChiTiet {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_san_pham_chi_tiet", nullable = false)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_san_pham")
    private SanPham idSanPham;

    // Màu sắc và kích cỡ là thuộc tính của BIẾN THỂ, không phải của sản phẩm cha.
    // Bắt buộc, nếu không hai biến thể của cùng một sản phẩm sẽ không phân biệt được.
    @NotNull(message = "Biến thể phải có kích cỡ")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_kich_co")
    private KichCo idKichCo;

    @NotNull(message = "Biến thể phải có màu sắc")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_mau_sac")
    private MauSac idMauSac;

    /** Mã biến thể (SKU), duy nhất toàn hệ thống — dùng cho quét QR / nhập mã ở POS. */
    @Column(name = "sku", length = 50, nullable = false, unique = true)
    private String sku;

    @NotNull(message = "Biến thể phải có số lượng tồn")
    @Min(value = 0, message = "Số lượng tồn không được âm")
    @Column(name = "so_luong_ton")
    private Integer soLuongTon;

    @NotNull(message = "Biến thể phải có đơn giá")
    @DecimalMin(value = "1", message = "Đơn giá phải lớn hơn 0")
    @Column(name = "don_gia")
    private BigDecimal donGia;

    /**
     * Giá nhập (giá vốn) cho báo cáo ROI (UC-AD-22). NULL = chưa khai báo: biến thể đó
     * không được tính vào ROI. Không bắt buộc, nhưng nếu có thì không âm.
     */
    @DecimalMin(value = "0", message = "Giá nhập không được âm")
    @Column(name = "gia_nhap")
    private BigDecimal giaNhap;

    /** Ngày dự kiến biến thể bắt đầu bán. */
    @Column(name = "ngay_du_kien_ra_mat")
    private LocalDateTime ngayDuKienRaMat;

    /** Ngày dự kiến nhập hàng / có hàng — hiển thị cho khách đặt trước. */
    @Column(name = "ngay_du_kien_co_hang")
    private LocalDateTime ngayDuKienCoHang;

    @ColumnDefault("getdate()")
    @Column(name = "ngay_tao")
    private Instant ngayTao;

    @ColumnDefault("getdate()")
    @Column(name = "ngay_cap_nhat")
    private Instant ngayCapNhat;

    @Nationalized
    @Column(name = "nguoi_tao", length = 50)
    private String nguoiTao;

    @Nationalized
    @Column(name = "nguoi_cap_nhat", length = 50)
    private String nguoiCapNhat;

    /** Trạng thái bán, xem {@link TrangThaiBienThe}: 0 Ngừng bán, 1 Đang bán, 2 Hết hàng, 3 Đặt trước. */
    @ColumnDefault("1")
    @Column(name = "trang_thai", nullable = false)
    private Integer trangThai;

    @ColumnDefault("0")
    @Column(name = "trang_thai_xoa")
    private Boolean trangThaiXoa;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    /** Tồn <= mức này thì vào danh sách "Sắp hết hàng" (UC-AD-58). Mặc định 5. */
    @Column(name = "ton_toi_thieu", nullable = false)
    private Integer tonToiThieu = 5;

    @OneToMany(mappedBy = "idSanPhamChiTiet")
    private Set<HoaDonChiTiet> hoaDonChiTiets = new LinkedHashSet<>();

    /**
     * Biến thể MỚI chỉ được mở bán khi có giá > 0. Đây chính là chỗ chặn lỗi "sản phẩm
     * bày bán mà không có giá": không thể tạo một biến thể rỗng rồi để nó nằm trong danh
     * sách đang bán. Có giá nhưng tồn 0 thì là Hết hàng — trừ khi người tạo chọn Đặt trước
     * hoặc Ngừng bán.
     */
    @PrePersist
    void moBanKhiDuDieuKien() {
        // ngay_tao / ngay_cap_nhat NOT NULL: Hibernate ghi NULL tường minh nên DEFAULT
        // GETDATE() của cột không được áp — phải tự đặt.
        Instant now = Instant.now();
        if (ngayTao == null) ngayTao = now;
        ngayCapNhat = now;
        if (trangThaiXoa == null) trangThaiXoa = false;
        if (!coGiaBan()) {
            trangThai = TrangThaiBienThe.NGUNG_BAN;
        } else if (trangThai == null || trangThai == TrangThaiBienThe.DANG_BAN) {
            trangThai = soLuongTon != null && soLuongTon > 0 ? TrangThaiBienThe.DANG_BAN : TrangThaiBienThe.HET_HANG;
        }
    }

    /**
     * Khi cập nhật thì chỉ giá mới là điều kiện cứng. Hết hàng KHÔNG tự chuyển sang
     * ngừng bán: {@code SanPhamChiTietRepository.findForStore()} cố ý giữ lại biến thể
     * tồn 0 để khách đặt trước, nên tự tắt sẽ làm hỏng luồng đó.
     *
     * Lưu ý: decrementStock/incrementStock là bulk JPQL nên không kích hoạt callback
     * này — đúng như mong muốn, bán hết hàng không được đổi trạng thái.
     */
    @PreUpdate
    void dongBanKhiMatGia() {
        ngayCapNhat = Instant.now();
        if (!coGiaBan()) trangThai = TrangThaiBienThe.NGUNG_BAN;
    }

    private boolean coGiaBan() {
        return donGia != null && donGia.signum() > 0;
    }
}
