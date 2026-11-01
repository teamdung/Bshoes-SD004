package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Ảnh / video khách gửi kèm yêu cầu trả hàng / bảo hành (UC-AD-52). loai: 0 = ảnh, 1 = video. */
@Getter
@Setter
@Entity
@NoArgsConstructor
@Table(name = "bang_chung_tra_hang", schema = "dbo")
public class BangChungTraHang {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_bang_chung", nullable = false)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_phieu_tra_hang", nullable = false)
    private PhieuTraHang phieuTraHang;

    @Column(name = "loai", nullable = false)
    private Integer loai;

    @Column(name = "duong_dan", length = 255, nullable = false)
    private String duongDan;

    @Column(name = "ngay_tao", nullable = false)
    private LocalDateTime ngayTao;
}
