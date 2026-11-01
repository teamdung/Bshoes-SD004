package com.vn.test.bshoes.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** UC-AD-57: chuẩn hóa dòng giỏ và kẹp số lượng theo tồn khi lưu giỏ trên server. */
class GioHangKhachServiceTest {

    private static GioHangKhachService.Dong d(Integer id, Integer sl) {
        return new GioHangKhachService.Dong(id, sl);
    }

    @Test
    @DisplayName("Gộp dòng trùng, bỏ dòng thiếu id / số lượng ≤ 0, kẹp 999")
    void chuanHoa() {
        Map<Integer, Integer> r = GioHangKhachService.chuanHoa(List.of(d(1, 2), d(2, 1), d(1, 3), d(null, 5), d(3, 0), d(4, -1), d(5, 5000)));
        assertThat(r).containsExactly(Map.entry(1, 5), Map.entry(2, 1), Map.entry(5, 999));
        assertThat(GioHangKhachService.chuanHoa(null)).isEmpty();
    }

    @Test
    @DisplayName("Quá 100 dòng bị từ chối")
    void toiDa() {
        List<GioHangKhachService.Dong> ds = new ArrayList<>();
        for (int i = 1; i <= 101; i++) ds.add(d(i, 1));
        assertThatThrownBy(() -> GioHangKhachService.chuanHoa(ds)).hasMessageContaining("tối đa 100");
    }

    @Test
    @DisplayName("Kẹp theo tồn: không vượt tồn khi còn hàng; hết hàng giữ nguyên để giỏ hiện \"Hết hàng\"")
    void kepTheoTon() {
        assertThat(GioHangKhachService.kepTheoTon(5, 3)).isEqualTo(3);
        assertThat(GioHangKhachService.kepTheoTon(2, 3)).isEqualTo(2);
        assertThat(GioHangKhachService.kepTheoTon(4, 0)).isEqualTo(4);
        assertThat(GioHangKhachService.kepTheoTon(1, null)).isEqualTo(1);
    }
}
