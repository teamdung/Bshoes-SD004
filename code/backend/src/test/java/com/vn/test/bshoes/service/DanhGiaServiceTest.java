package com.vn.test.bshoes.service;

import com.vn.test.bshoes.controller.DanhGiaController;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** UC-AD-44: các quy tắc thuần của đánh giá sản phẩm. */
class DanhGiaServiceTest {

    private static final String ANH = "/api/uploads/dg-123e4567-e89b-12d3-a456-426614174000.jpg";

    private static DanhGiaService.DanhGiaHien dg(int sao, boolean coAnh) {
        return new DanhGiaService.DanhGiaHien(1, "A***n", sao, "x", coAnh ? List.of(ANH) : List.of(), "", null, null, null);
    }

    @Test
    @DisplayName("Tóm tắt: trung bình 1 chữ số thập phân, phân bố 5→1 sao, lọc theo sao / có ảnh")
    void tomTat() {
        List<DanhGiaService.DanhGiaHien> ds = List.of(dg(5, true), dg(4, false), dg(4, true), dg(1, false));
        DanhGiaService.TomTat t = DanhGiaService.tomTat(ds, null, false);
        assertThat(t.trungBinh()).isEqualByComparingTo("3.5");
        assertThat(t.soLuot()).isEqualTo(4);
        assertThat(t.phanBo()).containsExactly(java.util.Map.entry(5, 1), java.util.Map.entry(4, 2),
                java.util.Map.entry(3, 0), java.util.Map.entry(2, 0), java.util.Map.entry(1, 1));
        assertThat(t.soCoAnh()).isEqualTo(2);
        assertThat(DanhGiaService.tomTat(ds, 4, false).ds()).hasSize(2);
        assertThat(DanhGiaService.tomTat(ds, 4, true).ds()).hasSize(1);
        // lọc không đổi điểm trung bình / số lượt
        assertThat(DanhGiaService.tomTat(ds, 1, false).trungBinh()).isEqualByComparingTo("3.5");
        assertThat(DanhGiaService.tomTat(List.of(), null, false).trungBinh()).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("Số sao 1–5, nhận xét tối đa 1000 ký tự")
    void saoVaNoiDung() {
        assertThat(DanhGiaService.kiemTraSao(5)).isEqualTo(5);
        assertThatThrownBy(() -> DanhGiaService.kiemTraSao(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> DanhGiaService.kiemTraSao(null)).isInstanceOf(IllegalArgumentException.class);
        assertThat(DanhGiaService.chuanNoiDung("  ")).isNull();
        assertThatThrownBy(() -> DanhGiaService.chuanNoiDung("a".repeat(1001))).hasMessageContaining("1000");
    }

    @Test
    @DisplayName("Ảnh: tối đa 5, chỉ nhận đường dẫn ảnh đánh giá đã tải lên")
    void anh() {
        assertThat(DanhGiaService.kiemTraAnh(List.of(ANH, ANH))).containsExactly(ANH);
        assertThatThrownBy(() -> DanhGiaService.kiemTraAnh(List.of("https://evil.example/x.jpg"))).hasMessageContaining("không hợp lệ");
        assertThatThrownBy(() -> DanhGiaService.kiemTraAnh(List.of("/api/uploads/abc.jpg"))).hasMessageContaining("không hợp lệ");
        List<String> sau = List.of(1, 2, 3, 4, 5, 6).stream()
                .map(i -> "/api/uploads/dg-123e4567-e89b-12d3-a456-42661417400" + i + ".png").toList();
        assertThatThrownBy(() -> DanhGiaService.kiemTraAnh(sau)).hasMessageContaining("Tối đa 5");
        assertThat(DanhGiaService.tachAnh(DanhGiaService.ghepAnh(List.of(ANH)))).containsExactly(ANH);
    }

    @Test
    @DisplayName("Tên khách hiện ở trang chi tiết được che bớt")
    void cheTen() {
        assertThat(DanhGiaService.cheTen("Nguyễn Văn An")).isEqualTo("N***n");
        assertThat(DanhGiaService.cheTen("A")).isEqualTo("A***");
        assertThat(DanhGiaService.cheTen(null)).isEqualTo("Khách hàng");
    }

    @Test
    @DisplayName("Kiểu ảnh xét theo chữ ký đầu tệp: JPG / PNG / WebP; tệp khác bị từ chối")
    void chuKyAnh() {
        assertThat(DanhGiaController.duoiAnh(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0})).isEqualTo(".jpg");
        assertThat(DanhGiaController.duoiAnh(new byte[]{(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10})).isEqualTo(".png");
        assertThat(DanhGiaController.duoiAnh("RIFF0000WEBPVP8 ".getBytes())).isEqualTo(".webp");
        assertThat(DanhGiaController.duoiAnh("<svg onload=alert(1)>".getBytes())).isNull();
        assertThat(DanhGiaController.duoiAnh(new byte[0])).isNull();
    }
}
