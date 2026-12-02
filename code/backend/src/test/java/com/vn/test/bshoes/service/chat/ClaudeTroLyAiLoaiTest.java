package com.vn.test.bshoes.service.chat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** #243: AI box chat nhận loại giày tiếng Việt (mô tả loại) trong từ khóa tìm sản phẩm. */
class ClaudeTroLyAiLoaiTest {

    static final List<ClaudeTroLyAi.LoaiGiay> LOAI = List.of(
            new ClaudeTroLyAi.LoaiGiay(1, "Sneaker", "Giày sneaker thời trang"),
            new ClaudeTroLyAi.LoaiGiay(2, "Running", "Giày chạy bộ"),
            new ClaudeTroLyAi.LoaiGiay(3, "Football", "Giày bóng đá"),
            new ClaudeTroLyAi.LoaiGiay(4, "Basketball", "Giày bóng rổ"));

    static ClaudeTroLyAi.KhopLoai k(String s) {
        return ClaudeTroLyAi.nhanLoai(s, LOAI);
    }

    @Test
    @DisplayName("Loại tiếng Việt theo mô tả, đảo thứ tự từ, không dấu, kèm thương hiệu")
    void nhanTheoMoTa() {
        assertThat(k("giày bóng đá")).isEqualTo(new ClaudeTroLyAi.KhopLoai(3, null));
        assertThat(k("đá bóng")).isEqualTo(new ClaudeTroLyAi.KhopLoai(3, null));
        assertThat(k("giay bong da")).isEqualTo(new ClaudeTroLyAi.KhopLoai(3, null));
        assertThat(k("Giày Adidas bóng đá")).isEqualTo(new ClaudeTroLyAi.KhopLoai(3, "adidas"));
        assertThat(k("giày chạy bộ")).isEqualTo(new ClaudeTroLyAi.KhopLoai(2, null));
        assertThat(k("bóng rổ")).isEqualTo(new ClaudeTroLyAi.KhopLoai(4, null));
    }

    @Test
    @DisplayName("Tên loại tiếng Anh vẫn nhận; không khớp loại → giữ từ khóa (bỏ chữ giày)")
    void khongKhop() {
        assertThat(k("football")).isEqualTo(new ClaudeTroLyAi.KhopLoai(3, null));
        assertThat(k("sneaker")).isEqualTo(new ClaudeTroLyAi.KhopLoai(1, null));
        assertThat(k("Air Force 1")).isEqualTo(new ClaudeTroLyAi.KhopLoai(null, "air force 1"));
        assertThat(k("giày Nike")).isEqualTo(new ClaudeTroLyAi.KhopLoai(null, "nike"));
        assertThat(k("giày da")).isEqualTo(new ClaudeTroLyAi.KhopLoai(null, "da"));   // "da" (da thật) không phải bóng đá
        assertThat(k(null)).isEqualTo(new ClaudeTroLyAi.KhopLoai(null, null));
    }
}
