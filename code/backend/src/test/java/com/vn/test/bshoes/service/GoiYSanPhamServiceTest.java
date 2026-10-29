package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.GoiYSanPhamDto;
import com.vn.test.bshoes.dto.SanPhamDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** UC-AD-59: chấm điểm sản phẩm tương tự, thường được mua cùng, loại sản phẩm hết hàng / chính nó. */
class GoiYSanPhamServiceTest {

    private static SanPhamDto sp(int id, String loai, String hang, String kieu, String gia, boolean dangBan, int ton) {
        SanPhamDto p = new SanPhamDto();
        p.setId(id);
        p.setMa("SP" + id);
        p.setTen("Giày " + id);
        p.setLoaiSP(loai);
        p.setThuongHieu(hang);
        p.setKieuDang(kieu);
        p.setGiaTu(new BigDecimal(gia));
        p.setDangBan(dangBan);
        p.setTongTon(ton);
        return p;
    }

    private final SanPhamDto goc = sp(1, "Sneaker", "Nike", "Thấp cổ", "3000000", true, 10);

    @Test
    @DisplayName("Điểm: cùng danh mục +3, cùng hãng +2, cùng kiểu dáng +1, giá lệch ≤ 30% +2; khác cả danh mục lẫn hãng = 0")
    void diem() {
        assertThat(GoiYSanPhamService.diem(goc, sp(2, "Sneaker", "Nike", "Thấp cổ", "3500000", true, 1))).isEqualTo(8);
        assertThat(GoiYSanPhamService.diem(goc, sp(3, "Sneaker", "Adidas", "Cao cổ", "9000000", true, 1))).isEqualTo(3);
        assertThat(GoiYSanPhamService.diem(goc, sp(4, "Running", "Nike", "Thấp cổ", "2100000", true, 1))).isEqualTo(5);
        assertThat(GoiYSanPhamService.diem(goc, sp(5, "Running", "Puma", "Thấp cổ", "3000000", true, 1))).isZero();
    }

    @Test
    @DisplayName("Tương tự: điểm cao trước, cùng điểm thì giá gần trước; bỏ chính nó, hết hàng, không bày bán")
    void tuongTu() {
        List<SanPhamDto> ds = List.of(goc,
                sp(2, "Sneaker", "Adidas", "Cao cổ", "9000000", true, 5),
                sp(3, "Sneaker", "Nike", "Thấp cổ", "3200000", true, 5),
                sp(4, "Sneaker", "Nike", "Thấp cổ", "3100000", true, 0),     // hết hàng
                sp(5, "Sneaker", "Nike", "Thấp cổ", "3050000", false, 9),    // không bày bán
                sp(6, "Sneaker", "Nike", "Thấp cổ", "2900000", true, 3),
                sp(7, "Running", "Puma", "Thấp cổ", "3000000", true, 3));
        assertThat(GoiYSanPhamService.tuongTu(goc, ds)).extracting(GoiYSanPhamDto.The::getId).containsExactly(6, 3, 2);
    }

    @Test
    @DisplayName("Mua cùng: theo số đơn, bỏ hết hàng / chính nó / sản phẩm đã ẩn (không có trong danh sách)")
    void muaCung() {
        List<SanPhamDto> ds = List.of(goc, sp(2, "A", "B", null, "1", true, 3), sp(3, "A", "B", null, "1", true, 0), sp(4, "A", "B", null, "1", true, 2));
        Map<Integer, Integer> soDon = new LinkedHashMap<>();
        soDon.put(3, 9);
        soDon.put(4, 5);
        soDon.put(99, 4);   // đã ẩn
        soDon.put(2, 1);
        List<GoiYSanPhamDto.The> r = GoiYSanPhamService.muaCung(goc, ds, soDon);
        assertThat(r).extracting(GoiYSanPhamDto.The::getId).containsExactly(4, 2);
        assertThat(r).extracting(GoiYSanPhamDto.The::getSoDonMuaCung).containsExactly(5, 1);
    }

    @Test
    @DisplayName("Tối đa 8 gợi ý")
    void toiDa() {
        List<SanPhamDto> ds = new java.util.ArrayList<>(List.of(goc));
        for (int i = 2; i < 20; i++) ds.add(sp(i, "Sneaker", "Nike", "Thấp cổ", "3000000", true, 1));
        assertThat(GoiYSanPhamService.tuongTu(goc, ds)).hasSize(8);
    }
}
