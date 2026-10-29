package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.GoiYSanPhamDto;
import com.vn.test.bshoes.dto.PosSanPhamDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * UC-AD-59 trên SQL Server thật: "thường được mua cùng" theo hóa đơn seed, sản phẩm ẩn không
 * còn được bày ở storefront. Chạy: {@code ./mvnw test -Dtest=GoiYSanPhamDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT}
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class GoiYSanPhamDbIT {

    @Autowired GoiYSanPhamService goiY;
    @Autowired SanPhamService sanPham;
    @Autowired SanPhamChiTietService bienThe;

    @Test
    @DisplayName("HD004 có Ultraboost (SP 4) và Converse (SP 7): mua cùng nhau 1 đơn; không gợi ý chính nó")
    void muaCung() {
        GoiYSanPhamDto r = goiY.goiY(4);
        assertThat(r.getMuaCung()).extracting(GoiYSanPhamDto.The::getId).contains(7);
        assertThat(r.getMuaCung()).filteredOn(t -> t.getId() == 7).extracting(GoiYSanPhamDto.The::getSoDonMuaCung).containsExactly(1);
        assertThat(r.getTuongTu()).extracting(GoiYSanPhamDto.The::getId).doesNotContain(4);
    }

    @Test
    @DisplayName("Ẩn sản phẩm cha: biến thể biến khỏi storefront và khỏi gợi ý")
    void anSanPham() {
        assertThat(bienThe.storeProducts()).extracting(PosSanPhamDto::getIdSanPham).contains(3);
        sanPham.softDelete("SP003");
        assertThat(bienThe.storeProducts()).extracting(PosSanPhamDto::getIdSanPham).doesNotContain(3);
        assertThat(bienThe.findAvailable()).noneMatch(v -> v.getMa() != null && v.getMa().startsWith("PEG-BLU"));
        assertThat(goiY.goiY(1).getTuongTu()).extracting(GoiYSanPhamDto.The::getId).doesNotContain(3);
    }

    @Test
    @DisplayName("UC-AD-63: tra theo mã cho đường dẫn thân thiện — không phân biệt hoa thường; sản phẩm ẩn / sai mã → null")
    void timTheoMa() {
        assertThat(sanPham.findByMa("sp001").getTen()).isEqualTo("Nike Air Force 1 White");
        assertThat(sanPham.findByMa("SP001").getId()).isEqualTo(1);
        assertThat(sanPham.findByMa("SP999999")).isNull();
        assertThat(sanPham.findByMa(" ")).isNull();
        sanPham.softDelete("SP001");
        assertThat(sanPham.findByMa("SP001")).isNull();
    }

    @Test
    @DisplayName("Sản phẩm không tồn tại: không có gợi ý")
    void khongTonTai() {
        GoiYSanPhamDto r = goiY.goiY(999999);
        assertThat(r.getTuongTu()).isEmpty();
        assertThat(r.getMuaCung()).isEmpty();
    }
}
