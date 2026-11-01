package com.vn.test.bshoes.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** UC-AD-56: chuẩn hóa danh sách yêu thích gửi lên khi gộp. */
class YeuThichServiceTest {

    @Test
    @DisplayName("Bỏ null / id ≤ 0 / trùng, giữ thứ tự")
    void chuanHoa() {
        assertThat(YeuThichService.chuanHoa(Arrays.asList(3, null, 1, 3, 0, -2, 2))).containsExactly(3, 1, 2);
        assertThat(YeuThichService.chuanHoa(null)).isEmpty();
    }

    @Test
    @DisplayName("Tối đa 200 sản phẩm")
    void toiDa() {
        List<Integer> ds = new ArrayList<>();
        for (int i = 1; i <= 250; i++) ds.add(i);
        assertThat(YeuThichService.chuanHoa(ds)).hasSize(200).startsWith(1).endsWith(200);
    }
}
