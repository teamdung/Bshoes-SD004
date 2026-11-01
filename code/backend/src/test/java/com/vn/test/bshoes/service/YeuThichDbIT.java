package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.GoiYSanPhamDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * UC-AD-56 trên SQL Server thật: yêu thích lưu theo khách, gộp không trùng, sản phẩm ẩn không hiện.
 * Chạy: {@code ./mvnw test -Dtest=YeuThichDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT}
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class YeuThichDbIT {

    @Autowired YeuThichService yeuThich;
    @Autowired JdbcTemplate jdbc;
    @jakarta.persistence.PersistenceContext jakarta.persistence.EntityManager em;

    private int sp(String ma) {
        return jdbc.queryForObject("SELECT id_san_pham FROM san_pham WHERE ma_san_pham = ?", Integer.class, ma);
    }

    private static List<Integer> ids(List<GoiYSanPhamDto.The> ds) {
        return ds.stream().map(GoiYSanPhamDto.The::getId).toList();
    }

    @Test
    @DisplayName("Thêm / bỏ tim; mới bấm đứng đầu; thẻ có tên, ảnh, giá; bấm lại không trùng")
    void themXoa() {
        int a = sp("SP001"), b = sp("SP002");
        yeuThich.them(1, a);
        List<GoiYSanPhamDto.The> r = yeuThich.them(1, b);
        assertThat(ids(r)).containsExactly(b, a);
        assertThat(r.get(1).getTen()).isEqualTo("Nike Air Force 1 White");
        assertThat(r.get(1).getGiaTu()).isNotNull();
        assertThat(ids(yeuThich.them(1, a))).containsExactly(b, a);
        assertThat(ids(yeuThich.xoa(1, b))).containsExactly(a);
    }

    @Test
    @DisplayName("Đăng nhập máy khác đọc lại cùng danh sách; gộp danh sách trên máy không tạo trùng; đếm số người")
    void gopVaDem() {
        int a = sp("SP001"), b = sp("SP002"), c = sp("SP003");
        long truoc = yeuThich.soNguoi(a);
        yeuThich.them(1, a);
        List<GoiYSanPhamDto.The> r = yeuThich.gop(1, List.of(c, a, b, 999999));
        assertThat(ids(r)).containsExactlyInAnyOrder(a, b, c);
        assertThat(ids(r).get(0)).isEqualTo(c);
        em.clear();
        assertThat(ids(yeuThich.lay(1))).isEqualTo(ids(r));
        yeuThich.them(2, a);
        assertThat(yeuThich.soNguoi(a)).isEqualTo(truoc + 2);
        assertThat(ids(yeuThich.lay(2))).containsExactly(a);
    }

    @Test
    @DisplayName("Sản phẩm bị ẩn không còn trong danh sách và không thêm được")
    void anSanPham() {
        int a = sp("SP001"), b = sp("SP002");
        yeuThich.them(1, a);
        yeuThich.them(1, b);
        jdbc.update("UPDATE san_pham SET trang_thai_xoa = 1 WHERE id_san_pham = ?", b);
        em.clear();
        assertThat(ids(yeuThich.lay(1))).containsExactly(a);
        assertThatThrownBy(() -> yeuThich.them(2, b)).isInstanceOf(IllegalArgumentException.class);
    }
}
