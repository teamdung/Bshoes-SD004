package com.vn.test.bshoes.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * #255: backend tự tạo phần CSDL ca bán hàng / chấm công khi máy còn mô hình cũ (phien_ca), chuyển dữ liệu cũ sang,
 * thêm chấm công mẫu cho lịch đã qua; chạy lại không đổi gì. DDL của SQL Server nằm trong giao dịch → test dựng lại
 * "máy cũ" rồi rollback, CSDL test giữ nguyên.
 * Chạy: ./mvnw test -Dtest=CaBanHangKhoiTaoDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class CaBanHangKhoiTaoDbIT {

    @Autowired CaBanHangKhoiTao khoiTao;
    @Autowired JdbcTemplate jdbc;

    int dem(String sql, Object... a) {
        return jdbc.queryForObject(sql, Integer.class, a);
    }

    /** Đưa CSDL test về như máy chưa nâng cấp #253: chưa có bảng mới, còn phien_ca + hoa_don.id_phien_ca. */
    void dungMayCu() {
        String fk = jdbc.queryForObject("""
                SELECT TOP 1 f.name FROM sys.foreign_keys f JOIN sys.foreign_key_columns fc ON fc.constraint_object_id = f.object_id
                WHERE f.parent_object_id = OBJECT_ID('hoa_don') AND COL_NAME(fc.parent_object_id, fc.parent_column_id) = 'id_ca_ban_hang'""", String.class);
        jdbc.execute("ALTER TABLE hoa_don DROP CONSTRAINT " + fk);
        jdbc.execute("ALTER TABLE hoa_don DROP COLUMN id_ca_ban_hang");
        jdbc.execute("DROP TABLE phieu_thu_chi");
        jdbc.execute("DROP TABLE loai_thu_chi");
        jdbc.execute("DROP TABLE ca_ban_hang");
        jdbc.execute("DROP TABLE cham_cong");
        jdbc.execute("""
                CREATE TABLE phien_ca (id_phien INT IDENTITY(1,1) PRIMARY KEY, id_lich INT NOT NULL, id_nhan_vien INT NOT NULL,
                    gio_mo DATETIME NOT NULL, tien_dau_ca DECIMAL(19,2) NOT NULL, gio_chot DATETIME NULL, so_don INT NULL,
                    tien_mat DECIMAL(19,2) NULL, chuyen_khoan DECIMAL(19,2) NULL, khac DECIMAL(19,2) NULL, doanh_thu DECIMAL(19,2) NULL,
                    tien_mat_du_kien DECIMAL(19,2) NULL, tien_mat_thuc_te DECIMAL(19,2) NULL, chenh_lech DECIMAL(19,2) NULL,
                    ly_do_lech NVARCHAR(255) NULL, trang_thai TINYINT NOT NULL DEFAULT 0)""");
        jdbc.execute("ALTER TABLE hoa_don ADD id_phien_ca INT NULL REFERENCES phien_ca(id_phien)");
    }

    @Test
    @DisplayName("Máy cũ (phien_ca) → tự tạo bảng mới, 6 loại thu chi, chuyển phiên cũ + hóa đơn, chấm công mẫu cho lịch đã qua")
    void taoKhiThieu() {
        dungMayCu();
        int nv = dem("SELECT TOP 1 id_nhan_vien FROM nhan_vien ORDER BY id_nhan_vien");
        int ca = dem("SELECT TOP 1 id_ca FROM ca_lam_viec WHERE gio_bat_dau = '08:00' AND gio_ket_thuc = '12:00'");
        // 10 lịch liên tiếp ở quá khứ xa (đủ 10 số dư id % 10)
        List<Integer> lich = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            lich.add(dem("INSERT INTO lich_lam_viec (id_nhan_vien, id_ca, ngay_lam, nguoi_tao) OUTPUT INSERTED.id_lich "
                    + "VALUES (?, ?, DATEADD(DAY, ?, '2020-03-02'), 'IT255')", nv, ca, i));
        }
        int lichPhien = lich.stream().filter(id -> id % 10 == 5).findFirst().orElseThrow();
        int phien = dem("INSERT INTO phien_ca (id_lich, id_nhan_vien, gio_mo, tien_dau_ca, gio_chot, so_don, doanh_thu, trang_thai) OUTPUT INSERTED.id_phien "
                + "SELECT id_lich, id_nhan_vien, DATEADD(HOUR, 1, CAST(ngay_lam AS DATETIME)), 500000, DATEADD(HOUR, 5, CAST(ngay_lam AS DATETIME)), 2, 900000, 1 "
                + "FROM lich_lam_viec WHERE id_lich = ?", lichPhien);
        int hd = dem("SELECT TOP 1 id_hoa_don FROM hoa_don ORDER BY id_hoa_don");
        jdbc.update("UPDATE hoa_don SET id_phien_ca = ? WHERE id_hoa_don = ?", phien, hd);

        assertThat(khoiTao.khoiTao()).isTrue();

        for (String b : List.of("ca_ban_hang", "loai_thu_chi", "phieu_thu_chi", "cham_cong"))
            assertThat(dem("SELECT COUNT(*) FROM sys.tables WHERE name = ?", b)).as(b).isEqualTo(1);
        assertThat(dem("SELECT COUNT(*) FROM sys.indexes WHERE name = 'UX_ca_ban_hang_dang_mo'")).isEqualTo(1);
        assertThat(dem("SELECT COUNT(*) FROM loai_thu_chi")).isEqualTo(6);
        // phiên cũ → ca bán hàng đã chốt + chấm công, hóa đơn gắn theo; bảng cũ để nguyên
        int cbh = dem("SELECT id_ca_ban_hang FROM ca_ban_hang WHERE ma_ca = ? AND trang_thai = 1 AND so_don = 2", "CBH-CU-" + phien);
        assertThat(dem("SELECT id_ca_ban_hang FROM hoa_don WHERE id_hoa_don = ?", hd)).isEqualTo(cbh);
        assertThat(dem("SELECT COUNT(*) FROM cham_cong WHERE id_lich = ? AND nguoi_sua = N'Hệ thống'", lichPhien)).isEqualTo(1);
        assertThat(dem("SELECT COUNT(*) FROM sys.tables WHERE name = 'phien_ca'")).isEqualTo(1);
        // chấm công mẫu: số dư 0 vắng, 1–2 muộn > 5′, 3 về sớm, còn lại đúng giờ
        String sl = lich.toString().replace("[", "(").replace("]", ")");
        assertThat(dem("SELECT COUNT(*) FROM cham_cong WHERE id_lich IN " + sl)).isEqualTo(9);
        for (int id : lich) {
            if (id == lichPhien) continue;
            int r = id % 10;
            if (r == 0) { assertThat(dem("SELECT COUNT(*) FROM cham_cong WHERE id_lich = ?", id)).isZero(); continue; }
            int muon = dem("SELECT DATEDIFF(MINUTE, DATEADD(HOUR, -7, CAST(l.ngay_lam AS DATETIME) + CAST('08:00' AS DATETIME)), c.gio_vao) "
                    + "FROM cham_cong c JOIN lich_lam_viec l ON l.id_lich = c.id_lich WHERE c.id_lich = ?", id);
            int veSom = dem("SELECT DATEDIFF(MINUTE, c.gio_ra, DATEADD(HOUR, -7, CAST(l.ngay_lam AS DATETIME) + CAST('12:00' AS DATETIME))) "
                    + "FROM cham_cong c JOIN lich_lam_viec l ON l.id_lich = c.id_lich WHERE c.id_lich = ?", id);
            if (r == 1 || r == 2) assertThat(muon).as("lịch %d muộn", id).isBetween(6, 19);
            else assertThat(muon).as("lịch %d", id).isLessThanOrEqualTo(0);
            if (r == 3) assertThat(veSom).as("lịch %d về sớm", id).isBetween(10, 30);
            else assertThat(veSom).as("lịch %d", id).isLessThanOrEqualTo(0);
        }
    }

    @Test
    @DisplayName("Đã có rồi → chạy lại không lỗi, không thêm chấm công mẫu, không đụng dữ liệu")
    void chayLai() {
        int cc = dem("SELECT COUNT(*) FROM cham_cong"), loai = dem("SELECT COUNT(*) FROM loai_thu_chi"), cbh = dem("SELECT COUNT(*) FROM ca_ban_hang");
        assertThat(khoiTao.khoiTao()).isTrue();
        assertThat(khoiTao.khoiTao()).isTrue();
        assertThat(dem("SELECT COUNT(*) FROM cham_cong")).isEqualTo(cc);
        assertThat(dem("SELECT COUNT(*) FROM loai_thu_chi")).isEqualTo(loai);
        assertThat(dem("SELECT COUNT(*) FROM ca_ban_hang")).isEqualTo(cbh);
    }
}
