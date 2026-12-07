package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Nationalized;

import java.time.Instant;

/** UC-AD-45: một thông báo trong ứng dụng cho khách đã có tài khoản (bảng thong_bao). */
@Getter
@Setter
@Entity
@NoArgsConstructor
@Table(name = "thong_bao", schema = "dbo")
public class ThongBao {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_thong_bao", nullable = false)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_khach_hang", nullable = false)
    private KhachHang idKhachHang;

    // Đơn liên quan; null với thông báo không gắn đơn.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_hoa_don")
    private HoaDon idHoaDon;

    @Nationalized
    @Column(name = "tieu_de", nullable = false, length = 200)
    private String tieuDe;

    @Nationalized
    @Column(name = "noi_dung", length = 500)
    private String noiDung;

    @Column(name = "da_doc", nullable = false)
    private Boolean daDoc;

    @Column(name = "ngay_tao", nullable = false)
    private Instant ngayTao;
}
