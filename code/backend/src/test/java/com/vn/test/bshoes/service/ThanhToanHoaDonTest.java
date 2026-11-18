package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.ThanhToanDong;
import com.vn.test.bshoes.dto.ThanhToanRequest;
import com.vn.test.bshoes.entity.HoaDon;
import com.vn.test.bshoes.entity.HoaDonChiTiet;
import com.vn.test.bshoes.entity.PhuongThucThanhToan;
import com.vn.test.bshoes.entity.ThanhToanHoaDon;
import com.vn.test.bshoes.repository.HoaDonChiTietRepository;
import com.vn.test.bshoes.repository.HoaDonRepository;
import com.vn.test.bshoes.repository.KhachHangRepository;
import com.vn.test.bshoes.repository.LichSuHoaDonRepository;
import com.vn.test.bshoes.repository.NhanVienRepository;
import com.vn.test.bshoes.repository.PhieuGiamGiaRepository;
import com.vn.test.bshoes.repository.PhuongThucThanhToanRepository;
import com.vn.test.bshoes.repository.SanPhamChiTietRepository;
import com.vn.test.bshoes.repository.ThanhToanHoaDonRepository;
import com.vn.test.bshoes.service.impl.HoaDonServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/**
 * UC-AD-09: thanh toán nhiều dòng thanh_toan_hoa_don. Mỗi phương thức là một dòng;
 * tong_tien_da_thanh_toan / tien_con_thieu đi theo; tien_con_thieu = 0 mới Hoàn thành.
 */
class ThanhToanHoaDonTest {

    private HoaDonRepository hoaDonRepo;
    private HoaDonChiTietRepository chiTietRepo;
    private ThanhToanHoaDonRepository ttRepo;
    private HoaDonServiceImpl service;
    private final List<ThanhToanHoaDon> daGhi = new ArrayList<>();

    @BeforeEach
    void setUp() {
        hoaDonRepo = mock(HoaDonRepository.class);
        chiTietRepo = mock(HoaDonChiTietRepository.class);
        ttRepo = mock(ThanhToanHoaDonRepository.class);
        PhuongThucThanhToanRepository ptRepo = mock(PhuongThucThanhToanRepository.class);
        service = new HoaDonServiceImpl(hoaDonRepo, chiTietRepo, mock(SanPhamChiTietRepository.class),
                mock(NhanVienRepository.class), mock(KhachHangRepository.class),
                mock(PhieuGiamGiaRepository.class), mock(LichSuHoaDonRepository.class), ttRepo, ptRepo, mock(GiaBanService.class));

        when(hoaDonRepo.save(any(HoaDon.class))).thenAnswer(i -> i.getArgument(0));
        when(ttRepo.save(any(ThanhToanHoaDon.class))).thenAnswer(i -> { daGhi.add(i.getArgument(0)); return i.getArgument(0); });
        when(ttRepo.findByHoaDon(anyInt())).thenAnswer(i -> new ArrayList<>(daGhi));
        for (String[] p : new String[][]{{"CASH", "Tiền mặt"}, {"BANK", "Chuyển khoản"}, {"CARD", "Thẻ ngân hàng"}}) {
            PhuongThucThanhToan pt = new PhuongThucThanhToan(null, p[0], p[1], true, false);
            when(ptRepo.findByMaPhuongThuc(p[0])).thenReturn(Optional.of(pt));
        }
    }

    /** Hóa đơn chờ ở quầy, một dòng hàng 500.000. */
    private HoaDon hoaDonCho(int id) {
        HoaDon h = new HoaDon();
        h.setId(id);
        h.setMaHoaDon("HD" + id);
        h.setTrangThai(CHO_XAC_NHAN);
        h.setLoaiHoaDon(POS);
        h.setTienGiamGia(BigDecimal.ZERO);
        HoaDonChiTiet line = new HoaDonChiTiet();
        line.setIdHoaDon(h);
        com.vn.test.bshoes.entity.SanPhamChiTiet v = new com.vn.test.bshoes.entity.SanPhamChiTiet();
        v.setId(100 + id);
        line.setIdSanPhamChiTiet(v);
        line.setSoLuong(1);
        line.setThanhTien(new BigDecimal("500000"));
        when(hoaDonRepo.findById(id)).thenReturn(Optional.of(h));
        when(chiTietRepo.findByHoaDon(id)).thenReturn(List.of(line));
        return h;
    }

    private static ThanhToanDong dong(String ma, long soTien) {
        return new ThanhToanDong(ma, BigDecimal.valueOf(soTien), null);
    }

    private static ThanhToanRequest req(boolean giaoHang, ThanhToanDong... dongs) {
        ThanhToanRequest r = new ThanhToanRequest();
        r.setGiaoHang(giaoHang);
        r.setThanhToans(List.of(dongs));
        return r;
    }

    @Test
    @DisplayName("Tiền mặt + chuyển khoản tạo 2 dòng thanh toán, hết nợ thì Hoàn thành")
    void ketHopTaoHaiDong() {
        HoaDon h = hoaDonCho(1);

        service.thanhToan(1, req(false, dong("CASH", 200_000), dong("BANK", 300_000)));

        assertThat(daGhi).hasSize(2);
        assertThat(daGhi).extracting(t -> t.getIdPhuongThucThanhToan().getMaPhuongThuc()).containsExactly("CASH", "BANK");
        assertThat(daGhi).allMatch(t -> t.getTrangThai() == ThanhToanHoaDon.THANH_CONG);
        assertThat(h.getTongTienDaThanhToan()).isEqualByComparingTo("500000");
        assertThat(h.getTienConThieu()).isEqualByComparingTo("0");
        assertThat(h.getTrangThai()).isEqualTo(HOAN_THANH);
    }

    @Test
    @DisplayName("Bán tại quầy trả thiếu thì không hoàn thành, không ghi dòng nào")
    void quayTraThieuBiTuChoi() {
        HoaDon h = hoaDonCho(2);

        assertThatThrownBy(() -> service.thanhToan(2, req(false, dong("CASH", 400_000))))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("còn thiếu");
        assertThat(daGhi).isEmpty();
        assertThat(h.getTrangThai()).isEqualTo(CHO_XAC_NHAN);
    }

    @Test
    @DisplayName("Tổng thanh toán vượt số phải trả bị từ chối (tiền thừa không ghi vào sổ)")
    void traDuBiTuChoi() {
        hoaDonCho(3);

        assertThatThrownBy(() -> service.thanhToan(3, req(false, dong("CASH", 600_000))))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(daGhi).isEmpty();
    }

    @Test
    @DisplayName("Đơn giao hàng trả trước một phần: còn thiếu thu COD khi giao, xong thì tien_con_thieu = 0")
    void giaoHangThuNotKhiGiao() {
        HoaDon h = hoaDonCho(4);

        service.thanhToan(4, req(true, dong("BANK", 100_000)));
        assertThat(h.getTrangThai()).isEqualTo(DA_XAC_NHAN);
        assertThat(h.getTienConThieu()).isEqualByComparingTo("400000");

        service.xuLy(4, null, null);
        service.dangGiao(4, null);
        service.daGiao(4, null);

        assertThat(h.getTrangThai()).isEqualTo(DA_GIAO);
        assertThat(h.getTienConThieu()).isEqualByComparingTo("0");
        assertThat(h.getTongTienDaThanhToan()).isEqualByComparingTo("500000");
        ThanhToanHoaDon cod = daGhi.get(1);
        assertThat(cod.getIdPhuongThucThanhToan().getMaPhuongThuc()).isEqualTo("CASH");
        assertThat(cod.getSoTien()).isEqualByComparingTo("400000");
    }

    @Test
    @DisplayName("Client cũ chỉ gửi nhãn 'Chuyển khoản': ghi 1 dòng BANK đủ tiền")
    void clientCuGuiNhan() {
        hoaDonCho(5);
        ThanhToanRequest r = new ThanhToanRequest();
        r.setPhuongThucThanhToan("Chuyển khoản");

        service.thanhToan(5, r);

        assertThat(daGhi).singleElement().satisfies(t -> {
            assertThat(t.getIdPhuongThucThanhToan().getMaPhuongThuc()).isEqualTo("BANK");
            assertThat(t.getSoTien()).isEqualByComparingTo("500000");
        });
    }

    @Test
    @DisplayName("Phương thức không có trong danh mục bị từ chối")
    void phuongThucLa() {
        hoaDonCho(6);

        assertThatThrownBy(() -> service.thanhToan(6, req(false, dong("MOMO", 500_000))))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("MOMO");
    }

    @Test
    @DisplayName("Trả hàng thì các dòng đã thu chuyển Hoàn tiền")
    void traHangHoanTien() {
        HoaDon h = hoaDonCho(7);
        service.thanhToan(7, req(false, dong("CASH", 500_000)));

        service.traHang(7, null);

        assertThat(h.getTrangThai()).isEqualTo(DA_HUY);
        assertThat(daGhi).allMatch(t -> t.getTrangThai() == ThanhToanHoaDon.HOAN_TIEN);
    }
}
