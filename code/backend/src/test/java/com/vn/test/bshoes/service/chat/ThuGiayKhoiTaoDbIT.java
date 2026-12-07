package com.vn.test.bshoes.service.chat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * #251: backend tự tạo bảng Thử giày + khóa cấu hình khi CSDL chưa có; chạy lại không đổi gì, không đè cấu hình
 * quản lý đã sửa. DDL của SQL Server nằm trong giao dịch → test xóa bảng rồi rollback, CSDL test giữ nguyên.
 * Chạy: ./mvnw test -Dtest=ThuGiayKhoiTaoDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class ThuGiayKhoiTaoDbIT {

    @Autowired ThuGiayKhoiTao khoiTao;
    @Autowired JdbcTemplate jdbc;

    int dem(String sql) {
        return jdbc.queryForObject(sql, Integer.class);
    }

    @Test
    @DisplayName("CSDL chưa có phần Thử giày → tự tạo bảng, cột da_xoa, chỉ mục, 3 khóa cấu hình mặc định")
    void taoKhiThieu() {
        jdbc.execute("DROP TABLE thu_giay_tin");
        jdbc.update("DELETE FROM cau_hinh WHERE khoa LIKE 'thu_giay.%'");
        assertThat(dem("SELECT COUNT(*) FROM sys.tables WHERE name = 'thu_giay_tin'")).isZero();

        assertThat(khoiTao.khoiTao()).isTrue();
        assertThat(dem("SELECT COUNT(*) FROM sys.tables WHERE name = 'thu_giay_tin'")).isEqualTo(1);
        assertThat(dem("SELECT COUNT(*) FROM sys.columns WHERE object_id = OBJECT_ID('thu_giay_tin') AND name = 'da_xoa'")).isEqualTo(1);
        assertThat(dem("SELECT COUNT(*) FROM sys.indexes WHERE name = 'IX_tgt_khach'")).isEqualTo(1);
        assertThat(jdbc.queryForList("SELECT gia_tri FROM cau_hinh WHERE khoa LIKE 'thu_giay.%' ORDER BY khoa", String.class))
                .containsExactly("5", "3", "20");   // anh_ngay, tao_anh_ngay, tin_ngay
    }

    @Test
    @DisplayName("Đã có rồi → chạy lại không lỗi, không đè cấu hình quản lý đã sửa, không đụng dữ liệu")
    void chayLai() {
        jdbc.update("UPDATE cau_hinh SET gia_tri = '7' WHERE khoa = 'thu_giay.tin_ngay'");
        int soTin = dem("SELECT COUNT(*) FROM thu_giay_tin");
        assertThat(khoiTao.khoiTao()).isTrue();
        assertThat(khoiTao.khoiTao()).isTrue();
        assertThat(jdbc.queryForObject("SELECT gia_tri FROM cau_hinh WHERE khoa = 'thu_giay.tin_ngay'", String.class)).isEqualTo("7");
        assertThat(dem("SELECT COUNT(*) FROM thu_giay_tin")).isEqualTo(soTin);
    }
}
