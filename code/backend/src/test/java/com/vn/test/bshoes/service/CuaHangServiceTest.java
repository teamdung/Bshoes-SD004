package com.vn.test.bshoes.service;

import com.vn.test.bshoes.repository.CuaHangReader.DieuKien;
import com.vn.test.bshoes.repository.CuaHangReader.DongAnh;
import com.vn.test.bshoes.repository.CuaHangReader.DongBienThe;
import com.vn.test.bshoes.repository.CuaHangReader.PhamVi;
import com.vn.test.bshoes.repository.CuaHangReader.SapXep;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** UC-AD-78: chuyển tham số lọc của trang chủ thành điều kiện SQL, chọn ảnh thẻ, sắp xếp lựa chọn bộ lọc. */
class CuaHangServiceTest {

    private static CuaHangService.Loc loc(String phamVi, String sapXep) {
        return new CuaHangService.Loc(phamVi, null, null, null, null, null, null, null, sapXep);
    }

    @Test
    @DisplayName("từ khóa: bỏ dấu, đ → d, chữ thường, tách từng từ (như utils/timKiem.boDau)")
    void tachTu() {
        assertThat(CuaHangService.tachTu("  Giày  ĐEN Nike ")).containsExactly("giay", "den", "nike");
        assertThat(CuaHangService.tachTu("Xanh dương")).containsExactly("xanh", "duong");
        assertThat(CuaHangService.tachTu("   ")).isEmpty();
        assertThat(CuaHangService.tachTu(null)).isEmpty();
        assertThat(CuaHangService.tachTu("a b c d e f g h i k")).hasSize(8);   // chặn câu truy vấn quá dài
    }

    @Test
    @DisplayName("phạm vi + sắp xếp: tên trên URL → enum; giá trị lạ → mặc định (lưới, bán chạy)")
    void phamViSapXep() {
        assertThat(CuaHangService.dieuKien(loc("dat-truoc", "sap-ve"), null))
                .extracting(DieuKien::phamVi, DieuKien::sapXep).containsExactly(PhamVi.DAT_TRUOC, SapXep.SAP_VE);
        assertThat(CuaHangService.dieuKien(loc("dang-ban", "giam-sau"), null).sapXep()).isEqualTo(SapXep.GIAM_SAU);
        assertThat(CuaHangService.dieuKien(loc("tat-ca", "gia-tang"), null).sapXep()).isEqualTo(SapXep.GIA_TANG);
        assertThat(CuaHangService.dieuKien(loc(null, "asc"), null).sapXep()).isEqualTo(SapXep.GIA_TANG);
        assertThat(CuaHangService.dieuKien(loc(null, "desc"), null).sapXep()).isEqualTo(SapXep.GIA_GIAM);
        assertThat(CuaHangService.dieuKien(loc("bay-ba", "lung-tung"), null))
                .extracting(DieuKien::phamVi, DieuKien::sapXep).containsExactly(PhamVi.LUOI, SapXep.BAN_CHAY);
    }

    @Test
    @DisplayName("ô trống → không lọc; giá âm bị bỏ; giữ thương hiệu / màu / size đã cắt khoảng trắng")
    void oTrong() {
        DieuKien d = CuaHangService.dieuKien(new CuaHangService.Loc(null, 2, "", " Nike ", "", "  ",
                new BigDecimal("-1"), new BigDecimal("2000000"), null), null);
        assertThat(d.idLoai()).isEqualTo(2);
        assertThat(d.thuongHieu()).isEqualTo("Nike");
        assertThat(d.mau()).isNull();
        assertThat(d.size()).isNull();
        assertThat(d.tuKhoa()).isEmpty();
        assertThat(d.giaTu()).isNull();
        assertThat(d.giaDen()).isEqualByComparingTo("2000000");
    }

    @Test
    @DisplayName("ảnh thẻ: ảnh riêng của biến thể → ảnh cùng màu trong thư viện → ảnh đầu tiên (UC-AD-47)")
    void anh() {
        List<DongAnh> thuVien = List.of(new DongAnh(1, 5, "/do.webp"), new DongAnh(1, 9, "/den.webp"));
        assertThat(CuaHangService.anhBienThe(new DongBienThe(1, 10, "/rieng.webp", 9, "Đen", "40", true), thuVien)).isEqualTo("/rieng.webp");
        assertThat(CuaHangService.anhBienThe(new DongBienThe(1, 10, null, 9, "Đen", "40", true), thuVien)).isEqualTo("/den.webp");
        assertThat(CuaHangService.anhBienThe(new DongBienThe(1, 10, "", 3, "Trắng", "40", true), thuVien)).isEqualTo("/do.webp");
        assertThat(CuaHangService.anhBienThe(new DongBienThe(1, 10, null, 3, "Trắng", "40", true), List.of())).isNull();
    }

    @Test
    @DisplayName("lựa chọn bộ lọc: size theo số (39 < 40 < 41.5), chữ theo tiếng Việt, bỏ trùng")
    void sapXep() {
        assertThat(CuaHangService.sapXepGiaTri(List.of("41.5", "39", "40", "39"))).containsExactly("39", "40", "41.5");
        assertThat(CuaHangService.sapXepGiaTri(List.of("Xanh", "Đen", "Be", "Trắng"))).containsExactly("Be", "Đen", "Trắng", "Xanh");
    }

    @Test
    @DisplayName("UC-AD-81: gợi ý thương hiệu / loại giày — khớp mọi từ, không dấu; bắt đầu bằng từ khóa trước; tối đa 3")
    void goiYNhom() {
        List<com.vn.test.bshoes.repository.CuaHangReader.DongNhom> ds = List.of(
                new com.vn.test.bshoes.repository.CuaHangReader.DongNhom(null, "Li-Ning", 20),
                new com.vn.test.bshoes.repository.CuaHangReader.DongNhom(null, "Biti's", 9),
                new com.vn.test.bshoes.repository.CuaHangReader.DongNhom(null, "Nike", 12),
                new com.vn.test.bshoes.repository.CuaHangReader.DongNhom(6, "Tennis & Pickleball", 25),
                new com.vn.test.bshoes.repository.CuaHangReader.DongNhom(7, "Giày bóng đá", 3));
        assertThat(CuaHangService.nhomKhop(ds, CuaHangService.tachTu("biti")))
                .extracting(com.vn.test.bshoes.dto.CuaHangDto.GoiYNhom::ten).containsExactly("Biti's");
        assertThat(CuaHangService.nhomKhop(ds, CuaHangService.tachTu("bong da")))
                .extracting(com.vn.test.bshoes.dto.CuaHangDto.GoiYNhom::id).containsExactly(7);
        assertThat(CuaHangService.nhomKhop(ds, CuaHangService.tachTu("pickle"))).hasSize(1);
        // "n" khớp Li-Ning, Nike, Tennis & Pickleball, Giày bóng đá → Nike bắt đầu bằng "n" nên đứng đầu, tối đa 3
        assertThat(CuaHangService.nhomKhop(ds, CuaHangService.tachTu("n")))
                .hasSizeLessThanOrEqualTo(CuaHangService.GOI_Y_NHOM_TOI_DA)
                .extracting(com.vn.test.bshoes.dto.CuaHangDto.GoiYNhom::ten).startsWith("Nike");
        assertThat(CuaHangService.nhomKhop(ds, CuaHangService.tachTu("xyz"))).isEmpty();
    }
}
