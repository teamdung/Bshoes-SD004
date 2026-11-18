package com.vn.test.bshoes.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * #190: đơn online thanh toán khi nhận hàng (COD) có số khách phải trả TRÊN {@code bshoes.don.coc-cod-nguong}
 * (mặc định 8.000.000đ) phải cọc trước {@code bshoes.don.coc-cod-ty-le}% (mặc định 20%) bằng chuyển khoản / VNPay,
 * làm tròn LÊN tới 1.000đ. Phần còn lại thu khi giao. Phải khớp utils/cocCod.js ở frontend.
 */
@Component
public class CocCodRules {

    private static final BigDecimal NGHIN = BigDecimal.valueOf(1000);

    private final BigDecimal nguong;
    private final int tyLe;

    public CocCodRules(@Value("${bshoes.don.coc-cod-nguong:8000000}") BigDecimal nguong,
                       @Value("${bshoes.don.coc-cod-ty-le:20}") int tyLe) {
        this.nguong = nguong;
        this.tyLe = tyLe;
    }

    public BigDecimal nguong() {
        return nguong;
    }

    public int tyLe() {
        return tyLe;
    }

    /** Số tiền cọc của đơn COD có số phải trả {@code phaiTra}; 0 nếu không cần cọc (không vượt ngưỡng / tắt). */
    public BigDecimal tienCoc(BigDecimal phaiTra) {
        if (phaiTra == null || tyLe <= 0 || phaiTra.compareTo(nguong) <= 0) return BigDecimal.ZERO;
        BigDecimal coc = phaiTra.multiply(BigDecimal.valueOf(tyLe)).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                .divide(NGHIN, 0, RoundingMode.CEILING).multiply(NGHIN);
        return coc.min(phaiTra);
    }
}
