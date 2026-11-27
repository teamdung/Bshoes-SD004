package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.CheckoutRequest;
import com.vn.test.bshoes.entity.HoaDon;
import com.vn.test.bshoes.entity.HoaDonChiTiet;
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
 * UC-MH-03: khách chọn COD hoặc chuyển khoản; chuyển khoản ghi dòng Chờ thanh toán, nhân
 * viên xác nhận thì Thành công và cộng vào tiền đã trả.
 */
class ThanhToanOnlineTest {

    private HoaDonRepository hoaDonRepo;
    private ThanhToanHoaDonRepository ttRepo;
    private HoaDonServiceImpl service;
    private final List<HoaDonChiTiet> dong = new ArrayList<>();
    private final List<ThanhToanHoaDon> tt = new ArrayList<>();
    private HoaDon don;

    @BeforeEach
    void setUp() {
        hoaDonRepo = mock(HoaDonRepository.class);
        HoaDonChiTietRepository chiTietRepo = mock(HoaDonChiTietRepository.class);
        SanPhamChiTietRepository spctRepo = mock(SanPhamChiTietRepository.class);
        ttRepo = mock(ThanhToanHoaDonRepository.class);
        PhuongThucThanhToanRepository ptRepo = mock(PhuongThucThanhToanRepository.class);
        service = new HoaDonServiceImpl(hoaDonRepo, chiTietRepo, spctRepo, mock(NhanVienRepository.class),
                mock(KhachHangRepository.class), mock(PhieuGiamGiaRepository.class), mock(LichSuHoaDonRepository.class),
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
        v.setSoLuongTon(100);   // #196: lúc đặt kiểm tra đủ tồn (COD không cọc chưa trừ)
        v.setId(7);
        v.setIdSanPham(sp);
        v.setSku("DUNK-42");
        v.setDonGia(new BigDecimal("1000000"));
        when(spctRepo.findById(7)).thenReturn(Optional.of(v));
        when(spctRepo.decrementStock(anyInt(), anyInt())).thenReturn(1);
    }

    private void datHang(String hinhThuc) {
        CheckoutRequest r = new CheckoutRequest();
        r.setTenNguoiNhan("Nguyễn Văn A");
        r.setSoDienThoai("0912345678");
        r.setDiaChi("Hà Nội");
        r.setHinhThucThanhToan(hinhThuc);
        AddItemRequest it = new AddItemRequest();
        it.setIdSanPhamChiTiet(7);
        it.setSoLuong(1);
        r.setItems(List.of(it));
        service.datHangOnline(r);
    }

    @Test
    @DisplayName("COD: không ghi dòng thanh toán nào lúc đặt")
    void codKhongGhiDong() {
        datHang("COD");
        assertThat(tt).isEmpty();
        assertThat(don.getTienConThieu()).isEqualByComparingTo("1000000");
    }

    @Test
    @DisplayName("Chuyển khoản: ghi dòng BANK Chờ thanh toán, chưa cộng vào tiền đã trả")
    void chuyenKhoanGhiDongCho() {
        datHang("BANK");
        assertThat(tt).singleElement().satisfies(t -> {
            assertThat(t.getTrangThai()).isEqualTo(ThanhToanHoaDon.CHO_THANH_TOAN);
            assertThat(t.getSoTien()).isEqualByComparingTo("1000000");
            assertThat(don.getMaHoaDon()).matches("HD\\d{8}-\\d{4}(-\\d+)?");
            assertThat(t.getGhiChu()).contains(don.getMaHoaDon());
        });
        assertThat(don.getTongTienDaThanhToan()).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("Nhân viên xác nhận: dòng Thành công, hết nợ; giao xong không thu thêm COD")
    void xacNhanRoiGiao() {
        datHang("BANK");
        service.xacNhanThanhToan(1, "FT123", null);

        assertThat(tt.get(0).getTrangThai()).isEqualTo(ThanhToanHoaDon.THANH_CONG);
        assertThat(tt.get(0).getMaGiaoDich()).isEqualTo("FT123");
        assertThat(don.getTienConThieu()).isEqualByComparingTo("0");

        service.xacNhan(42, null);
        service.xuLy(42, null, null);
        service.dangGiao(42, null);
        service.daGiao(42, null);
        service.hoanThanh(42, null, null);
        assertThat(don.getTrangThai()).isEqualTo(HOAN_THANH);
        assertThat(tt).hasSize(1);
    }

    @Test
    @DisplayName("Không nhận được chuyển khoản: dòng Thất bại, giao xong thu COD tiền mặt")
    void thatBaiThuCod() {
        datHang("BANK");
        service.thanhToanThatBai(1, null);
        service.xacNhan(42, null);
        service.xuLy(42, null, null);
        service.dangGiao(42, null);
        service.daGiao(42, null);

        assertThat(tt.get(0).getTrangThai()).isEqualTo(ThanhToanHoaDon.THAT_BAI);
        assertThat(tt.get(1).getIdPhuongThucThanhToan().getMaPhuongThuc()).isEqualTo("CASH");
        assertThat(don.getTienConThieu()).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("Dòng đã xử lý không xác nhận lại được; hình thức lạ bị từ chối")
    void khongXuLyLai() {
        datHang("BANK");
        service.xacNhanThanhToan(1, null, null);
        assertThatThrownBy(() -> service.xacNhanThanhToan(1, null, null)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> datHang("MOMO")).isInstanceOf(IllegalArgumentException.class);
    }
}
