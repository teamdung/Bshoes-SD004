package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * UC-AD-66: Nhật ký thao tác của nhân viên.
 * Ghi lại các thao tác quan trọng: sửa giá, nhập kho, hủy đơn, xác nhận thanh toán, hoàn tiền, đổi quyền.
 * Tuyệt đối KHÔNG ghi mật khẩu, mã OTP hay token vào nhật ký.
 */
@Getter
@Setter
@Entity
@Table(name = "nhat_ky_thao_tac")
public class NhatKyThaoTac {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_nhat_ky", nullable = false)
    private Integer id;

    @Column(name = "nguoi_thao_tac", nullable = false, length = 100)
    private String nguoiThaoTac;

    @Column(name = "hanh_dong", nullable = false, length = 50)
    private String hanhDong;

    @Column(name = "doi_tuong", nullable = false, length = 50)
    private String doiTuong;

    @Column(name = "doi_tuong_id", length = 50)
    private String doiTuongId;

    @Column(name = "gia_tri_cu", length = 500)
    private String giaTriCu;

    @Column(name = "gia_tri_moi", length = 500)
    private String giaTriMoi;

    @Column(name = "mo_ta", length = 500)
    private String moTa;

    @Column(name = "thoi_gian", nullable = false)
    private Instant thoiGian = Instant.now();
}
