package com.vn.test.bshoes.repository;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

/**
 * #181: CSDL lưu thời điểm theo UTC (Hibernate ghi {@code Instant} vào cột DATETIME), còn báo cáo tính theo ngày giờ
 * Việt Nam (UTC+7, không có giờ mùa hè). Lọc khoảng ngày: đổi nửa đêm giờ VN sang UTC rồi so sánh thẳng với cột (giữ
 * được chỉ mục). Gom theo ngày / tháng / năm hoặc so với "hôm nay": cộng 7 giờ vào cột trong SQL. Không dùng
 * {@code GETDATE()} — nó theo múi giờ của máy chủ CSDL.
 */
public final class GioVN {

    public static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");

    /** Biểu thức SQL: thời điểm bây giờ theo giờ VN (độc lập múi giờ máy chủ CSDL). */
    public static final String BAY_GIO = "DATEADD(HOUR, 7, SYSUTCDATETIME())";

    private GioVN() {
    }

    /** Biểu thức SQL: cột DATETIME (UTC) đổi sang giờ VN. */
    public static String vn(String cot) {
        return "DATEADD(HOUR, 7, " + cot + ")";
    }

    /** Nửa đêm đầu ngày {@code ngay} giờ VN, dưới dạng giờ UTC để so với cột DATETIME. */
    public static Timestamp dauNgay(LocalDate ngay) {
        return Timestamp.valueOf(LocalDateTime.ofInstant(ngay.atStartOfDay(VN).toInstant(), ZoneOffset.UTC));
    }

    /** Hôm nay theo giờ VN (không phụ thuộc múi giờ của JVM). */
    public static LocalDate homNay() {
        return LocalDate.now(VN);
    }
}
