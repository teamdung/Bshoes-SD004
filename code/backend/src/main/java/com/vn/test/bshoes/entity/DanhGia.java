package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Nationalized;

import java.time.Instant;

/** Đánh giá của khách cho một dòng hóa đơn Hoàn thành (UC-AD-44). */
@Getter
@Setter
@Entity
@NoArgsConstructor
@Table(name = "danh_gia", schema = "dbo")
public class DanhGia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_danh_gia", nullable = false)
    private Integer id;

    @Column(name = "id_khach_hang", nullable = false)
    private Integer idKhachHang;

    @Column(name = "id_hoa_don_chi_tiet", nullable = false)
    private Integer idHoaDonChiTiet;

    @Column(name = "id_san_pham", nullable = false)
    private Integer idSanPham;

    @Column(name = "so_sao", nullable = false)
    private Integer soSao;

    @Nationalized
    @Column(name = "noi_dung", length = 1000)
    private String noiDung;

    /** Đường dẫn ảnh, cách nhau bằng xuống dòng. */
    @Nationalized
    @Column(name = "anh", length = 1000)
    private String anh;

    @Column(name = "an", nullable = false)
    private Boolean an = false;

    @Nationalized
    @Column(name = "ly_do_an")
    private String lyDoAn;

    @Nationalized
    @Column(name = "tra_loi", length = 1000)
    private String traLoi;

    @Nationalized
    @Column(name = "nguoi_tra_loi", length = 50)
    private String nguoiTraLoi;

    @Column(name = "ngay_tra_loi")
    private Instant ngayTraLoi;

    @Column(name = "ngay_tao", nullable = false)
    private Instant ngayTao;
}
