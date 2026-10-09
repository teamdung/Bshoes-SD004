package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.CapNhatPhieuTraRequest;
import com.vn.test.bshoes.dto.PhieuTraHangDto;
import com.vn.test.bshoes.entity.PhieuTraHang;
import com.vn.test.bshoes.repository.PhieuTraHangRepository;
import com.vn.test.bshoes.repository.SanPhamTraVeRepository;
import com.vn.test.bshoes.repository.TraHangHoaDonReader;
import com.vn.test.bshoes.repository.TraHangKhoWriter;
import com.vn.test.bshoes.service.impl.PhieuTraHangServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** UC-DT-05 — duyệt yêu cầu trả / bảo hành. */
class PhieuTraHangDuyetTest {

    private PhieuTraHangRepository repo;
    private PhieuTraHangServiceImpl service;
    private PhieuTraHang phieu;

    @BeforeEach
    void setUp() {
        repo = mock(PhieuTraHangRepository.class);
        TraHangHoaDonReader reader = mock(TraHangHoaDonReader.class);
        service = new PhieuTraHangServiceImpl(repo, reader, mock(SanPhamTraVeRepository.class), mock(TraHangKhoWriter.class));
        when(repo.saveAndFlush(any(PhieuTraHang.class))).thenAnswer(inv -> inv.getArgument(0));
        when(reader.findHoaDonById(10)).thenReturn(Optional.empty());
        phieu = new PhieuTraHang();
        phieu.setId(3);
        phieu.setMaPhieuTra("PT00003");
        phieu.setIdHoaDon(10);
        phieu.setLoaiPhieu(TraHangCodes.LOAI_TRA_HANG);
        phieu.setTrangThai(TraHangCodes.TT_CHO_DUYET);
        phieu.setDatDieuKien(true);
        phieu.setTrongHan(true);
        phieu.setSoTienHoan(BigDecimal.ZERO);
        when(repo.findActiveById(3)).thenReturn(Optional.of(phieu));
    }

    private CapNhatPhieuTraRequest kq(Boolean ketQua, String ghiChu) {
        CapNhatPhieuTraRequest r = new CapNhatPhieuTraRequest();
        r.setKetQua(ketQua);
        r.setGhiChu(ghiChu);
        return r;
    }

    @Test
    @DisplayName("chấp nhận: Chờ duyệt → Hợp lệ, lưu NV duyệt và ngày duyệt")
    void chapNhan() {
        PhieuTraHangDto d = service.duyet(3, kq(true, null), 2, "NV002");
        assertThat(d.getTrangThai()).isEqualTo(TraHangCodes.TT_HOP_LE);
        assertThat(d.getKetQuaDuyet()).isTrue();
        assertThat(d.getIdNvDuyet()).isEqualTo(2);
        assertThat(d.getNgayDuyet()).isNotNull();
        assertThat(phieu.getNguoiCapNhat()).isEqualTo("NV002");
    }

    @Test
    @DisplayName("chấp nhận bị chặn khi sản phẩm không đạt điều kiện hoặc quá hạn")
    void chapNhanKhiKhongDat() {
        phieu.setDatDieuKien(false);
        assertThatThrownBy(() -> service.duyet(3, kq(true, null), 2, "NV002"))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("không đạt điều kiện");
        phieu.setDatDieuKien(true);
        phieu.setTrongHan(false);
        assertThatThrownBy(() -> service.duyet(3, kq(true, null), 2, "NV002"))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("quá hạn");
        verify(repo, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("từ chối: bắt buộc lý do; có lý do → Từ chối")
    void tuChoi() {
        assertThatThrownBy(() -> service.duyet(3, kq(false, "  "), 2, "NV002"))
                .hasMessageContaining("lý do từ chối");
        PhieuTraHangDto d = service.duyet(3, kq(false, "Sản phẩm đã qua sử dụng"), 2, "NV002");
        assertThat(d.getTrangThaiText()).isEqualTo("Từ chối");
        assertThat(d.getGhiChuDuyet()).isEqualTo("Sản phẩm đã qua sử dụng");
        assertThat(d.getKetQuaDuyet()).isFalse();
    }

    @Test
    @DisplayName("phải chọn kết quả; phiếu chưa kiểm tra không duyệt được")
    void duLieuSai() {
        assertThatThrownBy(() -> service.duyet(3, kq(null, "x"), 2, "NV002")).hasMessageContaining("chấp nhận hoặc từ chối");
        phieu.setTrangThai(TraHangCodes.TT_CHO_KIEM_TRA);
        assertThatThrownBy(() -> service.duyet(3, kq(true, null), 2, "NV002"))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Chờ kiểm tra");
    }
}
