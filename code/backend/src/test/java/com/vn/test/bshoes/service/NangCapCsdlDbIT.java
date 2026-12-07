package com.vn.test.bshoes.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * #262: backend tự nâng cấp CSDL cũ khi khởi động (resources/db/nang-cap-csdl.sql). DDL của SQL Server nằm trong giao
 * dịch → test xóa bảng / ràng buộc mới rồi rollback, CSDL test giữ nguyên.
 * Kiểm chứng tay (08/12/2026): CSDL dựng từ sqlBshoes.sql bản 27/11 (trước #203) → chạy backend → cấu trúc khớp 100% CSDL mới.
 * Chạy: ./mvnw test -Dtest=NangCapCsdlDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class NangCapCsdlDbIT {

    @Autowired NangCapCsdl nangCap;
    @Autowired JdbcTemplate jdbc;

    int dem(String sql, Object... a) {
        return jdbc.queryForObject(sql, Integer.class, a);
    }

    boolean co(String bang) {
        return dem("SELECT COUNT(*) FROM sys.tables WHERE name = ?", bang) == 1;
    }

    @Test
    @DisplayName("Tách khối theo GO, bỏ khối chỉ có chú thích")
    void tachKhoi() {
        assertThat(NangCapCsdl.khoi("/* a */\nGO\nSELECT 1\nGO\n-- b\ngo\nSELECT 2")).containsExactly("SELECT 1\n", "SELECT 2\n");
    }

    @Test
    @DisplayName("Máy cũ thiếu vòng quay, điểm thưởng, thử giày, trạng thái trả hàng 5 → tạo lại đủ bảng + dữ liệu mẫu, 0 khối lỗi")
    void taoKhiThieu() {
        jdbc.execute("DROP TABLE luot_quay");
        jdbc.execute("DROP TABLE vong_quay_qua");
        jdbc.execute("DROP TABLE vong_quay");
        jdbc.execute("DROP TABLE cau_hinh_diem");
        jdbc.execute("DROP TABLE thu_giay_tin");
        jdbc.update("DELETE FROM cau_hinh WHERE khoa LIKE 'thu_giay.%'");
        jdbc.execute("ALTER TABLE phieu_tra_hang DROP CONSTRAINT CK_pt_trang_thai");
        jdbc.execute("ALTER TABLE phieu_tra_hang ADD CONSTRAINT CK_pt_trang_thai CHECK (trang_thai IN (0, 1, 2, 3, 4))");
        for (String b : List.of("luot_quay", "vong_quay", "cau_hinh_diem", "thu_giay_tin")) assertThat(co(b)).as(b).isFalse();

        assertThat(nangCap.nangCap()).isZero();

        for (String b : List.of("vong_quay", "vong_quay_qua", "luot_quay", "cau_hinh_diem", "thu_giay_tin")) assertThat(co(b)).as(b).isTrue();
        assertThat(dem("SELECT COUNT(*) FROM sys.columns WHERE object_id = OBJECT_ID('luot_quay') AND name = 'da_thu_hoi'")).isEqualTo(1);
        assertThat(dem("SELECT COUNT(*) FROM vong_quay")).isEqualTo(1);
        assertThat(dem("SELECT SUM(ti_le) FROM vong_quay_qua WHERE trang_thai = 1")).isEqualTo(10000);   // #233 phần vạn
        assertThat(dem("SELECT COUNT(*) FROM cau_hinh_diem")).isEqualTo(1);
        assertThat(dem("SELECT COUNT(*) FROM cau_hinh WHERE khoa LIKE 'thu_giay.%'")).isEqualTo(3);
        assertThat(jdbc.queryForObject("SELECT definition FROM sys.check_constraints WHERE name = 'CK_pt_trang_thai'", String.class)).contains("5");
    }

    @Test
    @DisplayName("CSDL đã đủ → chạy lại 2 lần: 0 lỗi, không đổi dữ liệu")
    void chayLai() {
        String q = "SELECT CONCAT((SELECT COUNT(*) FROM loai_thu_chi), '/', (SELECT COUNT(*) FROM vong_quay_qua), '/', (SELECT COUNT(*) FROM ca_lam_viec), '/', "
                + "(SELECT COUNT(*) FROM lich_lam_viec), '/', (SELECT COUNT(*) FROM cham_cong), '/', (SELECT COUNT(*) FROM cau_hinh), '/', "
                + "(SELECT COUNT(*) FROM tin_nhan), '/', (SELECT COUNT(*) FROM phuong_thuc_lien_ket))";
        String truoc = jdbc.queryForObject(q, String.class);
        assertThat(nangCap.nangCap()).isZero();
        assertThat(nangCap.nangCap()).isZero();
        assertThat(jdbc.queryForObject(q, String.class)).isEqualTo(truoc);
    }
}
