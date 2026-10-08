package com.vn.test.bshoes.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** Một dòng thanh_toan_hoa_don trả về cho màn hình. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ThanhToanDto {
    private Integer id;
    private String maPhuongThuc;
    private String phuongThuc;     // tên hiển thị
    private BigDecimal soTien;
    private Integer trangThai;     // 0 Chờ, 1 Thành công, 2 Thất bại, 3 Hoàn tiền
    private String maGiaoDich;
    private String thoiGian;
    private String ghiChu;
}
