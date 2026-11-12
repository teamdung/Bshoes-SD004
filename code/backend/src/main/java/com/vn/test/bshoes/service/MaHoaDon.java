package com.vn.test.bshoes.service;

import java.time.Instant;
import java.time.format.DateTimeFormatter;

/**
 * Mã hóa đơn: HD + ngày tháng năm + "-" + giờ phút theo giờ Việt Nam, ví dụ HD12112026-1126.
 * Nhiều hóa đơn cùng một phút thì đơn thứ 2 trở đi thêm -2, -3… (HD12112026-1126-2).
 * Câu UPDATE trong code/sqlBshoes.sql và code/tools/doi-ma-hoa-don.sql sinh mã theo đúng luật này.
 */
public final class MaHoaDon {

    private static final DateTimeFormatter DINH_DANG = DateTimeFormatter.ofPattern("ddMMyyyy-HHmm");

    private MaHoaDon() {
    }

    /** Mã gốc theo thời điểm tạo (chưa có hậu tố). */
    public static String goc(Instant thoiDiem) {
        return "HD" + DINH_DANG.format(thoiDiem.atZone(PhiShipService.VN));
    }

    /** Mã thứ n trong cùng phút: n = 1 là mã gốc, n ≥ 2 thêm -n. */
    public static String thuTu(String goc, int n) {
        return n <= 1 ? goc : goc + "-" + n;
    }
}
