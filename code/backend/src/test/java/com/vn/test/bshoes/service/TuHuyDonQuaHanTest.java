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
import com.vn.test.bshoes.service.impl.HoaDonServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/** UC-AD-42: tự hủy đơn chuyển khoản quá hạn thanh toán để trả hàng về kho. */
class TuHuyDonQuaHanTest {

    private HoaDonRepository hoaDonRepo;
    private SanPhamChiTietRepository spctRepo;
    private LichSuHoaDonRepository lichSuRepo;
    private GiaBanService gia;
    private HoaDonServiceImpl service;
    private final List<HoaDonChiTiet> dong = new ArrayList<>();
    private final List<ThanhToanHoaDon> tt = new ArrayList<>();
    private HoaDon don;

    @BeforeEach
    void setUp() {
        hoaDonRepo = mock(HoaDonRepository.class);
        HoaDonChiTietRepository chiTietRepo = mock(HoaDonChiTietRepository.class);
        spctRepo = mock(SanPhamChiTietRepository.class);
        ThanhToanHoaDonRepository ttRepo = mock(ThanhToanHoaDonRepository.class);
        PhuongThucThanhToanRepository ptRepo = mock(PhuongThucThanhToanRepository.class);
        lichSuRepo = mock(LichSuHoaDonRepository.class);
        gia = mock(GiaBanService.class);
        service = new HoaDonServiceImpl(hoaDonRepo, chiTietRepo, spctRepo, mock(NhanVienRepository.class),
                mock(KhachHangRepository.class), mock(PhieuGiamGiaRepository.class), lichSuRepo,
                ttRepo, ptRepo, gia);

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
        when(ttRepo.findById(anyInt())).thenAnswer(i -> tt.stream().filter(t -> t.getId().equals(i.getArgument(0))).findFirst());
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

    private void datHang(String hinhThuc, int soLuong) {
        CheckoutRequest r = new CheckoutRequest();
        r.setTenNguoiNhan("Nguyễn Văn A");
        r.setSoDienThoai("0912345678");
        r.setDiaChi("Hà Nội");
        r.setHinhThucThanhToan(hinhThuc);
        AddItemRequest it = new AddItemRequest();
        it.setIdSanPhamChiTiet(7);
        it.setSoLuong(soLuong);
        r.setItems(List.of(it));
        service.datHangOnline(r);
    }

    @Test
    @DisplayName("Quá hạn: hủy đơn, hoàn kho đúng số lượng, dòng chờ → Thất bại, lịch sử ghi Hệ thống")
    void huyDonQuaHan() {
        datHang("BANK", 2);
        when(hoaDonRepo.findChuyenKhoanQuaHan(any())).thenReturn(List.of(don));

        int n = service.tuHuyChuyenKhoanQuaHan(Instant.now());

        assertThat(n).isEqualTo(1);
        assertThat(don.getTrangThai()).isEqualTo(DA_HUY);
        assertThat(don.getNguoiCapNhat()).isEqualTo(HoaDonServiceImpl.HE_THONG);
        verify(spctRepo, never()).incrementStock(anyInt(), anyInt());   // #212: chưa trừ kho lúc đặt → hủy không cộng trả
        assertThat(tt).singleElement().satisfies(t -> assertThat(t.getTrangThai()).isEqualTo(ThanhToanHoaDon.THAT_BAI));
        ArgumentCaptor<LichSuHoaDon> ls = ArgumentCaptor.forClass(LichSuHoaDon.class);
        verify(lichSuRepo, atLeastOnce()).save(ls.capture());
        LichSuHoaDon cuoi = ls.getValue();
        assertThat(cuoi.getTrangThaiCu()).isEqualTo(CHO_XAC_NHAN);
        assertThat(cuoi.getTrangThaiMoi()).isEqualTo(DA_HUY);
        assertThat(cuoi.getIdNhanVien()).isNull();
        assertThat(cuoi.getNguoiTao()).isEqualTo("Hệ thống");
    }

    @Test
    @DisplayName("Không có đơn quá hạn (COD / đã xác nhận chuyển khoản bị truy vấn loại ra) → không đụng gì")
    void khongCoDonQuaHan() {
        datHang("BANK", 1);
        when(hoaDonRepo.findChuyenKhoanQuaHan(any())).thenReturn(List.of());
        assertThat(service.tuHuyChuyenKhoanQuaHan(Instant.now())).isZero();
        assertThat(don.getTrangThai()).isEqualTo(CHO_XAC_NHAN);
        verify(spctRepo, never()).incrementStock(anyInt(), anyInt());
    }

    @Test
    @DisplayName("Hạn thanh toán: chuyển khoản chờ = lúc tạo + 10 phút (#175); COD và đã xác nhận → không có hạn")
    void hanThanhToan() {
        datHang("BANK", 1);
        Instant taoLuc = tt.get(0).getNgayTao();
        HoaDonDto ck = service.findById(42);
        assertThat(Instant.parse(ck.getHanThanhToan())).isEqualTo(taoLuc.plus(Duration.ofMinutes(10)));
        assertThat(ck.getHanXacNhan()).isNull();                // đơn trả trước: không có hạn xác nhận COD

        service.xacNhanThanhToan(1, "FT1", null);           // nhân viên đã nhận tiền
        assertThat(service.findById(42).getHanThanhToan()).isNull();

        tt.clear(); dong.clear(); don = null;
        datHang("COD", 1);
        assertThat(service.findById(42).getHanThanhToan()).isNull();
        // #174: COD chờ xác nhận có hạn = lúc đặt + 48 giờ; đã xác nhận thì không còn hạn
        assertThat(Instant.parse(service.findById(42).getHanXacNhan())).isEqualTo(don.getNgayTao().plus(Duration.ofHours(48)));
        don.setTrangThai(DA_XAC_NHAN);
        assertThat(service.findById(42).getHanXacNhan()).isNull();
    }

    @Test
    @DisplayName("#174: COD quá hạn xác nhận → hủy, hoàn kho, lịch sử ghi Hệ thống kèm lý do")
    void huyCodQuaHanXacNhan() {
        datHang("COD", 3);
        when(hoaDonRepo.findCodQuaHanXacNhan(any())).thenReturn(List.of(don));
        assertThat(service.tuHuyCodQuaHanXacNhan(Instant.now())).isEqualTo(1);
        assertThat(don.getTrangThai()).isEqualTo(DA_HUY);
        assertThat(don.getNguoiCapNhat()).isEqualTo(HoaDonServiceImpl.HE_THONG);
        verify(spctRepo, never()).incrementStock(anyInt(), anyInt());   // #196: COD chưa xác nhận chưa trừ kho → không cộng trả
        ArgumentCaptor<LichSuHoaDon> ls = ArgumentCaptor.forClass(LichSuHoaDon.class);
        verify(lichSuRepo, atLeastOnce()).save(ls.capture());
        assertThat(ls.getValue().getTrangThaiMoi()).isEqualTo(DA_HUY);
        assertThat(ls.getValue().getNguoiTao()).isEqualTo("Hệ thống");
        assertThat(ls.getValue().getGhiChu()).startsWith(HoaDonServiceImpl.TU_HUY_COD_QUA_HAN);
    }

    @Test
    @DisplayName("Job: mốc quá hạn tính từ đồng hồ giả lập trừ N phút cấu hình")
    void jobDungDongHoGiaLap() {
        Instant bayGio = Instant.parse("2026-10-29T10:00:00Z");
        Clock dongHo = Clock.fixed(bayGio, ZoneOffset.UTC);
        HoaDonService hs = mock(HoaDonService.class);
        when(hs.tuHuyChuyenKhoanQuaHan(any())).thenReturn(3);

        when(hs.tuHuyCodQuaHanXacNhan(any())).thenReturn(2);
        DonQuaHanJob job60 = new DonQuaHanJob(hs, dongHo, 60, 48);
        assertThat(job60.mocQuaHan()).isEqualTo(Instant.parse("2026-10-29T09:00:00Z"));
        assertThat(job60.mocQuaHanCod()).isEqualTo(Instant.parse("2026-10-27T10:00:00Z"));   // #174: 48 giờ
        assertThat(job60.chay()).isEqualTo(5);
        verify(hs).tuHuyChuyenKhoanQuaHan(Instant.parse("2026-10-29T09:00:00Z"));
        verify(hs).tuHuyCodQuaHanXacNhan(Instant.parse("2026-10-27T10:00:00Z"));

        assertThat(new DonQuaHanJob(hs, dongHo, 15, 48).mocQuaHan()).isEqualTo(Instant.parse("2026-10-29T09:45:00Z"));
    }

    @Test
    @DisplayName("Job: lỗi một lần quét không ném ra ngoài (lịch chạy vẫn sống)")
    void jobNuotLoi() {
        HoaDonService hs = mock(HoaDonService.class);
        when(hs.tuHuyChuyenKhoanQuaHan(any())).thenThrow(new IllegalStateException("mất kết nối"));
        assertThat(new DonQuaHanJob(hs, Clock.systemUTC(), 60, 48).chay()).isZero();
    }
}
