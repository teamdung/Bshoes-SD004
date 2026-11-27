package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.CheckoutRequest;
import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.entity.HoaDon;
import com.vn.test.bshoes.entity.HoaDonChiTiet;
import com.vn.test.bshoes.entity.LichSuHoaDon;
import com.vn.test.bshoes.entity.PhuongThucThanhToan;
import com.vn.test.bshoes.entity.SanPham;
import com.vn.test.bshoes.entity.SanPhamChiTiet;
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
import com.vn.test.bshoes.repository.TraHangHoaDonReader.HoaDonInfo;
import com.vn.test.bshoes.service.impl.HoaDonServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/** UC-AD-51: tự hoàn thành đơn sau N ngày kể từ khi giao nếu khách không khiếu nại. */
class TuHoanThanhDonTest {

    private HoaDonRepository hoaDonRepo;
    private LichSuHoaDonRepository lichSuRepo;
    private HoaDonServiceImpl service;
    private final List<HoaDonChiTiet> dong = new ArrayList<>();
    private final List<ThanhToanHoaDon> tt = new ArrayList<>();
    private HoaDon don;

    @BeforeEach
    void setUp() {
        hoaDonRepo = mock(HoaDonRepository.class);
        HoaDonChiTietRepository chiTietRepo = mock(HoaDonChiTietRepository.class);
        SanPhamChiTietRepository spctRepo = mock(SanPhamChiTietRepository.class);
        ThanhToanHoaDonRepository ttRepo = mock(ThanhToanHoaDonRepository.class);
        PhuongThucThanhToanRepository ptRepo = mock(PhuongThucThanhToanRepository.class);
        lichSuRepo = mock(LichSuHoaDonRepository.class);
        service = new HoaDonServiceImpl(hoaDonRepo, chiTietRepo, spctRepo, mock(NhanVienRepository.class),
                mock(KhachHangRepository.class), mock(PhieuGiamGiaRepository.class), lichSuRepo,
                ttRepo, ptRepo, mock(GiaBanService.class));
        when(hoaDonRepo.save(any(HoaDon.class))).thenAnswer(i -> {
            HoaDon h = i.getArgument(0);
            if (h.getId() == null) h.setId(42);
            don = h;
            return h;
        });
        when(hoaDonRepo.findById(42)).thenAnswer(i -> Optional.ofNullable(don));
        when(chiTietRepo.save(any(HoaDonChiTiet.class))).thenAnswer(i -> { dong.add(i.getArgument(0)); return i.getArgument(0); });
        when(chiTietRepo.findByHoaDon(anyInt())).thenAnswer(i -> new ArrayList<>(dong));
        when(ttRepo.save(any(ThanhToanHoaDon.class))).thenAnswer(i -> {
            ThanhToanHoaDon t = i.getArgument(0);
            if (t.getId() == null) { t.setId(tt.size() + 1); tt.add(t); }
            return t;
        });
        when(ttRepo.findByHoaDon(anyInt())).thenAnswer(i -> new ArrayList<>(tt));
        for (String ma : new String[]{"CASH", "BANK"}) {
            when(ptRepo.findByMaPhuongThuc(ma)).thenReturn(Optional.of(new PhuongThucThanhToan(null, ma, ma, true, false)));
        }
        SanPham sp = new SanPham();
        sp.setTenSanPham("Nike Dunk Low Panda");
        SanPhamChiTiet v = new SanPhamChiTiet();
        v.setSoLuongTon(100);   // #196: lúc đặt kiểm tra đủ tồn (COD không cọc chưa trừ)
        v.setId(7);
        v.setIdSanPham(sp);
        v.setSku("DUNK-42");
        v.setDonGia(new BigDecimal("1000000"));
        when(spctRepo.findById(7)).thenReturn(Optional.of(v));
        when(spctRepo.decrementStock(anyInt(), anyInt())).thenReturn(1);
    }

    private void donDangGiao() {
        CheckoutRequest r = new CheckoutRequest();
        r.setTenNguoiNhan("Nguyễn Văn A");
        r.setSoDienThoai("0912345678");
        r.setDiaChi("Hà Nội");
        r.setHinhThucThanhToan("COD");
        AddItemRequest it = new AddItemRequest();
        it.setIdSanPhamChiTiet(7);
        it.setSoLuong(1);
        r.setItems(List.of(it));
        service.datHangOnline(r);
        service.xacNhan(42, null);
        service.xuLy(42, null, null);
        service.dangGiao(42, null);
    }

    /** Khách đã trả trước đủ (vd. chuyển khoản đã xác nhận): tien_con_thieu = 0. */
    private void daTraDu() {
        don.setTongTienDaThanhToan(don.getTongTienPhaiTra());
        don.setTienConThieu(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("#161: đơn đã trả đủ Đang giao quá hạn → Hoàn thành như cũ, không ghi thêm tiền, lịch sử 'Hệ thống'; hạn trả hàng 30 ngày")
    void tuHoanThanh() {
        donDangGiao();
        daTraDu();
        when(hoaDonRepo.findDangGiaoQuaHan(any())).thenReturn(List.of(don));
        clearInvocations(lichSuRepo);

        assertThat(service.tuHoanThanhDonDaGiao(Instant.now())).isEqualTo(1);

        assertThat(don.getTrangThai()).isEqualTo(HOAN_THANH);
        assertThat(don.getTienConThieu()).isEqualByComparingTo("0");
        assertThat(tt).isEmpty();
        ArgumentCaptor<LichSuHoaDon> ls = ArgumentCaptor.forClass(LichSuHoaDon.class);
        verify(lichSuRepo).save(ls.capture());
        assertThat(ls.getValue().getNguoiTao()).isEqualTo("Hệ thống");
        assertThat(ls.getValue().getTrangThaiCu()).isEqualTo(DANG_GIAO);
        assertThat(ls.getValue().getIdNhanVien()).isNull();

        HoaDonDto dto = service.findById(42);
        assertThat(Instant.parse(dto.getHanTraHang())).isEqualTo(don.getNgayCapNhat().plus(Duration.ofDays(30)));
    }

    @Test
    @DisplayName("#161: đơn COD còn tiền chưa thu quá hạn → vẫn Đang giao, KHÔNG ghi dòng tiền mặt; lịch sử 'Cần đối soát' ghi 1 lần; vào danh sách cần đối soát")
    void codChuaThuKhongTuHoanThanh() {
        donDangGiao();
        when(hoaDonRepo.findDangGiaoQuaHan(any())).thenReturn(List.of(don));
        List<LichSuHoaDon> daGhi = new ArrayList<>();
        when(lichSuRepo.save(any(LichSuHoaDon.class))).thenAnswer(i -> { daGhi.add(i.getArgument(0)); return i.getArgument(0); });
        when(lichSuRepo.findByHoaDon(anyInt())).thenAnswer(i -> new ArrayList<>(daGhi));
        daGhi.clear();

        assertThat(service.tuHoanThanhDonDaGiao(Instant.now())).isZero();
        assertThat(service.tuHoanThanhDonDaGiao(Instant.now())).isZero();     // job chạy lần 2

        assertThat(don.getTrangThai()).isEqualTo(DANG_GIAO);
        assertThat(don.getTienConThieu()).isEqualByComparingTo("1000000");
        assertThat(tt).isEmpty();
        assertThat(daGhi).singleElement().satisfies(l -> {
            assertThat(l.getGhiChu()).startsWith(HoaDonServiceImpl.CAN_DOI_SOAT);
            assertThat(l.getTrangThaiCu()).isEqualTo(DANG_GIAO);
            assertThat(l.getTrangThaiMoi()).isEqualTo(DANG_GIAO);
            assertThat(l.getNguoiTao()).isEqualTo("Hệ thống");
        });
        assertThat(service.canDoiSoat(Instant.now())).singleElement()
                .satisfies(d -> assertThat(d.getId()).isEqualTo(42));
    }

    @Test
    @DisplayName("#161: đơn đã trả đủ không nằm trong danh sách cần đối soát")
    void daTraDuKhongCanDoiSoat() {
        donDangGiao();
        daTraDu();
        when(hoaDonRepo.findDangGiaoQuaHan(any())).thenReturn(List.of(don));
        assertThat(service.canDoiSoat(Instant.now())).isEmpty();
    }

    @Test
    @DisplayName("Không có đơn đủ điều kiện (vd. đang có yêu cầu đổi trả — truy vấn loại ra) → không đụng gì")
    void khongCoDon() {
        donDangGiao();
        when(hoaDonRepo.findDangGiaoQuaHan(any())).thenReturn(List.of());
        assertThat(service.tuHoanThanhDonDaGiao(Instant.now())).isZero();
        assertThat(don.getTrangThai()).isEqualTo(DANG_GIAO);
        assertThat(service.findById(42).getHanTraHang()).isNull();
    }

    @Test
    @DisplayName("Job: mốc = đồng hồ giả lập − N ngày cấu hình; lỗi một lượt không ném ra ngoài")
    void job() {
        Clock dongHo = Clock.fixed(Instant.parse("2026-10-29T10:00:00Z"), ZoneOffset.UTC);
        HoaDonService hs = mock(HoaDonService.class);
        when(hs.tuHoanThanhDonDaGiao(any())).thenReturn(2);
        DonTuHoanThanhJob job = new DonTuHoanThanhJob(hs, dongHo, 7);
        assertThat(job.mocDuNgay()).isEqualTo(Instant.parse("2026-10-22T10:00:00Z"));
        assertThat(job.chay()).isEqualTo(2);
        verify(hs).tuHoanThanhDonDaGiao(Instant.parse("2026-10-22T10:00:00Z"));
        when(hs.tuHoanThanhDonDaGiao(any())).thenThrow(new IllegalStateException("x"));
        assertThat(job.chay()).isZero();
    }

    @Test
    @DisplayName("Đổi trả: hạn trả hàng tính từ ngày hoàn thành, chưa hoàn thành thì từ ngày mua")
    void mocTraHang() {
        LocalDateTime mua = LocalDateTime.of(2026, 9, 1, 9, 0), xong = LocalDateTime.of(2026, 9, 20, 9, 0);
        assertThat(new HoaDonInfo(1, "HD1", null, "09", "A", 3, mua, xong).mocTraHang()).isEqualTo(xong);
        assertThat(new HoaDonInfo(1, "HD1", null, "09", "A", 2, mua).mocTraHang()).isEqualTo(mua);
    }
}
