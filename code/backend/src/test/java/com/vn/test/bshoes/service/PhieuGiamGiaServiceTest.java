package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.PhieuGiamGiaDto;
import com.vn.test.bshoes.entity.PhieuGiamGia;
import com.vn.test.bshoes.repository.PhieuGiamGiaRepository;
import com.vn.test.bshoes.service.impl.PhieuGiamGiaServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** UC-AD-15: thêm / sửa phiếu giảm giá trên CSDL mới (ma_phieu_giam, ngay_tao, ngay_cap_nhat NOT NULL; kết thúc > bắt đầu). */
class PhieuGiamGiaServiceTest {

    private PhieuGiamGiaRepository repo;
    private PhieuGiamGiaServiceImpl service;
    /** Mã phiếu tại từng lần save — kiểm tra không bao giờ lưu mã NULL. */
    private final List<String> maKhiLuu = new ArrayList<>();

    @BeforeEach
    void setUp() {
        repo = mock(PhieuGiamGiaRepository.class);
        service = new PhieuGiamGiaServiceImpl(repo);
        when(repo.save(any(PhieuGiamGia.class))).thenAnswer(inv -> {
            PhieuGiamGia e = inv.getArgument(0);
            maKhiLuu.add(e.getMaPhieuGiam());
            if (e.getNgayTao() == null || e.getNgayCapNhat() == null) maKhiLuu.add(null);   // cột NOT NULL
            if (e.getId() == null) e.setId(42);
            return e;
        });
    }

    private static PhieuGiamGiaDto phieu(String batDau, String ketThuc) {
        PhieuGiamGiaDto d = new PhieuGiamGiaDto();
        d.setTen("Giảm 10%");
        d.setLoai(0);
        d.setGiaTri(BigDecimal.TEN);
        d.setSoLuong(50);
        d.setBatDau(batDau);
        d.setKetThuc(ketThuc);
        return d;
    }

    @Test
    void themMoi_khongLuuMaNull_boTrongThiTuSinhVC() {
        // #186: bỏ trống mã → hệ thống sinh VC-XXXXXX (lưu 1 lần, không còn mã tạm TMP → PGG<id>)
        PhieuGiamGiaDto r = service.create(phieu("2026-01-01", "2026-12-31"));
        assertThat(maKhiLuu).doesNotContainNull();
        assertThat(maKhiLuu.get(0)).matches("VC-[A-Z0-9]{6}");
        assertThat(r.getMa()).isEqualTo(maKhiLuu.get(0));
    }

    @Test
    void ngayKetThucKhongSauNgayBatDau_bi400() {
        assertThatThrownBy(() -> service.create(phieu("2026-12-31", "2026-01-01")))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("kết thúc");
        assertThatThrownBy(() -> service.create(phieu("2026-05-01", "2026-05-01")))
                .isInstanceOf(IllegalArgumentException.class);
        verify(repo, never()).save(any());
    }

    @Test
    void thieuNgay_thieuTen_giaTriSai_bi400() {
        assertThatThrownBy(() -> service.create(phieu(null, "2026-12-31"))).isInstanceOf(IllegalArgumentException.class);
        PhieuGiamGiaDto khongTen = phieu("2026-01-01", "2026-12-31");
        khongTen.setTen(" ");
        assertThatThrownBy(() -> service.create(khongTen)).isInstanceOf(IllegalArgumentException.class);
        PhieuGiamGiaDto quaTram = phieu("2026-01-01", "2026-12-31");
        quaTram.setGiaTri(BigDecimal.valueOf(120));
        assertThatThrownBy(() -> service.create(quaTram)).hasMessageContaining("100%");
        PhieuGiamGiaDto bang0 = phieu("2026-01-01", "2026-12-31");
        bang0.setGiaTri(BigDecimal.ZERO);
        assertThatThrownBy(() -> service.create(bang0)).isInstanceOf(IllegalArgumentException.class);
        verify(repo, never()).save(any());
    }

    @Test
    void suaPhieu_cungKiemTraNgay() {
        PhieuGiamGia cu = new PhieuGiamGia();
        cu.setId(7);
        cu.setMaPhieuGiam("SALE10");
        cu.setNgayTao(java.time.Instant.parse("2026-01-01T00:00:00Z"));
        when(repo.findById(7)).thenReturn(java.util.Optional.of(cu));
        PhieuGiamGiaDto d = phieu("2026-12-31", "2026-01-01");
        d.setId(7);
        assertThatThrownBy(() -> service.update(d)).isInstanceOf(IllegalArgumentException.class);
        d.setBatDau("2026-01-01");
        d.setKetThuc("2026-12-31");
        d.setGiaTri(BigDecimal.valueOf(15));
        assertThat(service.update(d).getGiaTri()).isEqualByComparingTo("15");
        assertThat(service.update(d).getMa()).isEqualTo("SALE10");
    }
}
