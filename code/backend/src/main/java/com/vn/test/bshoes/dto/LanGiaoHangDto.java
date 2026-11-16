package com.vn.test.bshoes.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Một lần giao của đơn (UC-AD-96) trả về cho màn hình. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LanGiaoHangDto {
    private Integer lanThu;
    private String thoiGian;
    private String ketQua;          // THAT_BAI | THANH_CONG
    private String lyDo;            // mã lý do (GiaoHangLyDo)
    private String lyDoText;        // tên hiển thị
    private String ghiChu;
    private String nguoiGhi;
    private String ngayHenGiaoLai;  // yyyy-MM-dd
    private String khachCapNhat;    // UC-AD-97: khách đã cập nhật gì (null = chưa)
}
