package com.vn.test.bshoes.service;

import com.vn.test.bshoes.entity.HoaDon;
import com.vn.test.bshoes.entity.HoaDonChiTiet;
import com.vn.test.bshoes.entity.LichSuHoaDon;
import com.vn.test.bshoes.entity.NhanVien;
import com.vn.test.bshoes.entity.SanPhamChiTiet;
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
import java.util.List;
import java.util.Optional;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/**
 * Khóa lại vòng đời hóa đơn theo CSDL mới (UC-AD-10).
 *
 * <p>Doanh thu ở ThongKeRepository chỉ cộng hóa đơn Hoàn thành (3), nên trạng thái là thứ
 * quyết định một hóa đơn có được tính tiền hay không: giao xong thì vào doanh thu, trả
 * hàng / hủy thì ra. Mỗi lần đổi trạng thái phải ghi lich_su_hoa_don (cũ → mới).
 */
class HoaDonDoanhThuTest {

    private HoaDonRepository hoaDonRepo;
    private HoaDonChiTietRepository chiTietRepo;
    private SanPhamChiTietRepository spctRepo;
    private LichSuHoaDonRepository lichSuRepo;
    private NhanVienRepository nhanVienRepo;
    private HoaDonServiceImpl service;
    private NhanVien nv;

    @BeforeEach
    void setUp() {
        hoaDonRepo = mock(HoaDonRepository.class);
        chiTietRepo = mock(HoaDonChiTietRepository.class);
        spctRepo = mock(SanPhamChiTietRepository.class);
        lichSuRepo = mock(LichSuHoaDonRepository.class);
        nhanVienRepo = mock(NhanVienRepository.class);
        service = new HoaDonServiceImpl(
                hoaDonRepo, chiTietRepo, spctRepo,
                nhanVienRepo, mock(KhachHangRepository.class),
                mock(PhieuGiamGiaRepository.class), lichSuRepo,
                mock(ThanhToanHoaDonRepository.class), mock(PhuongThucThanhToanRepository.class), mock(GiaBanService.class));
        when(chiTietRepo.findByHoaDon(anyInt())).thenReturn(List.of());
        when(hoaDonRepo.save(any(HoaDon.class))).thenAnswer(i -> i.getArgument(0));
        nv = new NhanVien();
        nv.setId(5);
        nv.setTenNhanVien("Ngọc");
        when(nhanVienRepo.findById(5)).thenReturn(Optional.of(nv));
    }

    private HoaDon hoaDon(int id, int trangThai, boolean online) {
        HoaDon h = new HoaDon();
        h.setId(id);
        h.setMaHoaDon("HD" + id);
        h.setTrangThai(trangThai);
        h.setLoaiHoaDon(online);
        h.setTongTienPhaiTra(new BigDecimal("450000"));
        h.setTienGiamGia(BigDecimal.ZERO);
        when(hoaDonRepo.findById(id)).thenReturn(Optional.of(h));
        return h;
    }

    private LichSuHoaDon lichSuDaGhi() {
        ArgumentCaptor<LichSuHoaDon> c = ArgumentCaptor.forClass(LichSuHoaDon.class);
        verify(lichSuRepo).save(c.capture());
        return c.getValue();
    }

    @Test
    @DisplayName("Đơn online đi đủ vòng: Chờ xác nhận → Đã xác nhận → Đang xử lý → Đang giao → Đã giao → Hoàn thành")
    void vongDoiDonOnline() {
        HoaDon h = hoaDon(10, CHO_XAC_NHAN, ONLINE);
        h.setTienConThieu(BigDecimal.ZERO);

        service.xacNhan(10, 5);
        assertThat(h.getTrangThai()).isEqualTo(DA_XAC_NHAN);
        service.xuLy(10, 5, null);
        assertThat(h.getTrangThai()).isEqualTo(DANG_XU_LY);
        service.dangGiao(10, 5);
        assertThat(h.getTrangThai()).isEqualTo(DANG_GIAO);
        service.daGiao(10, 5);
        assertThat(h.getTrangThai()).as("#188: giao xong là Đã giao, chưa tính doanh thu").isEqualTo(DA_GIAO);
        service.hoanThanh(10, 5, null);
        assertThat(h.getTrangThai())
                .as("doanh thu chỉ cộng Hoàn thành, giao xong phải vào 3")
                .isEqualTo(HOAN_THANH);
    }

    @Test
    @DisplayName("Đổi trạng thái thì ghi lịch sử trang_thai_cu → trang_thai_moi kèm nhân viên")
    void ghiLichSuCuMoi() {
        hoaDon(11, DANG_XU_LY, ONLINE);

        service.dangGiao(11, 5);

        LichSuHoaDon ls = lichSuDaGhi();
        assertThat(ls.getTrangThaiCu()).isEqualTo(DANG_XU_LY);
        assertThat(ls.getTrangThaiMoi()).isEqualTo(DANG_GIAO);
        assertThat(ls.getIdNhanVien()).isSameAs(nv);
    }

    @Test
    @DisplayName("Không có nhân viên (khách tự xác nhận nhận hàng) vẫn ghi lịch sử: id_nhan_vien trống, người tạo 'Khách hàng'")
    void khongNhanVienVanGhiLichSu() {
        hoaDon(12, DANG_GIAO, ONLINE);

        service.daGiao(12, null);

        org.mockito.ArgumentCaptor<com.vn.test.bshoes.entity.LichSuHoaDon> ls =
                org.mockito.ArgumentCaptor.forClass(com.vn.test.bshoes.entity.LichSuHoaDon.class);
        verify(lichSuRepo).save(ls.capture());
        assertThat(ls.getValue().getIdNhanVien()).isNull();
        assertThat(ls.getValue().getNguoiTao()).isEqualTo("Khách hàng");
        assertThat(ls.getValue().getTrangThaiMoi()).isEqualTo(DA_GIAO);
    }

    @Test
    @DisplayName("Không nhảy cóc: đơn Chờ xác nhận không giao xong được")
    void khongNhayCoc() {
        hoaDon(13, CHO_XAC_NHAN, ONLINE);

        assertThatThrownBy(() -> service.daGiao(13, 5)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> service.dangGiao(13, 5)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> service.xuLy(13, 5, null)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> service.hoanThanh(13, 5, null)).isInstanceOf(IllegalStateException.class);
        // #188: Đã xác nhận không nhảy thẳng sang Đang giao
        hoaDon(14, DA_XAC_NHAN, ONLINE);
        assertThatThrownBy(() -> service.dangGiao(14, 5)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Hóa đơn chờ ở quầy không phải đơn online, không 'xác nhận' được")
    void khongXacNhanHoaDonQuay() {
        hoaDon(14, CHO_XAC_NHAN, POS);

        assertThatThrownBy(() -> service.xacNhan(14, 5)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Trả hàng thì rút khỏi doanh thu (Hoàn thành → Đã hủy) và hoàn kho từng dòng")
    void traHangRutKhoiDoanhThuVaHoanKho() {
        HoaDon h = hoaDon(15, HOAN_THANH, POS);
        SanPhamChiTiet v = new SanPhamChiTiet();
        v.setId(7);
        HoaDonChiTiet line = new HoaDonChiTiet();
        line.setIdHoaDon(h);
        line.setIdSanPhamChiTiet(v);
        line.setSoLuong(3);
        when(chiTietRepo.findByHoaDon(15)).thenReturn(List.of(line));

        service.traHang(15, 5);

        assertThat(h.getTrangThai()).isEqualTo(DA_HUY);
        verify(spctRepo).incrementStock(7, 3);
    }

    @Test
    @DisplayName("Chỉ trả hàng được hóa đơn đã Hoàn thành")
    void traHangChiKhiHoanThanh() {
        hoaDon(16, DANG_GIAO, ONLINE);

        assertThatThrownBy(() -> service.traHang(16, 5)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Hủy đơn online đã xác nhận: hoàn kho, giữ dòng hàng để còn biết khách đã đặt gì")
    void huyDonOnlineGiuDong() {
        HoaDon h = hoaDon(17, DA_XAC_NHAN, ONLINE);
        SanPhamChiTiet v = new SanPhamChiTiet();
        v.setId(8);
        HoaDonChiTiet line = new HoaDonChiTiet();
        line.setIdHoaDon(h);
        line.setIdSanPhamChiTiet(v);
        line.setSoLuong(2);
        when(chiTietRepo.findByHoaDon(17)).thenReturn(List.of(line));

        service.huy(17, 5);

        assertThat(h.getTrangThai()).isEqualTo(DA_HUY);
        verify(spctRepo).incrementStock(8, 2);
        verify(chiTietRepo, never()).delete(any());
    }

    @Test
    @DisplayName("Không hủy được đơn đang giao")
    void khongHuyDonDangGiao() {
        hoaDon(18, DANG_GIAO, ONLINE);

        assertThatThrownBy(() -> service.huy(18, 5)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Nhãn trạng thái theo bộ mã mới 0–5 (5 = Đang hoàn hàng, #162)")
    void nhanTrangThai() {
        assertThat(label(0)).isEqualTo("Chờ xác nhận");
        assertThat(label(1)).isEqualTo("Đã xác nhận");
        assertThat(label(2)).isEqualTo("Đang giao");
        assertThat(label(3)).isEqualTo("Hoàn thành");
        assertThat(label(4)).isEqualTo("Đã hủy");
        assertThat(label(5)).isEqualTo("Đang hoàn hàng");
        assertThat(label(99)).isEqualTo("Khác");
    }
}
