package com.vn.test.bshoes.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Gửi email văn bản qua SMTP (UC-AD-45). Cấu hình bằng biến môi trường MAIL_* (xem
 * application.properties); chưa đặt MAIL_HOST thì chỉ ghi log và bỏ qua.
 *
 * {@link #gui} chạy @Async và tự bắt mọi lỗi: lỗi gửi mail không bao giờ lan ra giao dịch
 * đặt hàng / đổi trạng thái đơn. ThongBaoService chỉ gọi sau khi giao dịch đã commit.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String host;
    private final String from;

    public EmailService(ObjectProvider<JavaMailSender> mailSender,
                        @Value("${spring.mail.host:}") String host,
                        @Value("${app.mail.from:BShoes <no-reply@bshoes.local>}") String from) {
        this.mailSender = mailSender;
        this.host = host;
        this.from = from;
    }

    public boolean daCauHinh() {
        return StringUtils.hasText(host) && mailSender.getIfAvailable() != null;
    }

    /** Gửi trên luồng nền; kết quả chỉ ghi log. */
    @Async
    public void gui(String toi, String tieuDe, String noiDung) {
        guiNgay(toi, tieuDe, noiDung);
    }

    /**
     * Gửi ngay trên luồng hiện tại.
     * @return true khi SMTP nhận thư; false khi chưa cấu hình hoặc gửi lỗi (đã ghi log)
     */
    public boolean guiNgay(String toi, String tieuDe, String noiDung) {
        if (!StringUtils.hasText(toi)) return false;
        if (!daCauHinh()) {
            log.info("Chưa cấu hình SMTP (MAIL_HOST) — bỏ qua email tới {}: {}", che(toi), tieuDe);
            return false;
        }
        try {
            SimpleMailMessage m = new SimpleMailMessage();
            m.setFrom(from);
            m.setTo(toi);
            m.setSubject(tieuDe);
            m.setText(noiDung);
            mailSender.getObject().send(m);
            log.info("Đã gửi email tới {}: {}", che(toi), tieuDe);
            return true;
        } catch (Exception e) {
            log.warn("Gửi email tới {} lỗi: {}", che(toi), e.getMessage());
            return false;
        }
    }

    /** "nguyenvana@gmail.com" -> "ng***@gmail.com": log không lộ trọn địa chỉ khách. */
    static String che(String email) {
        int at = email.indexOf('@');
        if (at <= 0) return "***";
        return email.substring(0, Math.min(2, at)) + "***" + email.substring(at);
    }
}
