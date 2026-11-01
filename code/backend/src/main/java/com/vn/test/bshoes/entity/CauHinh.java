package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Nationalized;

import java.time.Instant;

/** Một dòng cấu hình hệ thống dạng khóa → giá trị (sửa ở màn Hệ thống). */
@Getter
@Setter
@Entity
@NoArgsConstructor
@Table(name = "cau_hinh", schema = "dbo")
public class CauHinh {
    @Id
    @Column(name = "khoa", length = 50, nullable = false)
    private String khoa;

    @Nationalized
    @Column(name = "gia_tri", length = 500)
    private String giaTri;

    @Nationalized
    @Column(name = "nguoi_cap_nhat", length = 50)
    private String nguoiCapNhat;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private Instant ngayCapNhat;
}
