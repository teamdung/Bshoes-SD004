package com.vn.test.bshoes.service.chat;

import com.vn.test.bshoes.dto.CuaHangDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** #245: thẻ sản phẩm chỉ nhận id AI đã tìm thấy trong lượt — không bịa được sản phẩm; bỏ trùng; tối đa 4. */
class ClaudeThuGiayAiTest {

    static CuaHangDto.TheMau mau(int id, int giam) {
        return new CuaHangDto.TheMau(id, "SP" + id, "Mẫu " + id, "Nike", 1, "Sneaker", "/a" + id + ".jpg",
                new BigDecimal("900000"), new BigDecimal("900000"), new BigDecimal("1000000"), false, giam, giam, null,
                true, false, null, 0, List.of(), List.of(), null, 0);
    }

    @Test
    @DisplayName("Chỉ id đã tìm, bỏ trùng, tối đa 4; giá gốc chỉ khi đang giảm")
    void hienThe() {
        Map<Integer, CuaHangDto.TheMau> daTim = new LinkedHashMap<>();
        for (int i = 1; i <= 6; i++) daTim.put(i, mau(i, i == 2 ? 10 : 0));
        List<ThuGiayAi.TheSanPham> the = new ArrayList<>();
        String kq = ClaudeThuGiayAi.hienThe(List.of(2, 99, 2, 1, 3, 4, 5), daTim, the);
        assertThat(the).extracting(ThuGiayAi.TheSanPham::id).containsExactly(2, 1, 3, 4);
        assertThat(the.get(0).giaGoc()).isEqualByComparingTo("1000000");
        assertThat(the.get(1).giaGoc()).isNull();
        assertThat(kq).contains("99");
    }

    @Test
    @DisplayName("AI quên gắn thẻ: lấy mẫu đã tìm được nhắc tên trong câu trả lời, theo thứ tự nhắc; bỏ Markdown")
    void theTheoTen() {
        Map<Integer, CuaHangDto.TheMau> daTim = new LinkedHashMap<>();
        for (int i = 1; i <= 3; i++) daTim.put(i, mau(i, 0));
        List<ThuGiayAi.TheSanPham> the = new ArrayList<>();
        ClaudeThuGiayAi.theTheoTen("Bạn thử **Mẫu 3** hoặc mẫu 1 nhé, Mẫu 9 thì không có.", daTim, the);
        assertThat(the).extracting(ThuGiayAi.TheSanPham::id).containsExactly(3, 1);
        assertThat(ClaudeThuGiayAi.boMarkdown("## Gợi ý\n- **Nike** hợp")).isEqualTo("Gợi ý\n- Nike hợp");
    }
}
