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
 * UC-AD-42: đơn online trừ kho ngay khi đặt, nên đơn chuyển khoản mà khách không trả sẽ giữ hàng
 * mãi. Job này định kỳ hủy các đơn chuyển khoản còn chờ quá {@code bshoes.don.han-chuyen-khoan-phut}
 * phút (mặc định 60 — UC-AD-68) để trả hàng về kho. Đơn COD và đơn nhân viên đã xác nhận chuyển khoản không bị đụng.
 */
@Component
public class DonQuaHanJob {

    private static final Logger log = LoggerFactory.getLogger(DonQuaHanJob.class);

    private final HoaDonService hoaDonService;
    private final Clock clock;
    private final long hanPhut;

    public DonQuaHanJob(HoaDonService hoaDonService, Clock clock,
                        @Value("${bshoes.don.han-chuyen-khoan-phut:60}") long hanPhut) {
        this.hoaDonService = hoaDonService;
        this.clock = clock;
        this.hanPhut = hanPhut;
    }

    /** Mốc: dòng chuyển khoản tạo trước thời điểm này là quá hạn. */
    public Instant mocQuaHan() {
        return Instant.now(clock).minus(Duration.ofMinutes(hanPhut));
    }

    /** Chạy mỗi {@code bshoes.don.quet-qua-han-ms} (mặc định 30 giây — hạn chỉ 60 phút nên phải hủy đúng giờ). */
    @Scheduled(initialDelayString = "${bshoes.don.quet-qua-han-tre-ms:30000}",
               fixedDelayString = "${bshoes.don.quet-qua-han-ms:30000}")
    public int chay() {
        try {
            int n = hoaDonService.tuHuyChuyenKhoanQuaHan(mocQuaHan());
            if (n > 0) log.info("Đã tự hủy {} đơn chuyển khoản quá hạn {} phút", n, hanPhut);
            return n;
        } catch (RuntimeException e) {
            // Lỗi một lần quét (vd. mất kết nối CSDL) không được làm chết lịch chạy.
            log.warn("Quét đơn chuyển khoản quá hạn thất bại: {}", e.getMessage());
            return 0;
        }
    }
}
