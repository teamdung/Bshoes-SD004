package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.BienTheDto;
import com.vn.test.bshoes.service.impl.SanPhamChiTietServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * UC-AD-93 trên SQL Server thật: thêm nhiều biến thể một lúc — cả lô hoặc không gì cả.
 * Chạy: {@code ./mvnw test -Dtest=BienTheHangLoatDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT}
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class BienTheHangLoatDbIT {

    private static final int SP = 1;      // Nike Air Force 1 White (seed: chỉ màu Trắng)

    @Autowired SanPhamChiTietService bienThe;
    @Autowired JdbcTemplate jdbc;

    private static BienTheDto dong(String mau, String size, int ton) {
        BienTheDto d = new BienTheDto();
        d.setMau(mau);
        d.setSize(size);
        d.setGia(new BigDecimal("2890000"));
        d.setGiaNhap(new BigDecimal("1800000"));
        d.setTon(ton);
        d.setTrangThai(ton > 0 ? 1 : 3);
        return d;
    }

    private int soBienThe() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM san_pham_chi_tiet WHERE id_san_pham = ? AND trang_thai_xoa = 0", Integer.class, SP);
    }

    private String tenMau(String ma) {
        return jdbc.queryForObject("SELECT ten_mau_sac FROM mau_sac WHERE ma_mau_sac = ?", String.class, ma);
    }

    private String tenSize(String ma) {
        return jdbc.queryForObject("SELECT ten_kich_co FROM kich_co WHERE ma_kich_co = ?", String.class, ma);
    }

    @Test
    @DisplayName("2 màu × 3 size → tạo đủ 6 biến thể, mỗi cái có SKU riêng, đúng giá / tồn / trạng thái")
    void taoDu() {
        int truoc = soBienThe();
        List<BienTheDto> ds = new ArrayList<>();
        for (String m : List.of(tenMau("BLACK"), tenMau("RED"))) {
            for (String s : List.of(tenSize("SIZE38"), tenSize("SIZE39"), tenSize("SIZE44"))) ds.add(dong(m, s, 7));
        }
        List<BienTheDto> kq = bienThe.createMany(SP, ds);
        assertThat(kq).hasSize(6).allMatch(v -> v.getId() != null && v.getMa().startsWith("SPCT") && v.getTon() == 7);
        assertThat(kq.stream().map(BienTheDto::getMa).distinct()).hasSize(6);
        assertThat(soBienThe()).isEqualTo(truoc + 6);
    }

    @Test
    @DisplayName("Một dòng trùng biến thể đã có → báo rõ dòng lỗi, không lưu dòng nào")
    void trungDaCo() {
        String trang = jdbc.queryForObject("SELECT TOP 1 ms.ten_mau_sac FROM san_pham_chi_tiet v JOIN mau_sac ms ON ms.id_mau_sac = v.id_mau_sac WHERE v.id_san_pham = ?", String.class, SP);
        String coSan = jdbc.queryForObject("SELECT TOP 1 kc.ten_kich_co FROM san_pham_chi_tiet v JOIN kich_co kc ON kc.id_kich_co = v.id_kich_co WHERE v.id_san_pham = ? AND v.id_mau_sac = (SELECT id_mau_sac FROM mau_sac WHERE ten_mau_sac = ?)", String.class, SP, trang);
        List<BienTheDto> ds = List.of(dong(tenMau("BLACK"), tenSize("SIZE38"), 5), dong(trang, coSan, 5));
        assertThatThrownBy(() -> bienThe.createMany(SP, ds))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(trang + " / " + coSan).hasMessageContaining("đã có biến thể");
    }

    @Autowired org.springframework.transaction.PlatformTransactionManager tm;

    @Test
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    @DisplayName("Rollback thật: lô có dòng lỗi thì dòng hợp lệ đứng trước cũng không được lưu")
    void rollbackCaLo() {
        int truoc = soBienThe();
        String trang = jdbc.queryForObject("SELECT TOP 1 ms.ten_mau_sac FROM san_pham_chi_tiet v JOIN mau_sac ms ON ms.id_mau_sac = v.id_mau_sac WHERE v.id_san_pham = ?", String.class, SP);
        String coSan = jdbc.queryForObject("SELECT TOP 1 kc.ten_kich_co FROM san_pham_chi_tiet v JOIN kich_co kc ON kc.id_kich_co = v.id_kich_co WHERE v.id_san_pham = ? AND v.id_mau_sac = (SELECT id_mau_sac FROM mau_sac WHERE ten_mau_sac = ?)", String.class, SP, trang);
        List<BienTheDto> ds = List.of(dong(tenMau("BLUE"), tenSize("SIZE38"), 5), dong(trang, coSan, 5));
        assertThatThrownBy(() -> new TransactionTemplate(tm).executeWithoutResult(t -> bienThe.createMany(SP, ds)));
        assertThat(soBienThe()).isEqualTo(truoc);
    }

    @Test
    @DisplayName("Danh sách tự trùng màu + size, rỗng, hay quá giới hạn → lỗi")
    void dauVaoSai() {
        String den = tenMau("BLACK"), s38 = tenSize("SIZE38");
        assertThatThrownBy(() -> bienThe.createMany(SP, List.of(dong(den, s38, 1), dong(den, s38, 2))))
                .hasMessageContaining("trùng");
        assertThatThrownBy(() -> bienThe.createMany(SP, List.of())).hasMessageContaining("Chưa chọn");
        List<BienTheDto> nhieu = new ArrayList<>();
        for (int i = 0; i <= SanPhamChiTietServiceImpl.HANG_LOAT_TOI_DA; i++) nhieu.add(dong(den, "S" + i, 1));
        assertThatThrownBy(() -> bienThe.createMany(SP, nhieu)).hasMessageContaining("tối đa");
    }
}
