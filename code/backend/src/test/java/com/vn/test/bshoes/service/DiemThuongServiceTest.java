package com.vn.test.bshoes.service;

import com.vn.test.bshoes.entity.HoaDon;
import com.vn.test.bshoes.entity.KhachHang;
import com.vn.test.bshoes.entity.LichSuDiem;
import com.vn.test.bshoes.repository.HoaDonRepository;
import com.vn.test.bshoes.repository.KhachHangRepository;
import com.vn.test.bshoes.repository.LichSuDiemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * UC-AD-60: "CSDL" giả trong bộ nhớ cho điểm của khách và lich_su_diem, để kiểm tra luật thật:
 * điểm không âm, không dùng quá số có, hủy / trả hàng hoàn điểm đã dùng và thu lại điểm đã cộng.
 */
class DiemThuongServiceTest {

    private final List<LichSuDiem> lichSu = new ArrayList<>();
    private int diem;                      // khach_hang.diem_tich_luy
    private BigDecimal chiTieu = BigDecimal.ZERO;
    private DiemThuongService service;
    private HoaDonRepository hoaDonRepo;
    private final KhachHang an = new KhachHang();

    @BeforeEach
    void setUp() {
        an.setId(1);
        KhachHangRepository khRepo = mock(KhachHangRepository.class);
        LichSuDiemRepository lsRepo = mock(LichSuDiemRepository.class);
        hoaDonRepo = mock(HoaDonRepository.class);
        when(khRepo.congDiem(eq(1), anyInt())).thenAnswer(i -> {
            int d = i.getArgument(1);
            if (diem + d < 0) return 0;      // giống điều kiện "diem_tich_luy + :soDiem >= 0" của câu UPDATE
            diem += d;
            return 1;
        });
        when(khRepo.diemHienCo(1)).thenAnswer(i -> diem);
        when(lsRepo.save(any(LichSuDiem.class))).thenAnswer(i -> { lichSu.add(i.getArgument(0)); return i.getArgument(0); });
        when(lsRepo.tongTheoDon(anyInt(), anyString())).thenAnswer(i -> lichSu.stream()
                .filter(l -> Objects.equals(l.getIdHoaDon().getId(), i.getArgument(0)) && l.getLoai().equals(i.getArgument(1)))
                .mapToLong(LichSuDiem::getSoDiem).sum());
        when(hoaDonRepo.tongChiTieuTu(eq(1), any(), anyInt())).thenAnswer(i -> chiTieu);
        Clock clock = Clock.fixed(Instant.parse("2026-10-30T00:00:00Z"), ZoneOffset.UTC);
        // 1% giá trị → điểm, 1 điểm = 1.000 ₫, dùng tối đa 50% tiền hàng
        service = new DiemThuongService(khRepo, lsRepo, hoaDonRepo, clock, 1, 1000, 50);
    }

    private HoaDon don(int id, String tongPhaiTra, String ship) {
        HoaDon h = new HoaDon();
        h.setId(id);
        h.setMaHoaDon("HD" + id);
        h.setIdKhachHang(an);
        h.setTongTienPhaiTra(new BigDecimal(tongPhaiTra));
        h.setPhiShip(new BigDecimal(ship));
        h.setTrangThai(CHO_XAC_NHAN);
        return h;
    }

    private void doi(HoaDon h, int moi) {
        int cu = h.getTrangThai();
        h.setTrangThai(moi);
        service.doiTrangThai(h, cu);
    }

    @Test
    @DisplayName("Đơn Hoàn thành cộng 1% tiền hàng (không tính ship); chỉ cộng một lần")
    void tichDiem() {
        HoaDon h = don(10, "2030000", "30000");      // 2.000.000 tiền hàng → 20 điểm
        doi(h, HOAN_THANH);
        assertThat(diem).isEqualTo(20);
        service.doiTrangThai(h, DANG_GIAO);           // gọi lại cũng không cộng thêm
        assertThat(diem).isEqualTo(20);
        assertThat(lichSu).extracting(LichSuDiem::getLoai).containsExactly(LichSuDiem.TICH);
    }

    @Test
    @DisplayName("Hạng Vàng (chi tiêu 12 tháng ≥ 15 triệu) tích gấp đôi")
    void hangVang() {
        chiTieu = new BigDecimal("16000000");
        doi(don(11, "1000000", "0"), HOAN_THANH);
        assertThat(diem).isEqualTo(20);               // 10 điểm × 2.0
        assertThat(DiemThuongService.Hang.theoChiTieu(new BigDecimal("4999999"))).isEqualTo(DiemThuongService.Hang.DONG);
        assertThat(DiemThuongService.Hang.theoChiTieu(new BigDecimal("5000000"))).isEqualTo(DiemThuongService.Hang.BAC);
    }

    @Test
    @DisplayName("Dùng điểm: không quá số đang có, không quá 50% tiền hàng, không âm")
    void dungDiem() {
        diem = 300;
        HoaDon h = don(12, "0", "0");
        assertThatThrownBy(() -> service.dungDiem(h, -5, new BigDecimal("1000000"))).hasMessageContaining("không hợp lệ");
        assertThatThrownBy(() -> service.dungDiem(h, 600, new BigDecimal("1000000"))).hasMessageContaining("tối đa 500 điểm");
        assertThatThrownBy(() -> service.dungDiem(h, 400, new BigDecimal("1000000"))).hasMessageContaining("đang có 300 điểm");
        assertThat(diem).isEqualTo(300);

        BigDecimal giam = service.dungDiem(h, 250, new BigDecimal("1000000"));
        assertThat(giam).isEqualByComparingTo("250000");
        assertThat(diem).isEqualTo(50);
        assertThat(h.getDiemSuDung()).isEqualTo(250);
        assertThat(h.getTienGiamDiem()).isEqualByComparingTo("250000");
    }

    @Test
    @DisplayName("Khách vãng lai không dùng được điểm")
    void vangLai() {
        HoaDon h = don(13, "0", "0");
        h.setIdKhachHang(null);
        assertThatThrownBy(() -> service.dungDiem(h, 10, new BigDecimal("1000000"))).hasMessageContaining("tài khoản");
    }

    @Test
    @DisplayName("Hủy đơn đã dùng điểm: trả lại đủ điểm đã dùng, chỉ một lần")
    void huyHoanDiemDaDung() {
        diem = 100;
        HoaDon h = don(14, "0", "0");
        service.dungDiem(h, 80, new BigDecimal("1000000"));
        assertThat(diem).isEqualTo(20);
        doi(h, DA_HUY);
        assertThat(diem).isEqualTo(100);
        service.doiTrangThai(h, HOAN_THANH);          // lặp lại sự kiện hủy cũng không trả thêm
        assertThat(diem).isEqualTo(100);
    }

    @Test
    @DisplayName("Trả hàng toàn bộ sau khi hoàn thành: thu lại điểm đã cộng; đã tiêu bớt thì không âm")
    void traHangThuLaiDiem() {
        HoaDon h = don(15, "3000000", "0");           // 30 điểm
        doi(h, HOAN_THANH);
        assertThat(diem).isEqualTo(30);
        diem = 10;                                    // khách đã tiêu 20 điểm ở đơn khác
        doi(h, DA_HUY);
        assertThat(diem).isZero();                    // chỉ thu được 10, không âm
        assertThat(lichSu.get(lichSu.size() - 1).getSoDiem()).isEqualTo(-10);
    }

    @Test
    @DisplayName("Hoàn tiền một phần (phiếu đổi trả): thu lại điểm theo tỉ lệ tiền hoàn")
    void hoanTienMotPhan() {
        HoaDon h = don(16, "4000000", "0");           // 40 điểm
        doi(h, HOAN_THANH);
        when(hoaDonRepo.findById(16)).thenReturn(Optional.of(h));
        service.hoanTienMotPhan(16, new BigDecimal("1000000"));   // hoàn 1/4 → thu 10 điểm
        assertThat(diem).isEqualTo(30);
        doi(h, DA_HUY);                               // sau đó trả nốt: thu 30 còn lại, không thu trùng
        assertThat(diem).isZero();
    }
}
