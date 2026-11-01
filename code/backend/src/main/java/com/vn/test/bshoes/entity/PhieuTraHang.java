package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Nationalized;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Phiếu trả hàng / bảo hành (bảng phieu_tra_hang của CSDL mới).
 *
 * Khóa ngoại sang hoa_don, khach_hang, nhan_vien giữ dạng Integer thay vì
 * quan hệ entity: các entity đó còn theo schema cũ (đang được đồng bộ ở issue
 * của module khác), map quan hệ vào sẽ làm Hibernate đọc cột không còn tồn tại.
 * Bộ mã trạng thái nằm ở {@link com.vn.test.bshoes.service.TraHangCodes}.
 */
@Getter
@Setter
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "phieu_tra_hang", schema = "dbo")
public class PhieuTraHang {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_phieu_tra_hang", nullable = false)
    private Integer id;

    @Column(name = "ma_phieu_tra", length = 20, nullable = false)
    private String maPhieuTra;

    @Column(name = "id_hoa_don", nullable = false)
    private Integer idHoaDon;

    @Column(name = "id_khach_hang")
    private Integer idKhachHang;

    @Column(name = "loai_phieu", nullable = false)
    private Integer loaiPhieu;

    @Column(name = "ngay_yeu_cau", nullable = false)
    private LocalDateTime ngayYeuCau;

    @Column(name = "id_nv_kiem_tra")
    private Integer idNvKiemTra;

    @Column(name = "ngay_kiem_tra")
    private LocalDateTime ngayKiemTra;

    @Column(name = "dat_dieu_kien")
    private Boolean datDieuKien;

    @Column(name = "trong_han")
    private Boolean trongHan;

    @Nationalized
    @Column(name = "ghi_chu_kiem_tra")
    private String ghiChuKiemTra;

    @Column(name = "id_nv_duyet")
    private Integer idNvDuyet;

    @Column(name = "ngay_duyet")
    private LocalDateTime ngayDuyet;

    @Column(name = "ket_qua_duyet")
    private Boolean ketQuaDuyet;

    @Nationalized
    @Column(name = "ghi_chu_duyet")
    private String ghiChuDuyet;

    /** UC-AD-52: ngày cửa hàng nhận được hàng khách gửi trả. */
    @Column(name = "ngay_nhan_hang_tra")
    private LocalDateTime ngayNhanHangTra;

    @Column(name = "hinh_thuc_xu_ly")
    private Integer hinhThucXuLy;

    @Column(name = "so_tien_hoan", nullable = false)
    private BigDecimal soTienHoan;

    @Column(name = "ngay_xu_ly")
    private LocalDateTime ngayXuLy;

    @Column(name = "trang_thai", nullable = false)
    private Integer trangThai;

    @Nationalized
    @Column(name = "nguoi_tao", length = 50)
    private String nguoiTao;

    @Nationalized
    @Column(name = "nguoi_cap_nhat", length = 50)
    private String nguoiCapNhat;

    @Column(name = "ngay_tao", nullable = false)
    private LocalDateTime ngayTao;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime ngayCapNhat;

    @Column(name = "trang_thai_xoa", nullable = false)
    private Boolean trangThaiXoa;

    @OneToMany(mappedBy = "phieuTraHang", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<PhieuTraHangChiTiet> chiTiet = new ArrayList<>();

    public void addChiTiet(PhieuTraHangChiTiet ct) {
        ct.setPhieuTraHang(this);
        chiTiet.add(ct);
    }

    /** UC-AD-52: ảnh / video khách gửi kèm. */
    @OneToMany(mappedBy = "phieuTraHang", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<BangChungTraHang> bangChung = new ArrayList<>();

    public void addBangChung(BangChungTraHang b) {
        b.setPhieuTraHang(this);
        bangChung.add(b);
    }
}
