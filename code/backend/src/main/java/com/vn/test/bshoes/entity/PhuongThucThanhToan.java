package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.Nationalized;

/** Danh mục phương thức thanh toán (seed: CASH, BANK, QR, CARD). */
@Getter
@Setter
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "phuong_thuc_thanh_toan", schema = "dbo")
public class PhuongThucThanhToan {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_phuong_thuc_thanh_toan", nullable = false)
    private Integer id;

    @Column(name = "ma_phuong_thuc", length = 20, nullable = false)
    private String maPhuongThuc;

    @Nationalized
    @Column(name = "ten_phuong_thuc", length = 100, nullable = false)
    private String tenPhuongThuc;

    @ColumnDefault("1")
    @Column(name = "trang_thai", nullable = false)
    private Boolean trangThai;

    @ColumnDefault("0")
    @Column(name = "trang_thai_xoa", nullable = false)
    private Boolean trangThaiXoa;
}
