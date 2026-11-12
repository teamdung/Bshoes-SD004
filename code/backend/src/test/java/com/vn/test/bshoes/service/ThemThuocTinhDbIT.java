package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AttributeDto;
import com.vn.test.bshoes.dto.AttributeMoTaDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * #147 UC-AD-01: thêm danh mục / thuộc tính từ màn hình không gửi mã — server tự sinh mã
 * (tiền tố + id 3 chữ số). Trước đây cột mã NOT NULL nên mọi lần thêm đều lỗi 500.
 * Chạy: ./mvnw test -Dtest=ThemThuocTinhDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class ThemThuocTinhDbIT {

    @Autowired LoaiSanPhamService loaiSanPham;
    @Autowired ChatLieuService chatLieu;
    @Autowired KieuDangService kieuDang;
    @Autowired KieuCoGiayService kieuCoGiay;
    @Autowired KieuDayGiayService kieuDayGiay;
    @Autowired ThuongHieuService thuongHieu;
    @Autowired XuatSuService xuatSu;
    @Autowired MauSacService mauSac;
    @Autowired KichCoService kichCo;

    private static AttributeDto moi(String ten) { return new AttributeDto(null, null, ten, true); }
    private static AttributeMoTaDto moiMoTa(String ten) { return new AttributeMoTaDto(null, null, ten, "mô tả", true); }

    private static void kiemTra(String ma, Integer id, String tienTo) {
        assertThat(ma).isEqualTo(String.format("%s%03d", tienTo, id));
    }

    @Test
    @DisplayName("thêm 9 loại không gửi mã → server sinh mã theo tiền tố + id")
    void themKhongGuiMa() {
        AttributeMoTaDto l = loaiSanPham.create(moiMoTa("Test loại"));
        kiemTra(l.getMa(), l.getId(), "LSP");
        AttributeMoTaDto th = thuongHieu.create(moiMoTa("Test hãng"));
        kiemTra(th.getMa(), th.getId(), "TH");
        AttributeMoTaDto xs = xuatSu.create(moiMoTa("Test xứ"));
        kiemTra(xs.getMa(), xs.getId(), "XS");

        AttributeDto cl = chatLieu.create(moi("Test chất liệu"));
        kiemTra(cl.getMa(), cl.getId(), "CL");
        AttributeDto kd = kieuDang.create(moi("Test kiểu dáng"));
        kiemTra(kd.getMa(), kd.getId(), "KD");
        AttributeDto cg = kieuCoGiay.create(moi("Test cổ"));
        kiemTra(cg.getMa(), cg.getId(), "CG");
        AttributeDto dg = kieuDayGiay.create(moi("Test dây"));
        kiemTra(dg.getMa(), dg.getId(), "DG");
        AttributeDto ms = mauSac.create(moi("Test màu"));
        kiemTra(ms.getMa(), ms.getId(), "MS");
        AttributeDto kc = kichCo.create(moi("47"));
        kiemTra(kc.getMa(), kc.getId(), "KC");
    }

    @Test
    @DisplayName("mã client gửi lên bị bỏ qua; thêm hai lần liên tiếp không trùng mã")
    void boQuaMaClientVaKhongTrung() {
        AttributeDto a = mauSac.create(new AttributeDto(null, "RED", "Test đỏ 2", true));
        AttributeDto b = mauSac.create(moi("Test xanh 2"));
        kiemTra(a.getMa(), a.getId(), "MS");
        assertThat(b.getMa()).isNotEqualTo(a.getMa());
    }
}
