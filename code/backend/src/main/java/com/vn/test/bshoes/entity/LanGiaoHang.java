package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Nationalized;

import java.time.Instant;
import java.time.LocalDate;

/** Bảng lan_giao_hang (UC-AD-96): mỗi dòng là một lần giao của đơn — thất bại kèm lý do, hoặc thành công. */
@Getter
@Setter
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "lan_giao_hang", schema = "dbo")
public class LanGiaoHang {
    public static final String THAT_BAI = "THAT_BAI";
    public static final String THANH_CONG = "THANH_CONG";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_lan_giao_hang", nullable = false)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_hoa_don", nullable = false)
    private HoaDon idHoaDon;

    @Column(name = "lan_thu", nullable = false)
    private Integer lanThu;

    @Column(name = "thoi_gian", nullable = false)
    private Instant thoiGian;

    @Column(name = "ket_qua", nullable = false, length = 20)
    private String ketQua;

    @Column(name = "ly_do", length = 30)
    private String lyDo;

    @Nationalized
    @Column(name = "ghi_chu")
    private String ghiChu;

    @Nationalized
    @Column(name = "nguoi_ghi", length = 100)
    private String nguoiGhi;

    @Column(name = "ngay_hen_giao_lai")
    private LocalDate ngayHenGiaoLai;

    /** UC-AD-97: khách đã tự cập nhật gì sau lần thất bại này (null = chưa). */
    @Nationalized
    @Column(name = "khach_cap_nhat")
    private String khachCapNhat;
}
