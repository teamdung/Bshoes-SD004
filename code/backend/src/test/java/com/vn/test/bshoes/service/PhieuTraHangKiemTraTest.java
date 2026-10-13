package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.CapNhatPhieuTraRequest;
import com.vn.test.bshoes.dto.PhieuTraHangDto;
import com.vn.test.bshoes.entity.PhieuTraHang;
import com.vn.test.bshoes.entity.PhieuTraHangChiTiet;
import com.vn.test.bshoes.repository.PhieuTraHangRepository;
import com.vn.test.bshoes.repository.TraHangHoaDonReader;
import com.vn.test.bshoes.repository.TraHangHoaDonReader.DongHoaDon;
import com.vn.test.bshoes.repository.TraHangHoaDonReader.HoaDonInfo;
import com.vn.test.bshoes.service.impl.PhieuTraHangServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** UC-DT-04 — nhân viên kiểm tra điều kiện trả / bảo hành. */
class PhieuTraHangKiemTraTest {

    private static final LocalDateTime NGAY_MUA = LocalDateTime.of(2026, 1, 10, 9, 0);

    private PhieuTraHangRepository repo;
    private TraHangHoaDonReader reader;
    private PhieuTraHangServiceImpl service;
    private PhieuTraHang phieu;

    @BeforeEach
    void setUp() {
        repo = mock(PhieuTraHangRepository.class);
        reader = mock(TraHangHoaDonReader.class);
        service = new PhieuTraHangServiceImpl(repo, reader,
                mock(com.vn.test.bshoes.repository.SanPhamTraVeRepository.class),
                mock(com.vn.test.bshoes.repository.TraHangKhoWriter.class));
        when(repo.saveAndFlush(any(PhieuTraHang.class))).thenAnswer(inv -> inv.getArgument(0));
        when(reader.findHoaDonById(10)).thenReturn(Optional.of(
                new HoaDonInfo(10, "HD010", 4, "0911000004", "Phạm D", 3, NGAY_MUA)));
        // dòng 101: bảo hành 12 tháng, dòng 102: bảo hành 6 tháng
        when(reader.findDong(10)).thenReturn(List.of(
                new DongHoaDon(101, 5, "UB-41", "Ultraboost", new BigDecimal("3890000"), 1, 1, 12),
                new DongHoaDon(102, 17, "CON-40", "Converse", new BigDecimal("1590000"), 1, 1, 6)));
        phieu = phieu(TraHangCodes.LOAI_BAO_HANH, NGAY_MUA.plusMonths(3), 101);
    }

    private PhieuTraHang phieu(int loai, LocalDateTime ngayYeuCau, Integer... idHdct) {
        PhieuTraHang p = new PhieuTraHang();
        p.setId(3);
        p.setMaPhieuTra("BH00003");
        p.setIdHoaDon(10);
        p.setLoaiPhieu(loai);
        p.setNgayYeuCau(ngayYeuCau);
        p.setTrangThai(TraHangCodes.TT_CHO_KIEM_TRA);
        p.setSoTienHoan(BigDecimal.ZERO);
        for (Integer id : idHdct) {
            PhieuTraHangChiTiet ct = new PhieuTraHangChiTiet();
            ct.setIdHoaDonChiTiet(id);
            ct.setSoLuong(1);
            p.addChiTiet(ct);
        }
        when(repo.findActiveById(3)).thenReturn(Optional.of(p));
        return p;
    }

    private CapNhatPhieuTraRequest dat(Boolean dat, String ghiChu) {
        CapNhatPhieuTraRequest r = new CapNhatPhieuTraRequest();
        r.setDatDieuKien(dat);
        r.setGhiChu(ghiChu);
        return r;
    }

    @Test
    @DisplayName("kiểm tra: ghi kết quả, người kiểm tra, chuyển sang Chờ duyệt")
    void kiemTraOk() {
        PhieuTraHangDto d = service.kiemTra(3, dat(true, "  Lỗi keo do nhà sản xuất "), 5, "NV005");
        assertThat(d.getTrangThai()).isEqualTo(TraHangCodes.TT_CHO_DUYET);
        assertThat(d.getDatDieuKien()).isTrue();
        assertThat(d.getTrongHan()).isTrue();
        assertThat(d.getGhiChuKiemTra()).isEqualTo("Lỗi keo do nhà sản xuất");
        assertThat(d.getIdNvKiemTra()).isEqualTo(5);
        assertThat(d.getNgayKiemTra()).isNotNull();
        assertThat(phieu.getNguoiCapNhat()).isEqualTo("NV005");
    }

    @Test
    @DisplayName("bảo hành: một dòng quá hạn (6 tháng) thì cả phiếu không trong hạn")
    void baoHanhQuaHanMotDong() {
        phieu(TraHangCodes.LOAI_BAO_HANH, NGAY_MUA.plusMonths(7), 101, 102);
        assertThat(service.kiemTra(3, dat(true, null), 5, "NV005").getTrongHan()).isFalse();
    }

    @Test
    @DisplayName("trả hàng: trong hạn nếu khách gửi trong 30 ngày, tính theo ngày yêu cầu")
    void traHangHan30Ngay() {
        phieu(TraHangCodes.LOAI_TRA_HANG, NGAY_MUA.plusDays(30), 101);
        assertThat(service.kiemTra(3, dat(false, null), 5, "NV005").getTrongHan()).isTrue();
        phieu(TraHangCodes.LOAI_TRA_HANG, NGAY_MUA.plusDays(31), 101);
        assertThat(service.kiemTra(3, dat(true, null), 5, "NV005").getTrongHan()).isFalse();
    }

    @Test
    @DisplayName("kiểm tra: bắt buộc chọn đạt / không đạt")
    void thieuKetQua() {
        assertThatThrownBy(() -> service.kiemTra(3, dat(null, "x"), 5, "NV005"))
                .hasMessageContaining("đạt hay không đạt");
        verify(repo, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("kiểm tra: phiếu không ở Chờ kiểm tra bị chặn")
    void saiTrangThai() {
        phieu.setTrangThai(TraHangCodes.TT_CHO_DUYET);
        assertThatThrownBy(() -> service.kiemTra(3, dat(true, null), 5, "NV005"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Chờ duyệt");
    }

    @Test
    @DisplayName("phiếu không tồn tại")
    void khongTonTai() {
        assertThatThrownBy(() -> service.kiemTra(99, dat(true, null), 5, "NV005"))
                .hasMessageContaining("không tồn tại");
    }
}
