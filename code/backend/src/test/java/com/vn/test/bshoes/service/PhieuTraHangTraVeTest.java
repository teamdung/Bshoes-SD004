package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.SanPhamTraVeDto;
import com.vn.test.bshoes.dto.XuLyTraVeRequest;
import com.vn.test.bshoes.entity.PhieuTraHang;
import com.vn.test.bshoes.entity.PhieuTraHangChiTiet;
import com.vn.test.bshoes.entity.SanPhamTraVe;
import com.vn.test.bshoes.repository.PhieuTraHangRepository;
import com.vn.test.bshoes.repository.SanPhamTraVeRepository;
import com.vn.test.bshoes.repository.TraHangHoaDonReader;
import com.vn.test.bshoes.repository.TraHangKhoWriter;
import com.vn.test.bshoes.service.impl.PhieuTraHangServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** UC-DT-06 — quản lý sản phẩm khách trả về. */
class PhieuTraHangTraVeTest {

    private SanPhamTraVeRepository traVeRepo;
    private TraHangKhoWriter kho;
    private PhieuTraHangServiceImpl service;
    private SanPhamTraVe tv;

    @BeforeEach
    void setUp() {
        traVeRepo = mock(SanPhamTraVeRepository.class);
        kho = mock(TraHangKhoWriter.class);
        service = new PhieuTraHangServiceImpl(mock(PhieuTraHangRepository.class), mock(TraHangHoaDonReader.class), traVeRepo, kho);
        when(traVeRepo.saveAndFlush(any(SanPhamTraVe.class))).thenAnswer(inv -> inv.getArgument(0));

        PhieuTraHang p = new PhieuTraHang();
        p.setId(3);
        p.setMaPhieuTra("PT00003");
        PhieuTraHangChiTiet ct = new PhieuTraHangChiTiet();
        ct.setTenSanPham("Adidas Ultraboost");
        p.addChiTiet(ct);
        tv = new SanPhamTraVe();
        tv.setId(9);
        tv.setPhieuTraHangChiTiet(ct);
        tv.setIdSanPhamChiTiet(11);
        tv.setSku("UB-41");
        tv.setSoLuong(2);
        tv.setTrangThai(TraHangCodes.SPTV_CHO_KIEM_TRA);
        when(traVeRepo.findWithPhieu(9)).thenReturn(Optional.of(tv));
    }

    private XuLyTraVeRequest req(Integer trangThai, String ghiChu) {
        XuLyTraVeRequest r = new XuLyTraVeRequest();
        r.setTrangThai(trangThai);
        r.setGhiChu(ghiChu);
        return r;
    }

    @Test
    @DisplayName("nhập lại kho: cộng tồn đúng số lượng, lưu NV kiểm tra")
    void nhapLaiKho() {
        SanPhamTraVeDto d = service.xuLyTraVe(9, req(TraHangCodes.SPTV_NHAP_LAI_KHO, " Còn mới "), 5);
        verify(kho).congTon(11, 2);
        assertThat(d.getTrangThaiText()).isEqualTo("Nhập lại kho");
        assertThat(d.getIdNvKiemTra()).isEqualTo(5);
        assertThat(d.getGhiChu()).isEqualTo("Còn mới");
        assertThat(d.getMaPhieu()).isEqualTo("PT00003");
        assertThat(d.getTenSanPham()).isEqualTo("Adidas Ultraboost");
    }

    @Test
    @DisplayName("trả nhà máy: không cộng tồn")
    void traNhaMay() {
        SanPhamTraVeDto d = service.xuLyTraVe(9, req(TraHangCodes.SPTV_TRA_NHA_MAY, "Lỗi keo"), 5);
        verify(kho, never()).congTon(anyInt(), anyInt());
        assertThat(d.getTrangThaiText()).isEqualTo("Trả nhà máy");
    }

    @Test
    @DisplayName("đã xử lý thì khóa; trạng thái đích phải là 1 hoặc 2")
    void duLieuSai() {
        assertThatThrownBy(() -> service.xuLyTraVe(9, req(0, null), 5)).hasMessageContaining("Nhập lại kho hoặc Trả nhà máy");
        tv.setTrangThai(TraHangCodes.SPTV_NHAP_LAI_KHO);
        assertThatThrownBy(() -> service.xuLyTraVe(9, req(2, null), 5))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("đã được xử lý");
        assertThatThrownBy(() -> service.xuLyTraVe(99, req(1, null), 5)).hasMessageContaining("không tồn tại");
        verify(kho, never()).congTon(anyInt(), anyInt());
    }
}
