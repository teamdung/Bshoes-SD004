package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Nationalized;

import java.time.Instant;

/** UC-AD-60: một lần cộng / trừ điểm thưởng (bảng lich_su_diem). so_diem âm = trừ. */
@Getter
@Setter
@Entity
@NoArgsConstructor
@Table(name = "lich_su_diem", schema = "dbo")
public class LichSuDiem {

    public static final String TICH = "TICH";             // đơn hoàn thành, cộng điểm
    public static final String DUNG = "DUNG";             // dùng điểm trừ tiền đơn
    public static final String HOAN_DUNG = "HOAN_DUNG";   // đơn hủy, trả lại điểm đã dùng
    public static final String TRU_TICH = "TRU_TICH";     // hủy / trả hàng, thu lại điểm đã cộng

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_lich_su_diem", nullable = false)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_khach_hang", nullable = false)
    private KhachHang idKhachHang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_hoa_don")
    private HoaDon idHoaDon;

    @Column(name = "so_diem", nullable = false)
    private Integer soDiem;

    @Column(name = "loai", nullable = false, length = 20)
    private String loai;

    @Nationalized
    @Column(name = "ghi_chu")
    private String ghiChu;

    @Column(name = "ngay_tao", nullable = false)
    private Instant ngayTao;
}
