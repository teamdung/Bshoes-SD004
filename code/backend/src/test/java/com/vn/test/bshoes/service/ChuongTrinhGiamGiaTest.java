package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.ChuongTrinhGiamGiaDto;
import com.vn.test.bshoes.dto.ThanhToanRequest;
import com.vn.test.bshoes.entity.ChuongTrinhGiamGia;
import com.vn.test.bshoes.entity.ChuongTrinhGiamGiaSpct;
import com.vn.test.bshoes.entity.HoaDon;
import com.vn.test.bshoes.entity.HoaDonChiTiet;
import com.vn.test.bshoes.entity.PhuongThucThanhToan;
import com.vn.test.bshoes.entity.SanPham;
import com.vn.test.bshoes.entity.SanPhamChiTiet;
import com.vn.test.bshoes.repository.*;
import com.vn.test.bshoes.service.impl.HoaDonServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/** UC-AD-25: chương trình giảm giá theo sản phẩm. */
class ChuongTrinhGiamGiaTest {

    private static BigDecimal bd(long v) { return BigDecimal.valueOf(v); }

    @Nested
    @DisplayName("Luật thuần")
    class Rules {
        @Test
        @DisplayName("Giá sau giảm khớp dữ liệu mẫu sqlBshoes.sql")
        void khopDuLieuMau() {
            assertThat(ChuongTrinhRules.giaSauGiam(0, bd(10), bd(500_000), bd(2_890_000))).isEqualByComparingTo("2601000");
            assertThat(ChuongTrinhRules.giaSauGiam(0, bd(15), bd(600_000), bd(2_790_000))).isEqualByComparingTo("2371500");
            assertThat(ChuongTrinhRules.giaSauGiam(1, bd(300_000), null, bd(3_890_000))).isEqualByComparingTo("3590000");
        }

        @Test
        @DisplayName("Có trần giảm tối đa; giảm tiền không làm giá âm")
        void tranVaKhongAm() {
            assertThat(ChuongTrinhRules.giaSauGiam(0, bd(50), bd(200_000), bd(1_000_000))).isEqualByComparingTo("800000");
            assertThat(ChuongTrinhRules.giaSauGiam(1, bd(500_000), null, bd(300_000))).isEqualByComparingTo("0");
        }

        @Test
        @DisplayName("Còn suất: NULL = không giới hạn, tính cả biên")
        void conSuat() {
            assertThat(ChuongTrinhRules.conSuat(null, 999, 5)).isTrue();
            assertThat(ChuongTrinhRules.conSuat(20, 18, 2)).isTrue();
            assertThat(ChuongTrinhRules.conSuat(20, 19, 2)).isFalse();
        }

        @Test
        @DisplayName("Hiệu lực theo bật/xóa và khung thời gian")
        void hieuLuc() {
            Instant now = Instant.now();
            Instant a = now.minus(1, ChronoUnit.DAYS), b = now.plus(1, ChronoUnit.DAYS);
            assertThat(ChuongTrinhRules.conHieuLuc(true, false, a, b, now)).isTrue();
            assertThat(ChuongTrinhRules.conHieuLuc(false, false, a, b, now)).isFalse();
            assertThat(ChuongTrinhRules.conHieuLuc(true, true, a, b, now)).isFalse();
            assertThat(ChuongTrinhRules.conHieuLuc(true, false, b, b.plusSeconds(60), now)).isFalse();
        }

        @Test
        @DisplayName("Kiểm tra dữ liệu tạo chương trình")
        void kiemTra() {
            Instant a = Instant.now(), b = a.plusSeconds(3600);
            assertThat(ChuongTrinhRules.kiemTra("CT1", "Sale", 0, bd(10), a, b)).isNull();
            assertThat(ChuongTrinhRules.kiemTra("CT1", "Sale", 0, bd(120), a, b)).contains("100");
            assertThat(ChuongTrinhRules.kiemTra("CT1", "Sale", 1, bd(0), a, b)).contains("lớn hơn 0");
            assertThat(ChuongTrinhRules.kiemTra("CT1", "Sale", 1, bd(10), b, a)).contains("kết thúc");
        }
    }

    @Nested
    @DisplayName("Bán hàng dùng giá sau giảm")
    class BanHang {
        private GiaBanService gia;
        private HoaDonServiceImpl service;
        private HoaDonRepository hoaDonRepo;
        private HoaDonChiTietRepository chiTietRepo;
        private final List<HoaDonChiTiet> dong = new ArrayList<>();
        private HoaDon h;

        @BeforeEach
        void setUp() {
            hoaDonRepo = mock(HoaDonRepository.class);
            chiTietRepo = mock(HoaDonChiTietRepository.class);
            SanPhamChiTietRepository spctRepo = mock(SanPhamChiTietRepository.class);
            PhuongThucThanhToanRepository ptRepo = mock(PhuongThucThanhToanRepository.class);
            gia = mock(GiaBanService.class);
            service = new HoaDonServiceImpl(hoaDonRepo, chiTietRepo, spctRepo, mock(NhanVienRepository.class),
                    mock(KhachHangRepository.class), mock(PhieuGiamGiaRepository.class), mock(LichSuHoaDonRepository.class),
                    mock(ThanhToanHoaDonRepository.class), ptRepo, gia);

            h = new HoaDon();
            h.setId(1);
            h.setMaHoaDon("HD1");
            h.setTrangThai(CHO_XAC_NHAN);
            h.setLoaiHoaDon(POS);
            h.setTienGiamGia(BigDecimal.ZERO);
            when(hoaDonRepo.findById(1)).thenReturn(Optional.of(h));
            when(hoaDonRepo.save(any(HoaDon.class))).thenAnswer(i -> i.getArgument(0));
            when(chiTietRepo.save(any(HoaDonChiTiet.class))).thenAnswer(i -> {
                HoaDonChiTiet l = i.getArgument(0);
                if (!dong.contains(l)) dong.add(l);
                return l;
            });
            when(chiTietRepo.findByHoaDon(anyInt())).thenAnswer(i -> new ArrayList<>(dong));
            when(ptRepo.findByMaPhuongThuc("CASH")).thenReturn(Optional.of(new PhuongThucThanhToan(1, "CASH", "Tiền mặt", true, false)));

            SanPham sp = new SanPham();
            sp.setTenSanPham("Nike Dunk Low Panda");
            SanPhamChiTiet v = new SanPhamChiTiet();
            v.setId(5);
            v.setIdSanPham(sp);
            v.setMaSanPhamChiTiet("DUNK-41");
            v.setDonGia(bd(3_190_000));
            when(spctRepo.findById(5)).thenReturn(Optional.of(v));
            when(spctRepo.decrementStock(anyInt(), anyInt())).thenReturn(1);
        }

        private void them(int sl) {
            AddItemRequest r = new AddItemRequest();
            r.setIdSanPhamChiTiet(5);
            r.setSoLuong(sl);
            service.addItem(1, r);
        }

        @Test
        @DisplayName("Có chương trình còn suất: dòng hàng lấy giá sau giảm, ghi tiền giảm")
        void giaSauGiam() {
            when(gia.giaChoBan(5, 2)).thenReturn(new GiaBanService.GiaApDung(4, "CTGG001", "Giảm 10%", bd(3_190_000), bd(2_871_000)));

            them(2);

            HoaDonChiTiet l = dong.get(0);
            assertThat(l.getDonGia()).isEqualByComparingTo("2871000");
            assertThat(l.getTienGiam()).isEqualByComparingTo("638000");
            assertThat(l.getThanhTien()).isEqualByComparingTo("5742000");
        }

        @Test
        @DisplayName("Không có chương trình: giá thường")
        void giaThuong() {
            them(1);
            assertThat(dong.get(0).getDonGia()).isEqualByComparingTo("3190000");
            assertThat(dong.get(0).getTienGiam()).isEqualByComparingTo("0");
        }

        @Test
        @DisplayName("Tăng số lượng: tiền giảm theo đơn vị giữ nguyên")
        void tangSoLuong() {
            when(gia.giaChoBan(5, 1)).thenReturn(new GiaBanService.GiaApDung(4, "CTGG001", "Giảm 10%", bd(3_190_000), bd(2_871_000)));
            them(1);
            when(chiTietRepo.findByHoaDonAndVariant(1, 5)).thenReturn(dong.get(0));
            them(2);

            assertThat(dong.get(0).getSoLuong()).isEqualTo(3);
            assertThat(dong.get(0).getTienGiam()).isEqualByComparingTo("957000");
        }

        @Test
        @DisplayName("Thanh toán tại quầy trừ suất; hết suất thì không hoàn thành")
        void thanhToanTruSuat() {
            when(gia.giaChoBan(5, 2)).thenReturn(new GiaBanService.GiaApDung(4, "CTGG001", "Giảm 10%", bd(3_190_000), bd(2_871_000)));
            them(2);

            service.thanhToan(1, new ThanhToanRequest());
            verify(gia).giuSuat(5, bd(2_871_000), 2);
            assertThat(h.getTrangThai()).isEqualTo(HOAN_THANH);
        }

        @Test
        @DisplayName("Hết suất lúc chốt: báo lỗi, hóa đơn vẫn chờ")
        void hetSuat() {
            when(gia.giaChoBan(5, 2)).thenReturn(new GiaBanService.GiaApDung(4, "CTGG001", "Giảm 10%", bd(3_190_000), bd(2_871_000)));
            them(2);
            doThrow(new IllegalStateException("hết suất")).when(gia).giuSuat(anyInt(), any(), anyInt());

            assertThatThrownBy(() -> service.thanhToan(1, new ThanhToanRequest())).isInstanceOf(IllegalStateException.class);
            assertThat(h.getTrangThai()).isEqualTo(CHO_XAC_NHAN);
        }

        @Test
        @DisplayName("Hủy giỏ tạm ở quầy không trả suất (chưa giữ); trả hàng hóa đơn đã bán thì trả suất")
        void traSuat() {
            when(gia.giaChoBan(5, 1)).thenReturn(new GiaBanService.GiaApDung(4, "CTGG001", "Giảm 10%", bd(3_190_000), bd(2_871_000)));
            them(1);
            HoaDonChiTiet l = dong.get(0);
            service.huy(1, null);
            verify(gia, never()).traSuat(anyInt(), any(), anyInt());

            h.setTrangThai(HOAN_THANH);
            dong.clear();
            dong.add(l);
            service.traHang(1, null);
            verify(gia).traSuat(5, bd(2_871_000), 1);
        }
    }

    @Nested
    @DisplayName("Quản lý chương trình (M-14)")
    class QuanLy {
        private ChuongTrinhGiamGiaRepository repo;
        private ChuongTrinhGiamGiaSpctRepository spctRepo;
        private ChuongTrinhGiamGiaService service;
        private final List<ChuongTrinhGiamGiaSpct> links = new ArrayList<>();
        private ChuongTrinhGiamGia c;

        @BeforeEach
        void setUp() {
            repo = mock(ChuongTrinhGiamGiaRepository.class);
            spctRepo = mock(ChuongTrinhGiamGiaSpctRepository.class);
            SanPhamChiTietRepository spct = mock(SanPhamChiTietRepository.class);
            service = new ChuongTrinhGiamGiaService(repo, spctRepo, spct);
            c = new ChuongTrinhGiamGia();
            c.setId(9);
            c.setMaChuongTrinh("CT9");
            c.setTenChuongTrinh("Sale");
            c.setLoaiGiamGia(0);
            c.setGiaTriGiam(bd(10));
            c.setTrangThai(true);
            c.setTrangThaiXoa(false);
            c.setThoiGianBatDau(Instant.now().minus(1, ChronoUnit.DAYS));
            c.setThoiGianKetThuc(Instant.now().plus(1, ChronoUnit.DAYS));
            when(repo.findById(9)).thenReturn(Optional.of(c));
            when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
            when(spctRepo.findByChuongTrinh(9)).thenAnswer(i -> new ArrayList<>(links));
            when(spctRepo.save(any())).thenAnswer(i -> { ChuongTrinhGiamGiaSpct l = i.getArgument(0); if (!links.contains(l)) links.add(l); return l; });
            SanPhamChiTiet v = new SanPhamChiTiet();
            v.setId(5);
            v.setDonGia(bd(1_000_000));
            when(spct.findById(5)).thenReturn(Optional.of(v));
        }

        @Test
        @DisplayName("Gán biến thể: chụp giá gốc, tính giá sau giảm, giới hạn suất")
        void ganBienThe() {
            ChuongTrinhGiamGiaDto d = service.ganBienThe(9, 5, 20);

            assertThat(links).singleElement().satisfies(l -> {
                assertThat(l.getGiaGoc()).isEqualByComparingTo("1000000");
                assertThat(l.getGiaSauGiam()).isEqualByComparingTo("900000");
                assertThat(l.getGioiHanSoLuong()).isEqualTo(20);
                assertThat(l.getSoLuongDaBan()).isZero();
            });
            assertThat(d.getDangHieuLuc()).isTrue();
        }

        @Test
        @DisplayName("Sửa mức giảm thì tính lại giá sau giảm của biến thể đã gán")
        void suaTinhLai() {
            service.ganBienThe(9, 5, null);
            ChuongTrinhGiamGiaDto in = new ChuongTrinhGiamGiaDto();
            in.setMa("CT9");
            in.setTen("Sale lớn");
            in.setLoai(0);
            in.setGiaTri(bd(25));
            in.setBatDau(c.getThoiGianBatDau().toString());
            in.setKetThuc(c.getThoiGianKetThuc().toString());

            service.update(9, in, "Ngọc");

            assertThat(links.get(0).getGiaSauGiam()).isEqualByComparingTo("750000");
        }

        @Test
        @DisplayName("Trùng mã chương trình bị từ chối")
        void trungMa() {
            when(repo.existsByMaChuongTrinh("CT1")).thenReturn(true);
            ChuongTrinhGiamGiaDto in = new ChuongTrinhGiamGiaDto();
            in.setMa("ct1");
            in.setTen("x");
            in.setLoai(1);
            in.setGiaTri(bd(1000));
            in.setBatDau("2026-10-01T08:00");
            in.setKetThuc("2026-10-31T22:00");

            assertThatThrownBy(() -> service.create(in, "Ngọc")).hasMessageContaining("đã tồn tại");
        }

        @Test
        @DisplayName("Nhận cả giờ từ ô datetime-local (giờ Việt Nam)")
        void thoiGianLocal() {
            assertThat(ChuongTrinhGiamGiaService.thoiGian("2026-10-01T08:00")).isEqualTo(Instant.parse("2026-10-01T01:00:00Z"));
            assertThat(ChuongTrinhGiamGiaService.thoiGian("2026-10-01T01:00:00Z")).isEqualTo(Instant.parse("2026-10-01T01:00:00Z"));
        }
    }
}
