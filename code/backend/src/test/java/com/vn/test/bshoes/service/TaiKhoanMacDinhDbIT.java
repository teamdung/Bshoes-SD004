package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.KhachHangDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * UC-AD-84 trên SQL Server thật: tài khoản khách mặc định trong dữ liệu mẫu đăng nhập được ngay.
 * Chạy: {@code ./mvnw test -Dtest=TaiKhoanMacDinhDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT}
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class TaiKhoanMacDinhDbIT {

    @Autowired KhachHangService khachHang;

    @Test
    @DisplayName("nhathuy / 123456 đăng nhập được bằng tên đăng nhập, SĐT và email; sai mật khẩu thì không")
    void nhathuy() {
        KhachHangDto k = khachHang.login("nhathuy", "123456");
        assertThat(k).isNotNull();
        assertThat(k.getTen()).isEqualTo("Nhật Huy");
        assertThat(khachHang.login("NhatHuy", "123456")).isNotNull();
        assertThat(khachHang.login("0911000011", "123456").getId()).isEqualTo(k.getId());
        assertThat(khachHang.login("nhathuy@gmail.com", "123456").getId()).isEqualTo(k.getId());
        assertThat(khachHang.login("nhathuy", "1234567")).isNull();
    }
}
