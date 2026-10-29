package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.ThongKeRoiDto;
import com.vn.test.bshoes.dto.ThongKeTongQuanDto;
import com.vn.test.bshoes.repository.ThongKeRepository;
import com.vn.test.bshoes.service.impl.ThongKeServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * UC-AD-22: CSDL mới cho gia_nhap = NULL. Dashboard phải nói rõ khi lợi nhuận chỉ là ước
 * tính, và ROI tính đúng trên các sản phẩm đã đủ giá nhập.
 */
class ThongKeRoiTest {

    private ThongKeRepository repo;
    private ThongKeServiceImpl service;

    @BeforeEach
    void setUp() {
        repo = mock(ThongKeRepository.class);
        service = new ThongKeServiceImpl(repo);
        List<Object[]> tq = new ArrayList<>();
        tq.add(new Object[]{new BigDecimal("16812000"), new BigDecimal("16812000"), 5, 3, 1, 0});
        when(repo.tongQuanRaw()).thenReturn(tq);
        when(repo.soSanPhamBan()).thenReturn(6L);
    }

    @Test
    @DisplayName("Còn hàng đã bán chưa có giá nhập: giaVonDayDu = false (lợi nhuận ước tính)")
    void thieuGiaNhapLaUocTinh() {
        when(repo.giaVonTong()).thenReturn(new BigDecimal("3828000"));
        when(repo.soDongThieuGiaNhap()).thenReturn(4L);

        ThongKeTongQuanDto dto = service.tongQuan();

        assertThat(dto.getGiaVonDayDu()).isFalse();
        assertThat(dto.getLoiNhuan()).isEqualByComparingTo("12984000");
    }

    @Test
    @DisplayName("UC-AD-65: doanh thu tổng / tháng trừ tiền đã hoàn qua phiếu trả hàng")
    void truTienHoan() {
        List<Object[]> hoan = new ArrayList<>();
        hoan.add(new Object[]{new BigDecimal("2790000"), new BigDecimal("1590000")});
        when(repo.tienHoanTra()).thenReturn(hoan);
        when(repo.giaVonTong()).thenReturn(BigDecimal.ZERO);

        ThongKeTongQuanDto dto = service.tongQuan();

        assertThat(dto.getDoanhThu()).isEqualByComparingTo("14022000");
        assertThat(dto.getDoanhThuThang()).isEqualByComparingTo("15222000");
        assertThat(dto.getLoiNhuan()).isEqualByComparingTo("14022000");
    }

    @Test
    @DisplayName("Mọi dòng đã bán đều có giá nhập: giaVonDayDu = true")
    void duGiaNhap() {
        when(repo.giaVonTong()).thenReturn(new BigDecimal("10000000"));
        when(repo.soDongThieuGiaNhap()).thenReturn(0L);

        assertThat(service.tongQuan().getGiaVonDayDu()).isTrue();
    }

    @Test
    @DisplayName("ROI % = (doanh thu − giá vốn) / giá vốn, làm tròn")
    void congThucRoi() {
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{"Nike Dunk Low Panda", new BigDecimal("5742000"), new BigDecimal("3828000")});
        when(repo.roiSanPham()).thenReturn(rows);

        List<ThongKeRoiDto> roi = service.roiSanPham();

        assertThat(roi).singleElement().satisfies(r -> assertThat(r.getRoi()).isEqualByComparingTo("50"));
    }
}
