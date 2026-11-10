package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.service.impl.HoaDonServiceImpl;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * UC-AD-89 trên SQL Server thật: mỗi thu ngân mở tối đa 5 hóa đơn chờ tại quầy, đếm riêng từng người.
 * Chạy: {@code ./mvnw test -Dtest=GioiHanDonQuayDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT}
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class GioiHanDonQuayDbIT {

    private static final int THU_NGAN_A = 2;
    private static final int THU_NGAN_B = 3;

    @Autowired HoaDonService hoaDon;
    @Autowired JdbcTemplate jdbc;

    private int dangMo(int nv) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM hoa_don WHERE trang_thai = 0 AND loai_hoa_don = 0 AND id_nhan_vien = ?",
                Integer.class, nv);
    }

    @Test
    @DisplayName("Thu ngân A mở đủ 5 đơn → đơn thứ 6 bị chặn; thu ngân B vẫn mở được; mỗi người chỉ thấy đơn của mình")
    void moiThuNganNamDon() {
        assertThat(HoaDonServiceImpl.MAX_PENDING).isEqualTo(5);
        List<Integer> cuaA = new ArrayList<>();
        for (int i = dangMo(THU_NGAN_A); i < HoaDonServiceImpl.MAX_PENDING; i++) {
            cuaA.add(hoaDon.createEmpty(THU_NGAN_A).getId());
        }
        assertThat(dangMo(THU_NGAN_A)).isEqualTo(5);
        assertThatThrownBy(() -> hoaDon.createEmpty(THU_NGAN_A))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("5 hóa đơn chờ");

        HoaDonDto b = hoaDon.createEmpty(THU_NGAN_B);
        assertThat(b.getId()).isNotNull();

        assertThat(hoaDon.findCart(THU_NGAN_A)).extracting(HoaDonDto::getId).containsAll(cuaA).doesNotContain(b.getId());
        assertThat(hoaDon.findCart(THU_NGAN_B)).extracting(HoaDonDto::getId).contains(b.getId()).doesNotContainAnyElementsOf(cuaA);

        // hủy bớt 1 đơn của A → mở lại được
        hoaDon.huy(cuaA.isEmpty() ? hoaDon.findCart(THU_NGAN_A).get(0).getId() : cuaA.get(0), THU_NGAN_A);
        assertThat(hoaDon.createEmpty(THU_NGAN_A).getId()).isNotNull();
    }
}
