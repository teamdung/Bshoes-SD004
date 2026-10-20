package com.vn.test.bshoes.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Tiền cọc đặt trước (UC-AD-31): tối thiểu 15% giá trị phiếu, làm tròn LÊN tới 1.000đ
 * cho dễ chuyển khoản. Phải khớp utils/datTruoc.js (tienCocToiThieu) ở frontend.
 */
public final class DatCocRules {
    public static final BigDecimal TY_LE = new BigDecimal("0.15");
    private static final BigDecimal NGHIN = new BigDecimal("1000");

    /** dat_truoc.trang_thai_coc */
    public static final int CHUA_NHAN = 0;
    public static final int DA_NHAN = 1;
    public static final int DA_HOAN = 2;

    private static final String[] TEN = {"Chưa nhận cọc", "Đã nhận cọc", "Đã hoàn cọc"};

    private DatCocRules() {
    }

    public static BigDecimal tongTien(BigDecimal donGia, int soLuong) {
        return (donGia == null ? BigDecimal.ZERO : donGia).multiply(BigDecimal.valueOf(soLuong));
    }

    public static BigDecimal toiThieu(BigDecimal tongTien) {
        if (tongTien == null || tongTien.signum() <= 0) return BigDecimal.ZERO;
        return tongTien.multiply(TY_LE).divide(NGHIN, 0, RoundingMode.CEILING).multiply(NGHIN);
    }

    public static String ten(Integer t) {
        return t != null && t >= CHUA_NHAN && t <= DA_HOAN ? TEN[t] : null;
    }
}
