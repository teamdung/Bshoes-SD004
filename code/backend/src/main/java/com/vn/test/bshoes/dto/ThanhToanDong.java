package com.vn.test.bshoes.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** Một dòng thanh toán gửi lên khi chốt hóa đơn, ví dụ CASH 200.000 + BANK 300.000. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ThanhToanDong {
    private String maPhuongThuc;   // CASH | BANK | QR | CARD (phuong_thuc_thanh_toan.ma_phuong_thuc)
    private BigDecimal soTien;
    private String maGiaoDich;     // mã giao dịch ngân hàng, nếu có
}
