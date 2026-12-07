package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.HoaDonDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * UC-AD-87 trên SQL Server thật: hủy hóa đơn chờ tại quầy thì hoàn kho và xóa hẳn (không thành
 * hóa đơn "Đã hủy" trong lịch sử); đơn online vẫn hủy như cũ.
 * Chạy: {@code ./mvnw test -Dtest=HuyTaiQuayDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT}
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class HuyTaiQuayDbIT {

    private static final int NV = 3;            // nhân viên seed
    private static final int BIEN_THE = 15;

    @Autowired HoaDonService hoaDon;
    @Autowired JdbcTemplate jdbc;
    @PersistenceContext EntityManager em;

    private int ton(int id) {
        return jdbc.queryForObject("SELECT so_luong_ton FROM san_pham_chi_tiet WHERE id_san_pham_chi_tiet = ?", Integer.class, id);
    }

    private int dem(String sql, Object... args) {
        return jdbc.queryForObject(sql, Integer.class, args);
    }

    @Test
    @DisplayName("Hủy hóa đơn chờ tại quầy có hàng → hoàn kho, xóa hóa đơn + dòng hàng + lịch sử")
    void huyCoHang() {
        int tonTruoc = ton(BIEN_THE);
        HoaDonDto hd = hoaDon.createEmpty(NV);
        AddItemRequest a = new AddItemRequest();
        a.setIdSanPhamChiTiet(BIEN_THE);
        a.setSoLuong(2);
        hoaDon.addItem(hd.getId(), a);
        em.flush();
        assertThat(ton(BIEN_THE)).isEqualTo(tonTruoc - 2);

        HoaDonDto kq = hoaDon.huy(hd.getId(), NV);
        em.flush();
        assertThat(kq.getTrangThai()).isEqualTo("Đã hủy");
        assertThat(ton(BIEN_THE)).isEqualTo(tonTruoc);
        assertThat(dem("SELECT COUNT(*) FROM hoa_don WHERE id_hoa_don = ?", hd.getId())).isZero();
        assertThat(dem("SELECT COUNT(*) FROM hoa_don_chi_tiet WHERE id_hoa_don = ?", hd.getId())).isZero();
        assertThat(dem("SELECT COUNT(*) FROM lich_su_hoa_don WHERE id_hoa_don = ?", hd.getId())).isZero();
    }

    @Test
    @DisplayName("Hủy hóa đơn chờ tại quầy còn trống → xóa luôn, không còn trong danh sách đơn chờ")
    void huyRong() {
        HoaDonDto hd = hoaDon.createEmpty(NV);
        hoaDon.huy(hd.getId(), NV);
        em.flush();
        assertThat(dem("SELECT COUNT(*) FROM hoa_don WHERE id_hoa_don = ?", hd.getId())).isZero();
        assertThat(hoaDon.findCart()).extracting(HoaDonDto::getId).doesNotContain(hd.getId());
    }

    @Test
    @DisplayName("Đơn online bị hủy vẫn giữ lại, trạng thái Đã hủy (khách / cửa hàng còn tra cứu được)")
    void huyOnlineVanGiu() {
        Integer id = jdbc.queryForObject("SELECT TOP 1 id_hoa_don FROM hoa_don WHERE loai_hoa_don = 1 AND trang_thai = 0 ORDER BY id_hoa_don", Integer.class);
        hoaDon.huy(id, NV);
        em.flush();
        assertThat(jdbc.queryForObject("SELECT trang_thai FROM hoa_don WHERE id_hoa_don = ?", Integer.class, id)).isEqualTo(4);
    }
}
