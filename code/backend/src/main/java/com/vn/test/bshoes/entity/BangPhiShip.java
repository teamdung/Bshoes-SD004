package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Nationalized;

import java.math.BigDecimal;
import java.time.Instant;

/** Một vùng giao hàng trong bảng phí vận chuyển (UC-AD-39). */
@Getter
@Setter
@Entity
@NoArgsConstructor
@Table(name = "bang_phi_ship", schema = "dbo")
public class BangPhiShip {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_bang_phi_ship", nullable = false)
    private Integer id;

    @Column(name = "ma_vung", length = 20, nullable = false)
    private String maVung;

    @Nationalized
    @Column(name = "ten_vung", length = 100, nullable = false)
    private String tenVung;

    @Column(name = "thu_tu", nullable = false)
    private Integer thuTu;

    /** null = mọi tỉnh / thành còn lại (vùng mặc định). */
    @Nationalized
    @Column(name = "tinh_thanh", length = 100)
    private String tinhThanh;

    /** Phường / quận cách nhau dấu phẩy; null = cả tỉnh / thành. */
    @Nationalized
    @Column(name = "phuong_xa", length = 1000)
    private String phuongXa;

    @Column(name = "phi_ship", nullable = false)
    private BigDecimal phiShip;

    /** Tạm tính từ mức này trở lên thì miễn phí; null = không miễn phí. */
    @Column(name = "mien_phi_tu")
    private BigDecimal mienPhiTu;

    @Column(name = "so_ngay_giao", nullable = false)
    private Integer soNgayGiao;

    @Nationalized
    @Column(name = "nguoi_cap_nhat", length = 50)
    private String nguoiCapNhat;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private Instant ngayCapNhat;

    public BangPhiShip(String maVung, String tenVung, int thuTu, String tinhThanh, String phuongXa,
                       BigDecimal phiShip, BigDecimal mienPhiTu, int soNgayGiao) {
        this.maVung = maVung;
        this.tenVung = tenVung;
        this.thuTu = thuTu;
        this.tinhThanh = tinhThanh;
        this.phuongXa = phuongXa;
        this.phiShip = phiShip;
        this.mienPhiTu = mienPhiTu;
        this.soNgayGiao = soNgayGiao;
    }
}
