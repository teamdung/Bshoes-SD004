package com.vn.test.bshoes.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

/**
 * Tác vụ định kỳ của hệ thống (tự hủy đơn quá hạn, ...). {@link Clock} là bean để test thay
 * bằng đồng hồ giả lập ({@code Clock.fixed}) khi kiểm tra mốc quá hạn.
 */
@Configuration
@EnableScheduling
public class TacVuDinhKyConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
