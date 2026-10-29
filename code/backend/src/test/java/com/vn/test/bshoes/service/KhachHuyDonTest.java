package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.CheckoutRequest;
import com.vn.test.bshoes.entity.HoaDon;
import com.vn.test.bshoes.entity.HoaDonChiTiet;
import com.vn.test.bshoes.entity.KhachHang;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/** UC-AD-41: khách tự hủy đơn khi còn Chờ xác nhận, chọn lý do hủy. */
class KhachHuyDonTest {

    private static final String SDT = "0912345678";
    private static final String LY_DO = "Đặt nhầm size / màu";

    private HoaDonRepository hoaDonRepo;
    private SanPhamChiTietRepository spctRepo;
    private LichSuHoaDonRepository lichSuRepo;
    private KhachHangRepository khachRepo;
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
        khachRepo = mock(KhachHangRepository.class);
        service = new HoaDonServiceImpl(hoaDonRepo, chiTietRepo, spctRepo, mock(NhanVienRepository.class),
                khachRepo, mock(PhieuGiamGiaRepository.class), lichSuRepo,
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
        when(ttRepo.findById(anyInt())).thenAnswer(i -> tt.stream().filter(t -> t.getId().equals(i.getArgument(0))).findFirst());
        for (String ma : new String[]{"CASH", "BANK"}) {
            when(ptRepo.findByMaPhuongThuc(ma)).thenReturn(Optional.of(new PhuongThucThanhToan(null, ma, ma, true, false)));
        }
        SanPham sp = new SanPham();
        sp.setTenSanPham("Nike Dunk Low Panda");
        SanPhamChiTiet v = new SanPhamChiTiet();
        v.setId(7);
        v.setIdSanPham(sp);
        v.setSku("DUNK-42");
        v.setDonGia(new BigDecimal("1000000"));
        when(spctRepo.findById(7)).thenReturn(Optional.of(v));
        when(spctRepo.decrementStock(anyInt(), anyInt())).thenReturn(1);
    }

    private void datHang(String hinhThuc, int soLuong, Integer idKhach) {
        CheckoutRequest r = new CheckoutRequest();
        r.setTenNguoiNhan("Nguyễn Văn A");
        r.setSoDienThoai(SDT);
        r.setDiaChi("Hà Nội");
        r.setHinhThucThanhToan(hinhThuc);
        r.setIdKhachHang(idKhach);
        AddItemRequest it = new AddItemRequest();
        it.setIdSanPhamChiTiet(7);
        it.setSoLuong(soLuong);
        r.setItems(List.of(it));
        service.datHangOnline(r);
    }

    private KhachHang khach(int id) {
        KhachHang k = new KhachHang();
        k.setId(id);
        k.setTenKhachHang("Khách " + id);
        when(khachRepo.findById(id)).thenReturn(Optional.of(k));
        return k;
    }

    @Test
    @DisplayName("Khách vãng lai đúng SĐT hủy đơn Chờ xác nhận: Đã hủy, tồn kho cộng lại, lịch sử ghi lý do")
    void vangLaiHuyDuoc() {
        datHang("COD", 2, null);

        service.khachHuyDon(42, null, " " + SDT + " ", LY_DO);

        assertThat(don.getTrangThai()).isEqualTo(DA_HUY);
        verify(spctRepo).incrementStock(7, 2);
        ArgumentCaptor<LichSuHoaDon> ls = ArgumentCaptor.forClass(LichSuHoaDon.class);
        verify(lichSuRepo, atLeastOnce()).save(ls.capture());
        LichSuHoaDon cuoi = ls.getValue();
        assertThat(cuoi.getTrangThaiCu()).isEqualTo(CHO_XAC_NHAN);
        assertThat(cuoi.getTrangThaiMoi()).isEqualTo(DA_HUY);
        assertThat(cuoi.getGhiChu()).contains(LY_DO);
        assertThat(cuoi.getIdNhanVien()).isNull();
        assertThat(cuoi.getNguoiTao()).isEqualTo("Nguyễn Văn A");
    }

    @Test
    @DisplayName("Khách đăng nhập hủy đơn của mình (xét theo id khách của phiên, không cần SĐT)")
    void khachDangNhapHuyDuoc() {
        khach(5);
        datHang("COD", 1, 5);
        service.khachHuyDon(42, 5, null, "Khác: muốn mua mẫu khác");
        assertThat(don.getTrangThai()).isEqualTo(DA_HUY);
    }

    @Test
    @DisplayName("Không hủy được đơn của người khác: sai SĐT hoặc phiên của khách khác — không động vào kho")
    void khongHuyDonNguoiKhac() {
        khach(5);
        datHang("COD", 1, 5);

        assertThatThrownBy(() -> service.khachHuyDon(42, 6, SDT, LY_DO))      // phiên khách 6, dù đúng SĐT
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Không tìm thấy");
        assertThatThrownBy(() -> service.khachHuyDon(42, null, "0999999999", LY_DO))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Không tìm thấy");
        assertThatThrownBy(() -> service.khachHuyDon(99, null, SDT, LY_DO))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Không tìm thấy");
        assertThat(don.getTrangThai()).isEqualTo(CHO_XAC_NHAN);
        verify(spctRepo, never()).incrementStock(anyInt(), anyInt());
    }

    @Test
    @DisplayName("Đơn Đã xác nhận trở đi: khách không tự hủy được")
    void daXacNhanKhongHuyDuoc() {
        datHang("COD", 1, null);
        for (int tt : new int[]{DA_XAC_NHAN, DANG_GIAO, HOAN_THANH, DA_HUY}) {
            don.setTrangThai(tt);
            assertThatThrownBy(() -> service.khachHuyDon(42, null, SDT, LY_DO))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(don.getTrangThai()).isEqualTo(tt);
        }
        verify(spctRepo, never()).incrementStock(anyInt(), anyInt());
    }

    @Test
    @DisplayName("Lý do phải chọn trong danh sách; \"Khác\" phải ghi thêm nội dung")
    void lyDoBatBuoc() {
        datHang("COD", 1, null);
        for (String sai : new String[]{null, "", "  ", "lý do bịa", "Khác", "Khác:"}) {
            assertThatThrownBy(() -> service.khachHuyDon(42, null, SDT, sai))
                    .isInstanceOf(IllegalArgumentException.class);
        }
        assertThat(don.getTrangThai()).isEqualTo(CHO_XAC_NHAN);
    }

    @Test
    @DisplayName("Chuyển khoản chưa trả: dòng chờ → Thất bại; đã trả: dòng thành công → Hoàn tiền (cần hoàn cho khách)")
    void xuLyThanhToan() {
        datHang("BANK", 1, null);
        service.khachHuyDon(42, null, SDT, LY_DO);
        assertThat(tt).singleElement().satisfies(t -> assertThat(t.getTrangThai()).isEqualTo(ThanhToanHoaDon.THAT_BAI));

        tt.clear(); dong.clear(); don = null;
        datHang("BANK", 1, null);
        service.xacNhanThanhToan(1, "FT1", null);       // nhân viên đã nhận tiền, đơn vẫn Chờ xác nhận
        don.setTrangThai(CHO_XAC_NHAN);
        service.khachHuyDon(42, null, SDT, LY_DO);
        assertThat(tt).singleElement().satisfies(t -> assertThat(t.getTrangThai()).isEqualTo(ThanhToanHoaDon.HOAN_TIEN));
    }
}
