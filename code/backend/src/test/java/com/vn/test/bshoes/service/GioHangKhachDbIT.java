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
 * UC-AD-57 trên SQL Server thật: giỏ hàng lưu theo khách, gộp không vượt tồn. Chạy:
 * {@code ./mvnw test -Dtest=GioHangKhachDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT}
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class GioHangKhachDbIT {

    @Autowired GioHangKhachService gio;
    @Autowired JdbcTemplate jdbc;
    @jakarta.persistence.PersistenceContext jakarta.persistence.EntityManager em;

    private int id(String sku) {
        return jdbc.queryForObject("SELECT id_san_pham_chi_tiet FROM san_pham_chi_tiet WHERE sku = ?", Integer.class, sku);
    }

    private int ton(int id) {
        return jdbc.queryForObject("SELECT so_luong_ton FROM san_pham_chi_tiet WHERE id_san_pham_chi_tiet = ?", Integer.class, id);
    }

    private static GioHangKhachService.Dong d(int id, int sl) {
        return new GioHangKhachService.Dong(id, sl);
    }

    @Test
    @DisplayName("Lưu ở \"máy A\" rồi đọc lại (\"máy B\") thấy cùng giỏ, đủ tên / màu / size / giá; thêm giỏ không trừ kho")
    void luuVaDoc() {
        int af = id("AF1-WHT-40"), dunk = id("DUNK-PANDA-40");
        int tonAf = ton(af);
        gio.thay(1, List.of(d(af, 2), d(dunk, 1)));
        List<GioHangKhachService.DongGio> r = gio.lay(1);
        assertThat(r).extracting(GioHangKhachService.DongGio::id).containsExactly(af, dunk);
        assertThat(r.get(0).soLuong()).isEqualTo(2);
        assertThat(r.get(0).ten()).isEqualTo("Nike Air Force 1 White");
        assertThat(r.get(0).mauSize()).isEqualTo("Trắng / 40");
        assertThat(r.get(0).gia()).isNotNull();
        assertThat(r.get(0).maSanPham()).isEqualTo("SP001");
        assertThat(ton(af)).isEqualTo(tonAf);
    }

    @Test
    @DisplayName("Thay giỏ: dòng không còn trong danh sách bị xóa")
    void thay() {
        int af = id("AF1-WHT-40"), dunk = id("DUNK-PANDA-40");
        gio.thay(1, List.of(d(af, 2), d(dunk, 1)));
        gio.thay(1, List.of(d(dunk, 3)));
        assertThat(gio.lay(1)).extracting(GioHangKhachService.DongGio::id).containsExactly(dunk);
        gio.thay(1, List.of());
        assertThat(gio.lay(1)).isEmpty();
    }

    @Test
    @DisplayName("Gộp khi đăng nhập: cộng số lượng cùng biến thể, không vượt tồn; thêm biến thể mới")
    void gop() {
        int jordan = id("AJ1-BLK-41"), con = id("CON-WHT-40");
        int tonJ = ton(jordan);                      // seed: 8
        gio.thay(1, List.of(d(jordan, tonJ - 2)));
        List<GioHangKhachService.DongGio> r = gio.gop(1, List.of(d(jordan, 5), d(con, 1)));
        assertThat(r).extracting(GioHangKhachService.DongGio::id).containsExactly(jordan, con);
        assertThat(r.get(0).soLuong()).isEqualTo(tonJ);
        assertThat(r.get(1).soLuong()).isEqualTo(1);
    }

    @Test
    @DisplayName("Giỏ tách riêng theo khách; biến thể bị ẩn thì bỏ khỏi giỏ")
    void rieng() {
        int af = id("AF1-WHT-40"), dunk = id("DUNK-PANDA-40");
        gio.thay(1, List.of(d(af, 1)));
        gio.thay(2, List.of(d(dunk, 1)));
        assertThat(gio.lay(1)).extracting(GioHangKhachService.DongGio::id).containsExactly(af);
        assertThat(gio.lay(2)).extracting(GioHangKhachService.DongGio::id).containsExactly(dunk);
        jdbc.update("UPDATE san_pham_chi_tiet SET trang_thai_xoa = 1 WHERE id_san_pham_chi_tiet = ?", dunk);
        em.clear();     // như một request mới: không dùng entity cũ trong bộ nhớ
        assertThat(gio.lay(2)).isEmpty();
        assertThat(gio.gop(2, List.of())).isEmpty();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM gio_hang_khach WHERE id_khach_hang = 2", Integer.class)).isZero();
    }
}
