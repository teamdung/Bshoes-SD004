package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AnhSanPhamDto;
import com.vn.test.bshoes.dto.SanPhamDto;
import com.vn.test.bshoes.entity.*;
import com.vn.test.bshoes.repository.*;
import com.vn.test.bshoes.service.impl.SanPhamServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** UC-AD-47: thư viện ảnh sản phẩm — lưu theo thứ tự, ảnh theo màu, ảnh đại diện. */
@ExtendWith(MockitoExtension.class)
class SanPhamAnhTest {

    @Mock SanPhamRepository repo;
    @Mock SanPhamChiTietRepository spctRepo;
    @Mock ThuongHieuRepository thuongHieuRepo;
    @Mock ChatLieuRepository chatLieuRepo;
    @Mock LoaiSanPhamRepository loaiRepo;
    @Mock KieuDangRepository kieuDangRepo;
    @Mock KieuCoGiayRepository coGiayRepo;
    @Mock KieuDayGiayRepository dayGiayRepo;
    @Mock XuatSuRepository xuatSuRepo;
    @Mock SanPhamAnhRepository anhRepo;
    @Mock MauSacRepository mauSacRepo;

    @InjectMocks SanPhamServiceImpl service;

    private SanPham sp;

    @BeforeEach
    void setUp() {
        sp = new SanPham();
        sp.setId(7);
        sp.setTenSanPham("Giày test");
        sp.setIdLoaiSanPham(new LoaiSanPham());
        sp.setIdChatLieu(new ChatLieu());
        sp.setIdKieuDang(new KieuDang());
        sp.setIdKieuCoGiay(new KieuCoGiay());
        sp.setIdKieuDayGiay(new KieuDayGiay());
        sp.setIdThuongHieu(new ThuongHieu());
        sp.setIdXuatSu(new XuatSu());
    }

    private SanPhamDto dtoSua(List<AnhSanPhamDto> anh) {
        SanPhamDto d = new SanPhamDto();
        d.setId(7);
        d.setTen("Giày test");
        d.setAnh(anh);
        return d;
    }

    private static AnhSanPhamDto anh(String url, String mau) {
        return new AnhSanPhamDto(null, url, mau, null);
    }

    private static SanPhamAnh anhEntity(String url, MauSac mau, int thuTu) {
        SanPhamAnh a = new SanPhamAnh();
        a.setDuongDan(url);
        a.setIdMauSac(mau);
        a.setThuTu(thuTu);
        return a;
    }

    @Test
    @DisplayName("Lưu: xóa ảnh cũ, lưu ảnh mới đúng thứ tự gửi lên, gắn màu theo tên")
    void luuDungThuTuVaMau() {
        MauSac den = new MauSac();
        den.setTenMauSac("Đen");
        when(repo.findById(7)).thenReturn(Optional.of(sp));
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        when(mauSacRepo.findByTenMauSac("Đen")).thenReturn(den);
        List<SanPhamAnh> daLuu = new ArrayList<>();
        when(anhRepo.save(any())).thenAnswer(i -> { daLuu.add(i.getArgument(0)); return i.getArgument(0); });

        service.update(dtoSua(List.of(anh("/images/a.png", null), anh("/images/b.png", "Đen"), anh(" /images/c.png ", ""))));

        verify(anhRepo).deleteByProduct(7);
        assertThat(daLuu).extracting(SanPhamAnh::getDuongDan).containsExactly("/images/a.png", "/images/b.png", "/images/c.png");
        assertThat(daLuu).extracting(SanPhamAnh::getThuTu).containsExactly(0, 1, 2);
        assertThat(daLuu.get(0).getIdMauSac()).isNull();
        assertThat(daLuu.get(1).getIdMauSac()).isSameAs(den);
        assertThat(daLuu.get(2).getIdMauSac()).isNull();
        assertThat(daLuu).allMatch(a -> a.getIdSanPham() == sp && a.getNgayTao() != null);
    }

    @Test
    @DisplayName("anh = null (form cũ, import JSON) thì giữ nguyên thư viện ảnh")
    void nullGiuNguyen() {
        when(repo.findById(7)).thenReturn(Optional.of(sp));
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        service.update(dtoSua(null));
        verify(anhRepo, never()).deleteByProduct(anyInt());
        verify(anhRepo, never()).save(any());
    }

    @Test
    @DisplayName("anh = [] thì xóa hết ảnh")
    void rongXoaHet() {
        when(repo.findById(7)).thenReturn(Optional.of(sp));
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        service.update(dtoSua(List.of()));
        verify(anhRepo).deleteByProduct(7);
        verify(anhRepo, never()).save(any());
    }

    @Test
    @DisplayName("Màu không tồn tại thì báo lỗi, không lưu")
    void mauKhongTonTai() {
        when(repo.findById(7)).thenReturn(Optional.of(sp));
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        when(mauSacRepo.findByTenMauSac("Tím than")).thenReturn(null);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.update(dtoSua(List.of(anh("/images/a.png", "Tím than")))));
        assertThat(e.getMessage()).contains("Màu sắc không tồn tại");
    }

    @Test
    @DisplayName("Kiểm tra: tối đa 12 ảnh, đường dẫn rỗng / quá dài / sai dạng bị từ chối")
    void kiemTraDuongDan() {
        List<AnhSanPhamDto> qua = new ArrayList<>();
        for (int i = 0; i < 13; i++) qua.add(anh("/images/" + i + ".png", null));
        assertThat(assertThrows(IllegalArgumentException.class, () -> SanPhamServiceImpl.kiemTraAnh(qua)).getMessage()).contains("Tối đa 12");
        assertThrows(IllegalArgumentException.class, () -> SanPhamServiceImpl.kiemTraAnh(List.of(anh("  ", null))));
        assertThrows(IllegalArgumentException.class, () -> SanPhamServiceImpl.kiemTraAnh(List.of(anh("/" + "a".repeat(500), null))));
        assertThrows(IllegalArgumentException.class, () -> SanPhamServiceImpl.kiemTraAnh(List.of(anh("javascript:alert(1)", null))));
        SanPhamServiceImpl.kiemTraAnh(List.of(anh("/uploads/x.png", null), anh("https://cdn.example/x.jpg", null)));
    }

    @Test
    @DisplayName("Ảnh đại diện = ảnh đầu thư viện; sản phẩm cũ chưa có thư viện thì lấy ảnh biến thể")
    void anhDaiDien() {
        SanPhamChiTiet v = new SanPhamChiTiet();
        v.setId(1);
        v.setImageUrl("/images/bien-the.png");
        when(spctRepo.findActiveByProduct(7)).thenReturn(List.of(v));
        when(repo.findById(7)).thenReturn(Optional.of(sp));

        when(anhRepo.findByProduct(7)).thenReturn(List.of());
        SanPhamDto cu = service.findById(7);
        assertThat(cu.getImageUrl()).isEqualTo("/images/bien-the.png");
        assertThat(cu.getAnh()).isEmpty();

        MauSac trang = new MauSac();
        trang.setTenMauSac("Trắng");
        when(anhRepo.findByProduct(7)).thenReturn(List.of(anhEntity("/images/1.png", null, 0), anhEntity("/images/2.png", trang, 1)));
        SanPhamDto moi = service.findById(7);
        assertThat(moi.getImageUrl()).isEqualTo("/images/1.png");
        assertThat(moi.getAnh()).extracting(AnhSanPhamDto::getMau).containsExactly(null, "Trắng");
    }
}
