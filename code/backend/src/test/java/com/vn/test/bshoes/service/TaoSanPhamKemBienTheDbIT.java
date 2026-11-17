package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.BienTheDto;
import com.vn.test.bshoes.dto.SanPhamDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #172: trang Thêm sản phẩm — sản phẩm + biến thể lưu trong một giao dịch.
 * Chạy: ./mvnw test -Dtest=TaoSanPhamKemBienTheDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class TaoSanPhamKemBienTheDbIT {

    @Autowired SanPhamQlService ql;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager tm;

    /** Thuộc tính lấy theo sản phẩm mẫu 1, chỉ đổi tên. */
    private SanPhamDto sp(String ten) {
        SanPhamDto m = ql.findById(1);
        SanPhamDto d = new SanPhamDto();
        d.setTen(ten);
        d.setIdLoaiSanPham(m.getIdLoaiSanPham());
        d.setLoaiSP(m.getLoaiSP());
        d.setThuongHieu(m.getThuongHieu());
        d.setChatLieu(m.getChatLieu());
        d.setKieuDang(m.getKieuDang());
        d.setCoGiay(m.getCoGiay());
        d.setDayGiay(m.getDayGiay());
        d.setXuatXu(m.getXuatXu());
        d.setThoiHanBaoHanh(12);
        return d;
    }

    private BienTheDto bt(String maMau, String maSize, String gia) {
        BienTheDto d = new BienTheDto();
        d.setMau(jdbc.queryForObject("SELECT ten_mau_sac FROM mau_sac WHERE ma_mau_sac = ?", String.class, maMau));
        d.setSize(jdbc.queryForObject("SELECT ten_kich_co FROM kich_co WHERE ma_kich_co = ?", String.class, maSize));
        d.setGia(new BigDecimal(gia));
        d.setTon(10);
        return d;
    }

    private int dem(String ten) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM san_pham WHERE ten_san_pham = ?", Integer.class, ten);
    }

    @Test
    @DisplayName("hợp lệ → tạo sản phẩm + đủ biến thể, trả về kèm danh sách biến thể")
    void taoDu() {
        SanPhamDto kq = ql.createKemBienThe(sp("Test Kèm Biến Thể"),
                List.of(bt("BLACK", "SIZE38", "1500000"), bt("BLACK", "SIZE39", "1500000"), bt("RED", "SIZE38", "1600000")));
        assertThat(kq.getId()).isNotNull();
        assertThat(kq.getBienThe()).hasSize(3).allMatch(v -> v.getMa().startsWith("SPCT") && v.getTon() == 10);
        assertThat(dem("Test Kèm Biến Thể")).isEqualTo(1);
    }

    @Test
    @DisplayName("không có biến thể → báo lỗi, không tạo sản phẩm")
    void khongBienThe() {
        assertThatThrownBy(() -> ql.createKemBienThe(sp("Test Không Biến Thể"), List.of())).hasMessageContaining("Chưa có biến thể");
        assertThat(dem("Test Không Biến Thể")).isZero();
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("rollback thật: một biến thể lỗi (trùng màu + cỡ) → sản phẩm cũng không được lưu")
    void rollback() {
        String ten = "Test Rollback Kèm Biến Thể";
        assertThatThrownBy(() -> new TransactionTemplate(tm).executeWithoutResult(t ->
                ql.createKemBienThe(sp(ten), List.of(bt("BLACK", "SIZE38", "1500000"), bt("BLACK", "SIZE38", "1500000")))))
                .hasMessageContaining("trùng");
        assertThat(dem(ten)).isZero();
    }
}
