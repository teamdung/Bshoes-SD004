package com.vn.test.bshoes.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * #204 trên SQL Server thật: mã hóa đơn trong dữ liệu mẫu (sqlBshoes.sql) phải khớp mã backend sinh
 * ({@link MaHoaDon}, giờ VN) từ ngay_tao — cột DATETIME lưu UTC. Chạy:
 * {@code ./mvnw test -Dtest=MaHoaDonSeedDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT}
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
class MaHoaDonSeedDbIT {

    @Autowired JdbcTemplate jdbc;

    @Test
    @DisplayName("mã hóa đơn mẫu = HD + ngày giờ VN của ngay_tao (UTC), như MaHoaDon")
    void maTheoGioVietNam() {
        var ds = jdbc.query("SELECT ma_hoa_don, ngay_tao FROM hoa_don ORDER BY id_hoa_don",
                (rs, i) -> new Object[]{rs.getString(1), rs.getObject(2, LocalDateTime.class)});
        assertThat(ds).isNotEmpty();
        for (Object[] d : ds) {
            String goc = MaHoaDon.goc(((LocalDateTime) d[1]).toInstant(ZoneOffset.UTC));
            assertThat((String) d[0]).as("mã của đơn tạo lúc %s UTC", d[1]).matches(java.util.regex.Pattern.quote(goc) + "(-\\d+)?");
        }
    }
}
