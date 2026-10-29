package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.HoaDonDienTuDto;
import com.vn.test.bshoes.dto.LapHoaDonDienTuRequest;
import com.vn.test.bshoes.entity.HoaDon;
import com.vn.test.bshoes.entity.HoaDonChiTiet;
import com.vn.test.bshoes.entity.HoaDonDienTu;
import com.vn.test.bshoes.repository.HoaDonChiTietRepository;
import com.vn.test.bshoes.repository.HoaDonDienTuRepository;
import com.vn.test.bshoes.repository.HoaDonRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** UC-AD-67: hóa đơn điện tử mô phỏng — tách thuế, khớp hóa đơn gốc, trạng thái trả hàng. */
class HoaDonDienTuTest {

    private HoaDonDienTuRepository repo;
    private HoaDonRepository hoaDonRepo;
    private JdbcTemplate jdbc;
    private HoaDonDienTuService service;
    private HoaDon h;
    private final LapHoaDonDienTuRequest req = new LapHoaDonDienTuRequest(" Công ty TNHH ABC ", "0101234567", "1 Tràng Tiền, Hà Nội", "ketoan@abc.vn");

    @BeforeEach
    void setUp() {
        repo = mock(HoaDonDienTuRepository.class);
        hoaDonRepo = mock(HoaDonRepository.class);
        HoaDonChiTietRepository ctRepo = mock(HoaDonChiTietRepository.class);
        jdbc = mock(JdbcTemplate.class);
        service = new HoaDonDienTuService(repo, hoaDonRepo, ctRepo, jdbc,
                Clock.fixed(Instant.parse("2026-10-29T03:00:00Z"), ZoneOffset.UTC));

        h = new HoaDon();
        h.setId(5);
        h.setMaHoaDon("HD5");
        h.setTrangThai(HOAN_THANH);
        h.setTongTienBanDau(new BigDecimal("3180000"));
        h.setTienGiamGia(new BigDecimal("200000"));
        h.setPhiShip(new BigDecimal("20000"));
        h.setTongTienPhaiTra(new BigDecimal("3000000"));
        when(hoaDonRepo.findById(5)).thenReturn(Optional.of(h));
        when(repo.findByIdHoaDon(5)).thenReturn(Optional.empty());
        when(repo.soLonNhat("1C26TBS")).thenReturn(7);
        when(repo.save(any(HoaDonDienTu.class))).thenAnswer(i -> i.getArgument(0));

        HoaDonChiTiet c = new HoaDonChiTiet();
        c.setTenSanPham("Converse Chuck Taylor");
        c.setSku("CON-WHT-40");
        c.setSoLuong(2);
        c.setDonGia(new BigDecimal("1590000"));
        c.setThanhTien(new BigDecimal("3180000"));
        when(ctRepo.findByHoaDon(5)).thenReturn(List.of(c));
        when(jdbc.queryForObject(anyString(), eq(BigDecimal.class), any(Object[].class))).thenReturn(BigDecimal.ZERO);
        when(jdbc.queryForObject(anyString(), eq(Integer.class), any(Object[].class))).thenReturn(0);
    }

    @Test
    @DisplayName("Tách thuế từ giá đã gồm thuế: trước thuế + thuế = tổng, thuế làm tròn đồng")
    void tachThue() {
        BigDecimal[] a = HoaDonDienTuService.tachThue(new BigDecimal("1590000"), 10);
        assertThat(a[1]).isEqualByComparingTo("144545");
        assertThat(a[0]).isEqualByComparingTo("1445455");
        BigDecimal[] b = HoaDonDienTuService.tachThue(new BigDecimal("3000000"), 8);
        assertThat(b[0].add(b[1])).isEqualByComparingTo("3000000");
        assertThat(b[1]).isEqualByComparingTo("222222");
        assertThat(HoaDonDienTuService.tachThue(null, 10)[1]).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("Lập: số tiền khớp hóa đơn gốc (đã gồm giảm giá + phí ship), dòng hàng của hóa đơn gốc, ký hiệu / số tăng dần")
    void lap() {
        HoaDonDienTuDto d = service.lap(5, req, "NV001");

        assertThat(d.moPhong()).isTrue();
        assertThat(d.kyHieu()).isEqualTo("1C26TBS");
        assertThat(d.soHoaDon()).isEqualTo(8);
        assertThat(d.maTraCuu()).hasSize(10).matches("[A-Z2-9]+");
        assertThat(d.tenDonVi()).isEqualTo("Công ty TNHH ABC");
        assertThat(d.tongThanhToan()).isEqualByComparingTo("3000000");
        assertThat(d.tienTruocThue().add(d.tienThue())).isEqualByComparingTo(d.tongThanhToan());
        assertThat(d.tienThue()).isEqualByComparingTo("272727");
        assertThat(d.thueSuat()).isEqualTo(10);
        assertThat(d.tongTienHang().subtract(d.tienGiamGia()).add(d.phiShip())).isEqualByComparingTo(d.tongThanhToan());
        assertThat(d.dong()).singleElement().satisfies(l -> {
            assertThat(l.tenHang()).isEqualTo("Converse Chuck Taylor");
            assertThat(l.soLuong()).isEqualTo(2);
            assertThat(l.thanhTien()).isEqualByComparingTo("3180000");
        });
        assertThat(d.khopHoaDonGoc()).isTrue();
        assertThat(d.trangThai()).isEqualTo("Hợp lệ");
        assertThat(d.trangThaiEmail()).startsWith("Chưa gửi");
    }

    @Test
    @DisplayName("Chỉ hóa đơn Hoàn thành, mỗi hóa đơn một lần; thông tin người mua phải hợp lệ")
    void chan() {
        h.setTrangThai(DA_XAC_NHAN);
        assertThatThrownBy(() -> service.lap(5, req, "NV001")).isInstanceOf(IllegalStateException.class).hasMessageContaining("Hoàn thành");
        h.setTrangThai(HOAN_THANH);
        when(repo.findByIdHoaDon(5)).thenReturn(Optional.of(new HoaDonDienTu()));
        assertThatThrownBy(() -> service.lap(5, req, "NV001")).isInstanceOf(IllegalStateException.class).hasMessageContaining("đã có");
        when(repo.findByIdHoaDon(5)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.lap(5, new LapHoaDonDienTuRequest("ABC", "12345", "HN", "a@b.vn"), "x"))
                .hasMessageContaining("Mã số thuế");
        assertThatThrownBy(() -> service.lap(5, new LapHoaDonDienTuRequest("ABC", "0101234567", "HN", "khong-hop-le"), "x"))
                .hasMessageContaining("Email");
        assertThatThrownBy(() -> service.lap(5, new LapHoaDonDienTuRequest(" ", "0101234567", "HN", "a@b.vn"), "x"))
                .hasMessageContaining("tên đơn vị");
        assertThat(service.lap(5, new LapHoaDonDienTuRequest("ABC", "0101234567-001", "HN", "a@b.vn"), "x").maSoThue())
                .isEqualTo("0101234567-001");
        verify(repo, times(1)).save(any());
    }

    @Test
    @DisplayName("Hóa đơn gốc đã trả hàng: ghi rõ trả toàn bộ / một phần kèm tiền đã hoàn")
    void trangThaiTraHang() {
        assertThat(HoaDonDienTuService.trangThai(HOAN_THANH, BigDecimal.ZERO, 0)).isEqualTo("Hợp lệ");
        assertThat(HoaDonDienTuService.trangThai(HOAN_THANH, new BigDecimal("1590000"), 1)).isEqualTo("Đã trả hàng một phần — đã hoàn 1.590.000 ₫");
        assertThat(HoaDonDienTuService.trangThai(DA_HUY, BigDecimal.ZERO, 0)).startsWith("Hóa đơn gốc đã trả hàng toàn bộ");

        HoaDonDienTu e = new HoaDonDienTu();
        e.setIdHoaDon(5);
        e.setMaTraCuu("ABCDEFGH23");
        e.setKyHieu("1C26TBS");
        e.setSoHoaDon(1);
        e.setTongThanhToan(new BigDecimal("3000000"));
        e.setTienTruocThue(new BigDecimal("2727273"));
        e.setTienThue(new BigDecimal("272727"));
        e.setThueSuat(10);
        e.setNgayLap(Instant.now());
        when(repo.findByMaTraCuu("ABCDEFGH23")).thenReturn(Optional.of(e));
        h.setTrangThai(DA_HUY);
        HoaDonDienTuDto d = service.traCuu(" abcdefgh23 ");
        assertThat(d.trangThai()).startsWith("Hóa đơn gốc đã trả hàng toàn bộ");
        assertThatThrownBy(() -> service.traCuu("KHONGCO")).isInstanceOf(IllegalArgumentException.class);
    }
}
