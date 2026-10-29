package com.vn.test.bshoes.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * UC-AD-51: đơn Đang giao quá {@code bshoes.don.tu-hoan-thanh-ngay} ngày (mặc định 7) mà khách
 * không có yêu cầu đổi trả đang xử lý thì tự chuyển Hoàn thành, thu nốt COD, lịch sử "Hệ thống".
 * Hạn yêu cầu trả hàng tính từ ngày hoàn thành.
 */
@Component
public class DonTuHoanThanhJob {

    private static final Logger log = LoggerFactory.getLogger(DonTuHoanThanhJob.class);

    private final HoaDonService hoaDonService;
    private final Clock clock;
    private final long soNgay;

    public DonTuHoanThanhJob(HoaDonService hoaDonService, Clock clock,
                             @Value("${bshoes.don.tu-hoan-thanh-ngay:7}") long soNgay) {
        this.hoaDonService = hoaDonService;
        this.clock = clock;
        this.soNgay = soNgay;
    }

    /** Mốc: đơn chuyển sang Đang giao trước thời điểm này là đủ N ngày. */
    public Instant mocDuNgay() {
        return Instant.now(clock).minus(Duration.ofDays(soNgay));
    }

    /** Chạy mỗi {@code bshoes.don.quet-tu-hoan-thanh-ms} (mặc định 1 giờ), lần đầu sau 90 giây. */
    @Scheduled(initialDelayString = "${bshoes.don.quet-tu-hoan-thanh-tre-ms:90000}",
               fixedDelayString = "${bshoes.don.quet-tu-hoan-thanh-ms:3600000}")
    public int chay() {
        try {
            int n = hoaDonService.tuHoanThanhDonDaGiao(mocDuNgay());
            if (n > 0) log.info("Đã tự hoàn thành {} đơn giao quá {} ngày", n, soNgay);
            return n;
        } catch (RuntimeException e) {
            log.warn("Quét đơn tự hoàn thành thất bại: {}", e.getMessage());
            return 0;
        }
    }
}
