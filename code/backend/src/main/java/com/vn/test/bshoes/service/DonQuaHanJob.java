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
 * phút (mặc định 10 — #175) để trả hàng về kho. Đơn nhân viên đã xác nhận chuyển khoản không bị đụng.
 * #174: đơn COD còn Chờ xác nhận quá {@code bshoes.don.han-xac-nhan-cod-gio} giờ (mặc định 48) cũng tự hủy — như sàn TMĐT.
 */
@Component
public class DonQuaHanJob {

    private static final Logger log = LoggerFactory.getLogger(DonQuaHanJob.class);

    private final HoaDonService hoaDonService;
    private final Clock clock;
    private final long hanPhut;
    private final long hanCodGio;

    public DonQuaHanJob(HoaDonService hoaDonService, Clock clock,
                        @Value("${bshoes.don.han-chuyen-khoan-phut:10}") long hanPhut,
                        @Value("${bshoes.don.han-xac-nhan-cod-gio:48}") long hanCodGio) {
        this.hoaDonService = hoaDonService;
        this.clock = clock;
        this.hanPhut = hanPhut;
        this.hanCodGio = hanCodGio;
    }

    /** Mốc: dòng chuyển khoản tạo trước thời điểm này là quá hạn. */
    public Instant mocQuaHan() {
        return Instant.now(clock).minus(Duration.ofMinutes(hanPhut));
    }

    /** #174: đơn COD đặt trước thời điểm này mà còn Chờ xác nhận là quá hạn. */
    public Instant mocQuaHanCod() {
        return Instant.now(clock).minus(Duration.ofHours(hanCodGio));
    }

    /** Chạy mỗi {@code bshoes.don.quet-qua-han-ms} (mặc định 30 giây — hạn chỉ 10 phút nên phải hủy đúng giờ). */
    @Scheduled(initialDelayString = "${bshoes.don.quet-qua-han-tre-ms:30000}",
               fixedDelayString = "${bshoes.don.quet-qua-han-ms:30000}")
    public int chay() {
        try {
            int n = hoaDonService.tuHuyChuyenKhoanQuaHan(mocQuaHan());
            if (n > 0) log.info("Đã tự hủy {} đơn chuyển khoản quá hạn {} phút", n, hanPhut);
            int c = hoaDonService.tuHuyCodQuaHanXacNhan(mocQuaHanCod());
            if (c > 0) log.info("Đã tự hủy {} đơn COD quá hạn xác nhận {} giờ", c, hanCodGio);
            // #196: thiếu hàng — khách không chọn trong hạn thì hủy; đơn đợi hàng đã đủ tồn thì quay về Chờ xác nhận
            int t = hoaDonService.tuHuyChoKhachChonQuaHan(Instant.now(clock));
            if (t > 0) log.info("Đã tự hủy {} đơn thiếu hàng khách không chọn trong hạn", t);
            int v = hoaDonService.donDoiHangDaVe();
            if (v > 0) log.info("{} đơn đợi hàng đã đủ tồn, quay về Chờ xác nhận", v);
            return n + c + t;
        } catch (RuntimeException e) {
            // Lỗi một lần quét (vd. mất kết nối CSDL) không được làm chết lịch chạy.
            log.warn("Quét đơn chuyển khoản quá hạn thất bại: {}", e.getMessage());
            return 0;
        }
    }
}
