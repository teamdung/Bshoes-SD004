package com.vn.test.bshoes.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** #159 UC-AD-13: tài khoản nhân viên tự sinh từ họ tên (Nguyễn Đình Dũng → dungnd01) + mật khẩu ngẫu nhiên. */
class TaiKhoanNhanVienTest {

    @Test
    @DisplayName("gốc = tên + chữ cái đầu của họ và tên đệm, bỏ dấu, chữ thường")
    void goc() {
        assertThat(TaiKhoanNhanVien.goc("Nguyễn Đình Dũng")).isEqualTo("dungnd");
        assertThat(TaiKhoanNhanVien.goc("  trần   thị   ngọc  ")).isEqualTo("ngoctt");
        assertThat(TaiKhoanNhanVien.goc("Trịnh Minh Hiếu")).isEqualTo("hieutm");
        assertThat(TaiKhoanNhanVien.goc("Lê Na")).isEqualTo("nal");
        assertThat(TaiKhoanNhanVien.goc("Đức")).isEqualTo("duc");
        assertThat(TaiKhoanNhanVien.goc("Nguyễn Văn Ánh Dương")).isEqualTo("duongnva");
    }

    @Test
    @DisplayName("số thứ tự 2 chữ số theo gốc: chưa có → 01; có 01, 02 → 03; lấy số lớn nhất + 1")
    void tiepTheo() {
        assertThat(TaiKhoanNhanVien.tiepTheo("dungnd", List.of())).isEqualTo("dungnd01");
        assertThat(TaiKhoanNhanVien.tiepTheo("dungnd", List.of("dungnd01"))).isEqualTo("dungnd02");
        assertThat(TaiKhoanNhanVien.tiepTheo("dungnd", List.of("dungnd01", "dungnd03"))).isEqualTo("dungnd04");
        assertThat(TaiKhoanNhanVien.tiepTheo("dungnd", List.of("dungnd09"))).isEqualTo("dungnd10");
        assertThat(TaiKhoanNhanVien.tiepTheo("dungnd", List.of("dungnd99"))).isEqualTo("dungnd100");
    }

    @Test
    @DisplayName("tài khoản cũ không theo dạng gốc+số (dung, dungndx, dungnd01a) không ảnh hưởng số thứ tự")
    void boQuaTaiKhoanCu() {
        assertThat(TaiKhoanNhanVien.tiepTheo("dungnd", List.of("dung", "dungndx", "dungnd01a", "DUNGND05")))
                .isEqualTo("dungnd06");
    }

    @Test
    @DisplayName("mật khẩu ngẫu nhiên: 10 ký tự, có chữ hoa, chữ thường, số; không lặp lại")
    void matKhau() {
        Set<String> da = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            String mk = TaiKhoanNhanVien.matKhau();
            assertThat(mk).hasSize(10).matches(".*[A-Z].*").matches(".*[a-z].*").matches(".*[2-9].*")
                    .doesNotContainPattern("[0O1lI]");
            da.add(mk);
        }
        assertThat(da).hasSize(200);
    }
}
