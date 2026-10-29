package com.vn.test.bshoes.service;

import com.vn.test.bshoes.entity.KichCo;
import com.vn.test.bshoes.entity.MauSac;
import com.vn.test.bshoes.entity.SanPham;
import com.vn.test.bshoes.entity.SanPhamChiTiet;
import com.vn.test.bshoes.repository.SanPhamChiTietRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** UC-AD-43: giỏ hàng hỏi lại tồn kho, giá hiện tại của các biến thể trước khi đặt. */
class GioHangKiemTraTest {

    private SanPhamChiTietRepository repo;
    private GiaBanService gia;
    private GioHangKiemTraService service;
    private SanPham sp;

    @BeforeEach
    void setUp() {
        repo = mock(SanPhamChiTietRepository.class);
        gia = mock(GiaBanService.class);
        when(gia.giaKhuyenMai(any())).thenReturn(Map.of());
        service = new GioHangKiemTraService(repo, gia);
        sp = new SanPham();
        sp.setId(3);
        sp.setTenSanPham("Nike Dunk Low");
        sp.setTrangThai(true);
        sp.setTrangThaiXoa(false);
    }

    private SanPhamChiTiet bienThe(int id, int ton, int trangThai) {
        SanPhamChiTiet v = new SanPhamChiTiet();
        v.setId(id);
        v.setIdSanPham(sp);
        v.setSku("DUNK-" + id);
        v.setSoLuongTon(ton);
        v.setTrangThai(trangThai);
        v.setTrangThaiXoa(false);
        v.setDonGia(new BigDecimal("1000000"));
        MauSac m = new MauSac();
        m.setTenMauSac("Đen");
        v.setIdMauSac(m);
        KichCo k = new KichCo();
        k.setTenKichCo("42");
        v.setIdKichCo(k);
        return v;
    }

    @Test
    @DisplayName("Trả tồn, giá hiện tại; hết tồn vẫn conBan nhưng ton = 0; ngừng bán / đặt trước / đã ẩn → conBan = false")
    void tinhTrangHienTai() {
        SanPhamChiTiet con = bienThe(1, 5, 1);
        SanPhamChiTiet het = bienThe(2, 0, 2);
        SanPhamChiTiet ngung = bienThe(3, 9, 0);
        SanPhamChiTiet datTruoc = bienThe(4, 0, 3);
        SanPhamChiTiet an = bienThe(5, 9, 1);
        an.setTrangThaiXoa(true);
        when(repo.findAllById(any())).thenReturn(List.of(con, het, ngung, datTruoc, an));

        Map<Integer, GioHangKiemTraService.DongKiemTra> kq = service.kiemTra(List.of(1, 2, 3, 4, 5, 99));

        assertThat(kq).containsOnlyKeys(1, 2, 3, 4, 5);    // id không còn trong CSDL thì vắng mặt
        assertThat(kq.get(1).ton()).isEqualTo(5);
        assertThat(kq.get(1).conBan()).isTrue();
        assertThat(kq.get(1).giaBan()).isEqualByComparingTo("1000000");
        assertThat(kq.get(1).mau()).isEqualTo("Đen");
        assertThat(kq.get(1).size()).isEqualTo("42");
        assertThat(kq.get(1).idSanPham()).isEqualTo(3);
        assertThat(kq.get(2).conBan()).isTrue();
        assertThat(kq.get(2).ton()).isZero();
        assertThat(kq.get(3).conBan()).isFalse();
        assertThat(kq.get(4).conBan()).isFalse();
        assertThat(kq.get(5).conBan()).isFalse();
    }

    @Test
    @DisplayName("Sản phẩm cha bị ẩn → mọi biến thể của nó không còn bán")
    void sanPhamChaBiAn() {
        sp.setTrangThaiXoa(true);
        when(repo.findAllById(any())).thenReturn(List.of(bienThe(1, 5, 1)));
        assertThat(service.kiemTra(List.of(1)).get(1).conBan()).isFalse();
    }

    @Test
    @DisplayName("Đang có chương trình giảm giá → giaBan là giá sau giảm")
    void giaKhuyenMai() {
        when(repo.findAllById(any())).thenReturn(List.of(bienThe(1, 5, 1)));
        when(gia.giaKhuyenMai(any())).thenReturn(Map.of(1, new GiaBanService.GiaApDung(9, "CT9", "Sale 10/10",
                new BigDecimal("1000000"), new BigDecimal("800000"))));
        GioHangKiemTraService.DongKiemTra d = service.kiemTra(List.of(1)).get(1);
        assertThat(d.giaBan()).isEqualByComparingTo("800000");
        assertThat(d.donGia()).isEqualByComparingTo("1000000");
        assertThat(d.tenChuongTrinh()).isEqualTo("Sale 10/10");
    }

    @Test
    @DisplayName("Không có id → rỗng, không gọi CSDL")
    void rong() {
        assertThat(service.kiemTra(List.of())).isEmpty();
        verify(repo, never()).findAllById(any());
    }

    @Test
    @DisplayName("Mô tả biến thể cho thông báo: tên (màu / size), thiếu màu size thì chỉ tên")
    void moTa() {
        assertThat(GioHangKiemTraService.moTaBienThe(bienThe(1, 0, 1))).isEqualTo("Nike Dunk Low (Đen / 42)");
        SanPhamChiTiet tron = bienThe(2, 0, 1);
        tron.setIdMauSac(null);
        tron.setIdKichCo(null);
        assertThat(GioHangKiemTraService.moTaBienThe(tron)).isEqualTo("Nike Dunk Low");
    }
}
