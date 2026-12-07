package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.BaoCaoKinhDoanhDto;
import com.vn.test.bshoes.repository.GioVN;
import com.vn.test.bshoes.repository.ThongKeRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * #181 trên SQL Server thật: CSDL lưu UTC, báo cáo / dashboard tính theo ngày giờ Việt Nam. Một đơn Hoàn thành lúc
 * 02:00 sáng giờ VN (= 19:00 UTC hôm trước) phải thuộc về hôm nay, không phải hôm qua.
 * Chạy: ./mvnw test -Dtest=BaoCaoGioVNDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class BaoCaoGioVNDbIT {

    @Autowired BaoCaoKinhDoanhService baoCao;
    @Autowired ThongKeRepository thongKe;
    @Autowired JdbcTemplate jdbc;

    private int soDon(LocalDate ngay) {
        BaoCaoKinhDoanhDto r = baoCao.baoCao(ngay, ngay, "ngay", GioVN.homNay());
        return r.tong().soDonTaiQuay() + r.tong().soDonOnline();
    }

    private int soDonHomNayDashboard() {
        var r = thongKe.homNay();
        return r.isEmpty() ? 0 : ((Number) r.get(0)[1]).intValue();
    }

    @Test
    @DisplayName("đơn Hoàn thành lúc 02:00 giờ VN tính vào hôm nay (báo cáo + dashboard), không vào hôm qua; kỳ gom đúng ngày VN")
    void gioVietNam() {
        LocalDate homNay = GioVN.homNay(), homQua = homNay.minusDays(1);
        int id = jdbc.queryForObject("SELECT TOP 1 id_hoa_don FROM hoa_don WHERE trang_thai = 3 ORDER BY id_hoa_don", Integer.class);
        jdbc.update("UPDATE hoa_don SET ngay_tao = DATEADD(DAY, -10, SYSUTCDATETIME()) WHERE id_hoa_don = ?", id);   // đưa ra khỏi 2 ngày đang xét
        int truocNay = soDon(homNay), truocQua = soDon(homQua), truocDash = soDonHomNayDashboard();

        // 02:00 giờ VN hôm nay = nửa đêm VN (đổi ra UTC) + 2 giờ
        Timestamp haiGioSang = new Timestamp(GioVN.dauNgay(homNay).getTime() + 2 * 3600_000L);
        jdbc.update("UPDATE hoa_don SET ngay_tao = ? WHERE id_hoa_don = ?", haiGioSang, id);
        assertThat(jdbc.queryForObject("SELECT DATEPART(HOUR, ngay_tao) FROM hoa_don WHERE id_hoa_don = ?", Integer.class, id))
                .isEqualTo(19);   // lưu UTC: 19 giờ hôm trước

        assertThat(soDon(homNay)).isEqualTo(truocNay + 1);
        assertThat(soDon(homQua)).isEqualTo(truocQua);
        assertThat(soDonHomNayDashboard()).isEqualTo(truocDash + 1);
        BaoCaoKinhDoanhDto r = baoCao.baoCao(homNay, homNay, "ngay", homNay);
        assertThat(r.theoKy()).extracting(BaoCaoKinhDoanhDto.Ky::ky).containsOnly(homNay.toString());
    }

    @Test
    @DisplayName("mốc nửa đêm giờ VN đổi sang UTC lùi 7 giờ")
    void dauNgay() {
        assertThat(GioVN.dauNgay(LocalDate.of(2026, 11, 18)).toLocalDateTime())
                .isEqualTo(java.time.LocalDateTime.of(2026, 11, 17, 17, 0));
    }
}
