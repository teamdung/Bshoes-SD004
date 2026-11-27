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
 * #199 trên SQL Server thật: danh sách khách để chọn phiếu cá nhân theo nhóm. Chạy:
 * {@code ./mvnw test -Dtest=PhieuCaNhanNhomDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT}
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class PhieuCaNhanNhomDbIT {

    @Autowired PhieuCaNhanService caNhan;
    @Autowired DiemThuongService diemThuong;
    @Autowired BoomHangService boomHang;
    @Autowired JdbcTemplate jdbc;

    @Test
    @DisplayName("hạng, ngày đăng ký, hạn chế COD của từng khách khớp trang điểm thưởng / bom hàng")
    void khopQuyTacSanCo() {
        List<PhieuCaNhanService.KhachNhanPhieu> ds = caNhan.khachChoChon(null, null);
        assertThat(ds).isNotEmpty();
        for (var k : ds) {
            assertThat(k.hang()).as("hạng của %s", k.ma()).isEqualTo(diemThuong.tongQuan(k.id()).maHang());
            assertThat(k.hanCheCod()).as("hạn chế COD của %s", k.ma()).isEqualTo(boomHang.chanCod(k.id(), null));
            assertThat(k.ngayDangKy()).as("ngày đăng ký của %s", k.ma()).matches("\\d{4}-\\d{2}-\\d{2}");
        }
    }

    @Test
    @DisplayName("chi tiêu đơn Hoàn thành 365 ngày từ 15 triệu → hạng Vàng")
    void chiTieuCaoThanhVang() {
        int idKhach = jdbc.queryForObject("SELECT id_khach_hang FROM hoa_don WHERE id_hoa_don = 1", Integer.class);
        jdbc.update("UPDATE hoa_don SET trang_thai = 3, tong_tien_phai_tra = 16000000, ngay_tao = SYSUTCDATETIME() WHERE id_hoa_don = 1");
        var k = caNhan.khachChoChon(null, null).stream().filter(x -> x.id() == idKhach).findFirst().orElseThrow();
        assertThat(k.hang()).isEqualTo("VANG");
        assertThat(diemThuong.tongQuan(idKhach).maHang()).isEqualTo("VANG");
    }
}
