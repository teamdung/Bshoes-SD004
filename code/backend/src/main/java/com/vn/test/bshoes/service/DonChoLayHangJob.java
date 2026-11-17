package com.vn.test.bshoes.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;

/**
 * UC-AD-99: đơn mua tại quầy giao thất bại, hàng giữ ở cửa hàng (Chờ khách lấy) quá hạn
 * {@code bshoes.don.giu-hang-ngay} ngày mà khách chưa đến lấy thì hoàn phần đã trả và hủy đơn.
 */
@Component
public class DonChoLayHangJob {

    private static final Logger log = LoggerFactory.getLogger(DonChoLayHangJob.class);

    private final HoaDonService hoaDonService;
    private final Clock clock;

    public DonChoLayHangJob(HoaDonService hoaDonService, Clock clock) {
        this.hoaDonService = hoaDonService;
        this.clock = clock;
    }

    /** Chạy mỗi {@code bshoes.don.quet-cho-lay-ms} (mặc định 1 giờ), lần đầu sau 2 phút. */
    @Scheduled(initialDelayString = "${bshoes.don.quet-cho-lay-tre-ms:120000}",
               fixedDelayString = "${bshoes.don.quet-cho-lay-ms:3600000}")
    public int chay() {
        try {
            int n = hoaDonService.huyDonQuaHanLayHang(Instant.now(clock));
            if (n > 0) log.info("Đã hủy {} đơn quầy quá hạn lấy hàng", n);
            return n;
        } catch (RuntimeException e) {
            log.warn("Quét đơn chờ khách lấy thất bại: {}", e.getMessage());
            return 0;
        }
    }
}
