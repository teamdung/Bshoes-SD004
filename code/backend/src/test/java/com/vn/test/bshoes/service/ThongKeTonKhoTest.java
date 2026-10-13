package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.ThongKeTonKhoDto;
import com.vn.test.bshoes.repository.ThongKeRepository;
import com.vn.test.bshoes.service.impl.ThongKeServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** UC-AD-23: báo cáo tồn kho — giá trị tồn và cảnh báo sắp hết theo ngưỡng. */
class ThongKeTonKhoTest {

    private List<ThongKeTonKhoDto> chay(int nguong) {
        ThongKeRepository repo = mock(ThongKeRepository.class);
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{15, "AJ1-BLK-41", "Nike Air Jordan 1", "Đen", "41", 3, 2, new BigDecimal("4290000")});
        rows.add(new Object[]{16, "AJ1-BLK-42", "Nike Air Jordan 1", "Đen", "42", 5, 0, new BigDecimal("4290000")});
        rows.add(new Object[]{7, "DUNK-42", "Nike Dunk Low Panda", "Đen", "42", 10, null, new BigDecimal("3190000")});
        when(repo.tonKho()).thenReturn(rows);
        return new ThongKeServiceImpl(repo).tonKho(nguong);
    }

    @Test
    @DisplayName("Tồn <= ngưỡng là sắp hết (ngưỡng tính cả biên)")
    void canhBaoTheoNguong() {
        List<ThongKeTonKhoDto> r = chay(5);
        assertThat(r).extracting(ThongKeTonKhoDto::getSapHet).containsExactly(true, true, false);
        assertThat(chay(3)).extracting(ThongKeTonKhoDto::getSapHet).containsExactly(true, false, false);
    }

    @Test
    @DisplayName("Giá trị tồn = tồn × đơn giá; chưa bán thì đã bán 30 ngày = 0")
    void giaTriTon() {
        ThongKeTonKhoDto dunk = chay(5).get(2);
        assertThat(dunk.getGiaTriTon()).isEqualByComparingTo("31900000");
        assertThat(dunk.getDaBan30Ngay()).isZero();
    }
}
