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
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Bảng hoa_don theo CSDL mới. trang_thai / loai_hoa_don: xem
 * {@link com.vn.test.bshoes.service.HoaDonTrangThai}. Thanh toán nằm ở thanh_toan_hoa_don;
 * phi_ship / ngay_giao_du_kien thêm lại cho đơn giao (UC-AD-39).
 */
@Getter
@Setter
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "hoa_don", schema = "dbo")
public class HoaDon {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_hoa_don", nullable = false)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_khach_hang")
    private com.vn.test.bshoes.entity.KhachHang idKhachHang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_phieu_giam_gia")
    private com.vn.test.bshoes.entity.PhieuGiamGia idPhieuGiamGia;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_nhan_vien")
    private com.vn.test.bshoes.entity.NhanVien idNhanVien;

    @Column(name = "ma_hoa_don", length = 20, nullable = false)
    private String maHoaDon;

    @Column(name = "tong_tien_ban_dau", nullable = false)
    private BigDecimal tongTienBanDau;

    @Column(name = "tien_giam_gia", nullable = false)
    private BigDecimal tienGiamGia;

    @Column(name = "tong_tien_phai_tra", nullable = false)
    private BigDecimal tongTienPhaiTra;

    @Column(name = "tong_tien_da_thanh_toan", nullable = false)
    private BigDecimal tongTienDaThanhToan = BigDecimal.ZERO;

    @Column(name = "tien_con_thieu", nullable = false)
    private BigDecimal tienConThieu = BigDecimal.ZERO;

    /** UC-AD-39: phí vận chuyển server tính, đã cộng trong tong_tien_phai_tra. */
    @Column(name = "phi_ship", nullable = false)
    private BigDecimal phiShip = BigDecimal.ZERO;

    /** UC-AD-54: mã freeship của đơn; phiShip ở trên đã trừ tienGiamPhiShip. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_phieu_freeship")
    private com.vn.test.bshoes.entity.PhieuGiamGia idPhieuFreeship;

    @Column(name = "tien_giam_phi_ship", nullable = false)
    private BigDecimal tienGiamPhiShip = BigDecimal.ZERO;

    /** UC-AD-60: số điểm khách dùng cho đơn và tiền được trừ (đã trừ trong tong_tien_phai_tra). */
    @Column(name = "diem_su_dung", nullable = false)
    private Integer diemSuDung = 0;

    @Column(name = "tien_giam_diem", nullable = false)
    private BigDecimal tienGiamDiem = BigDecimal.ZERO;

    @Column(name = "ngay_giao_du_kien")
    private LocalDate ngayGiaoDuKien;

    /** UC-AD-91: hãng vận chuyển (GHTK / GHN / GRAB / AHAMOVE) của đơn giao tạo tại quầy. */
    @Column(name = "don_vi_van_chuyen", length = 20)
    private String donViVanChuyen;

    /** UC-AD-99: chi phí ship 2 chiều cửa hàng chịu khi đơn COD giao thất bại (null = không có). */
    @Column(name = "chi_phi_hoan_hang")
    private BigDecimal chiPhiHoanHang;

    /** #190: tiền cọc bắt buộc của đơn COD vượt ngưỡng (null / 0 = không phải đơn cọc). */
    @Column(name = "tien_coc")
    private BigDecimal tienCoc;

    /** #196: đơn COD không cọc chưa trừ tồn kho (trừ lúc nhân viên xác nhận). false = đã trừ như cũ. */
    @Column(name = "chua_tru_kho", nullable = false)
    private Boolean chuaTruKho = false;

    /** UC-AD-99: số tiền phải hoàn cho khách (đơn trả trước hoàn hàng / đơn quầy quá hạn lấy). */
    @Column(name = "tien_hoan")
    private BigDecimal tienHoan;

    /** UC-AD-99: lúc nhân viên xác nhận đã hoàn tiền (null = chưa hoàn). */
    @Column(name = "ngay_hoan_tien")
    private Instant ngayHoanTien;

    /** UC-AD-99: hạn khách đến lấy hàng của đơn quầy Chờ khách lấy (trạng thái 7). */
    @Column(name = "han_lay_hang")
    private Instant hanLayHang;

    @Nationalized
    @Column(name = "ten_nguoi_nhan", length = 100)
    private String tenNguoiNhan;

    // Cột DDL là varchar (số điện thoại chỉ có chữ số) nên không @Nationalized: bind
    // NVARCHAR vào cột VARCHAR làm SQL Server ép kiểu ngầm cả cột, mất index seek ở
    // truy vấn tra đơn theo số điện thoại.
    @Column(name = "so_dien_thoai", length = 20)
    private String soDienThoai;

    @Nationalized
    @Column(name = "dia_chi")
    private String diaChi;

    @Nationalized
    @Column(name = "ghi_chu")
    private String ghiChu;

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

    @Column(name = "trang_thai", nullable = false)
    private Integer trangThai;

    /** false = POS (tại quầy), true = Online. */
    @Column(name = "loai_hoa_don", nullable = false)
    private Boolean loaiHoaDon;

    @OneToMany(mappedBy = "idHoaDon")
    private Set<com.vn.test.bshoes.entity.HoaDonChiTiet> hoaDonChiTiets = new LinkedHashSet<>();

    @OneToMany(mappedBy = "idHoaDon")
    private Set<com.vn.test.bshoes.entity.LichSuHoaDon> lichSuHoaDons = new LinkedHashSet<>();
}
