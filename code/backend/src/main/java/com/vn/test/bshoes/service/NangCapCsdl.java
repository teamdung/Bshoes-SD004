package com.vn.test.bshoes.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * #262: khi backend khởi động, đưa CSDL cũ của máy trong nhóm lên đủ cấu trúc mới — chạy resources/db/nang-cap-csdl.sql
 * (các mục 25c → 25d5 của sqlBshoes.sql + trạng thái trả hàng #241): chat, ngân hàng liên kết, điểm thưởng, ca làm việc /
 * lịch / chấm công / ca bán hàng / thu chi, vòng quay, thử giày, kèm dữ liệu mẫu khi bảng còn trống.
 * Mỗi khối (tách bởi GO) tự kiểm tra đã có chưa nên chạy mỗi lần khởi động không đổi gì. Chạy trước các phần khởi tạo khác.
 * Khối lỗi chỉ ghi log, backend vẫn chạy.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class NangCapCsdl implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(NangCapCsdl.class);
    static final String FILE = "db/nang-cap-csdl.sql";

    private final JdbcTemplate jdbc;

    public NangCapCsdl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        nangCap();
    }

    /** Tách file theo dòng "GO", bỏ khối chỉ có chú thích. */
    static List<String> khoi(String sql) {
        List<String> kq = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String dong : sql.split("\\r?\\n")) {
            if (dong.trim().equalsIgnoreCase("GO")) {
                them(kq, cur);
                cur.setLength(0);
            } else {
                cur.append(dong).append('\n');
            }
        }
        them(kq, cur);
        return kq;
    }

    private static void them(List<String> kq, StringBuilder cur) {
        String s = cur.toString();
        String khongChuThich = s.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("(?m)--.*$", "").trim();
        if (!khongChuThich.isEmpty()) kq.add(s);
    }

    /** Trả số khối lỗi (0 = nâng cấp đủ). */
    public int nangCap() {
        List<String> ds;
        try {
            ds = khoi(new String(new ClassPathResource(FILE).getInputStream().readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            log.warn("Nâng cấp CSDL: không đọc được {} ({})", FILE, e.getMessage());
            return 1;
        }
        int loi = 0;
        for (String k : ds) {
            try {
                jdbc.execute(k);
            } catch (RuntimeException e) {
                loi++;
                log.warn("Nâng cấp CSDL: khối lỗi ({}):\n{}", org.springframework.core.NestedExceptionUtils.getMostSpecificCause(e).getMessage(),
                        k.length() > 300 ? k.substring(0, 300) + "…" : k);
            }
        }
        log.info("Nâng cấp CSDL: chạy {} khối, {} lỗi", ds.size(), loi);
        return loi;
    }
}
