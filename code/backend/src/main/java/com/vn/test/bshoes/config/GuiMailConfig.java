package com.vn.test.bshoes.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * UC-AD-45: bật @Async để EmailService gửi mail trên luồng riêng — kết nối SMTP chậm hoặc lỗi
 * không làm chậm / hỏng request đặt hàng, đổi trạng thái đơn.
 */
@Configuration
@EnableAsync
public class GuiMailConfig {
}
