package com.vn.test.bshoes.service;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Mã hóa đơn HD + ddMMyyyy - HHmm theo giờ Việt Nam; trùng phút thêm -2, -3… */
class MaHoaDonTest {

    @Test
    void dinhDangTheoGioVietNam() {
        // 04:26 UTC = 11:26 giờ Việt Nam
        assertEquals("HD12112026-1126", MaHoaDon.goc(Instant.parse("2026-11-12T04:26:59Z")));
    }

    @Test
    void quaNuaDemTheoGioVietNamThiSangNgayMoi() {
        // 17:05 UTC ngày 12 = 00:05 ngày 13 giờ Việt Nam
        assertEquals("HD13112026-0005", MaHoaDon.goc(Instant.parse("2026-11-12T17:05:00Z")));
    }

    @Test
    void trungPhutThemHauTo() {
        assertEquals("HD12112026-1126", MaHoaDon.thuTu("HD12112026-1126", 1));
        assertEquals("HD12112026-1126-2", MaHoaDon.thuTu("HD12112026-1126", 2));
        assertEquals("HD12112026-1126-12", MaHoaDon.thuTu("HD12112026-1126", 12));
    }

    @Test
    void vuaCotMaHoaDon20KyTu() {
        assertEquals(18, MaHoaDon.thuTu("HD12112026-1126", 99).length());
    }
}
