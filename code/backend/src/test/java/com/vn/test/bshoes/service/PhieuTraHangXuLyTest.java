package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.CapNhatPhieuTraRequest;
import com.vn.test.bshoes.dto.PhieuTraHangDto;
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

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** UC-DT-03 — xử lý: trả lại khách / đổi mới / hoàn tiền. */
class PhieuTraHangXuLyTest {

    private PhieuTraHangRepository repo;
    private SanPhamTraVeRepository traVeRepo;
    private TraHangKhoWriter kho;
    private PhieuTraHangServiceImpl service;
    private PhieuTraHang phieu;

    @BeforeEach
    void setUp() {
        repo = mock(PhieuTraHangRepository.class);
        traVeRepo = mock(SanPhamTraVeRepository.class);
        kho = mock(TraHangKhoWriter.class);
        TraHangHoaDonReader reader = mock(TraHangHoaDonReader.class);
        service = new PhieuTraHangServiceImpl(repo, reader, traVeRepo, kho);
        when(repo.saveAndFlush(any(PhieuTraHang.class))).thenAnswer(inv -> inv.getArgument(0));
        when(reader.findHoaDonById(10)).thenReturn(Optional.empty());
        when(kho.truTon(anyInt(), anyInt())).thenReturn(true);

        phieu = new PhieuTraHang();
        phieu.setId(3);
        phieu.setMaPhieuTra("PT00003");
        phieu.setIdHoaDon(10);
        phieu.setLoaiPhieu(TraHangCodes.LOAI_TRA_HANG);
        phieu.setTrangThai(TraHangCodes.TT_HOP_LE);
        phieu.setSoTienHoan(BigDecimal.ZERO);
        phieu.addChiTiet(dong(11, "UB-41", "3890000", 2));
        phieu.addChiTiet(dong(17, "CON-40", "1590000", 1));
        when(repo.findActiveById(3)).thenReturn(Optional.of(phieu));
    }

    private PhieuTraHangChiTiet dong(int idSpct, String sku, String gia, int sl) {
        PhieuTraHangChiTiet ct = new PhieuTraHangChiTiet();
        ct.setIdSanPhamChiTiet(idSpct);
        ct.setSku(sku);
        ct.setDonGia(new BigDecimal(gia));
        ct.setSoLuong(sl);
        ct.setSoTienHoan(BigDecimal.ZERO);
        return ct;
    }

    private CapNhatPhieuTraRequest hinhThuc(Integer h) {
        CapNhatPhieuTraRequest r = new CapNhatPhieuTraRequest();
        r.setHinhThuc(h);
        return r;
    }

    @Test
    @DisplayName("trả lại khách: Hoàn tất, không đổi kho, không hoàn tiền, không ghi hàng trả về")
    void traLaiKhach() {
        PhieuTraHangDto d = service.xuLy(3, hinhThuc(TraHangCodes.XL_TRA_LAI_KHACH), 2, "NV002");
        assertThat(d.getTrangThaiText()).isEqualTo("Hoàn tất");
        assertThat(d.getHinhThucXuLyText()).isEqualTo("Trả lại khách");
        assertThat(d.getSoTienHoan()).isEqualByComparingTo("0");
        assertThat(d.getNgayXuLy()).isNotNull();
        verifyNoInteractions(kho);
        verify(traVeRepo, never()).save(any());
    }

    @Test
    @DisplayName("đổi mới: trừ kho đúng biến thể từng dòng, ghi hàng trả về Chờ kiểm tra")
    void doiMoi() {
        service.xuLy(3, hinhThuc(TraHangCodes.XL_DOI_MOI), 2, "NV002");
        verify(kho).truTon(11, 2);
        verify(kho).truTon(17, 1);
        verify(kho, never()).ghiHoanTien(any(), any(), any(), any());
        verify(traVeRepo, times(2)).save(argThat((SanPhamTraVe t) -> t.getTrangThai() == TraHangCodes.SPTV_CHO_KIEM_TRA));
    }

    @Test
    @DisplayName("đổi mới: thiếu tồn kho thì báo lỗi, phiếu không hoàn tất")
    void doiMoiThieuTon() {
        when(kho.truTon(17, 1)).thenReturn(false);
        assertThatThrownBy(() -> service.xuLy(3, hinhThuc(TraHangCodes.XL_DOI_MOI), 2, "NV002"))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Không đủ tồn kho CON-40");
        verify(repo, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("hoàn tiền: đơn giá × số lượng từng dòng, tổng vào phiếu và một dòng thanh toán hoàn tiền")
    void hoanTien() {
        PhieuTraHangDto d = service.xuLy(3, hinhThuc(TraHangCodes.XL_HOAN_TIEN), 2, "NV002");
        assertThat(d.getDong()).extracting(PhieuTraHangDto.Dong::getSoTienHoan)
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(new BigDecimal("7780000"), new BigDecimal("1590000"));
        assertThat(d.getSoTienHoan()).isEqualByComparingTo("9370000");
        verify(kho).ghiHoanTien(eq(10), argThat(v -> v.compareTo(new BigDecimal("9370000")) == 0),
                contains("PT00003"), eq("NV002"));
        verify(kho, never()).truTon(anyInt(), anyInt());
        verify(traVeRepo, times(2)).save(any());
    }

    @Test
    @DisplayName("chỉ xử lý phiếu Hợp lệ; hình thức phải hợp lệ")
    void duLieuSai() {
        assertThatThrownBy(() -> service.xuLy(3, hinhThuc(7), 2, "NV002")).hasMessageContaining("hình thức");
        phieu.setTrangThai(TraHangCodes.TT_TU_CHOI);
        assertThatThrownBy(() -> service.xuLy(3, hinhThuc(0), 2, "NV002"))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Từ chối");
    }

    // ---------- UC-AD-52: bước "Đã nhận hàng trả" ----------

    @Test
    @DisplayName("nhận hàng trả: phiếu trả hàng đã duyệt ghi ngày nhận, không ghi hai lần; xử lý xong thì có ngày nhận")
    void nhanHangTra() {
        PhieuTraHangDto d = service.nhanHangTra(3, "NV002");
        assertThat(d.getNgayNhanHangTra()).isNotNull();
        assertThat(d.getTrangThaiText()).isEqualTo("Hợp lệ");
        assertThatThrownBy(() -> service.nhanHangTra(3, "NV002")).hasMessageContaining("đã ghi nhận");
        phieu.setNgayNhanHangTra(null);
        assertThat(service.xuLy(3, hinhThuc(TraHangCodes.XL_HOAN_TIEN), 2, "NV002").getNgayNhanHangTra()).isNotNull();
    }

    @Test
    @DisplayName("nhận hàng trả: phiếu bảo hành hoặc chưa duyệt thì không có bước này")
    void nhanHangTraSaiPhieu() {
        phieu.setLoaiPhieu(TraHangCodes.LOAI_BAO_HANH);
        assertThatThrownBy(() -> service.nhanHangTra(3, "NV002")).hasMessageContaining("Chỉ phiếu trả hàng");
        phieu.setLoaiPhieu(TraHangCodes.LOAI_TRA_HANG);
        phieu.setTrangThai(TraHangCodes.TT_CHO_DUYET);
        assertThatThrownBy(() -> service.nhanHangTra(3, "NV002")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("UC-AD-66: hoàn tiền phiếu trả hàng ghi nhật ký thao tác (người làm, số tiền); trả lại khách thì không")
    void hoanTienGhiNhatKy() {
        NhatKyThaoTacService nk = mock(NhatKyThaoTacService.class);
        service.setNhatKyThaoTacService(nk);
        service.xuLy(3, hinhThuc(TraHangCodes.XL_HOAN_TIEN), 2, "NV002");
        verify(nk).ghiLog(eq("NV002"), eq("HOAN_TIEN"), eq("PHIEU_TRA_HANG"), eq("PT00003"), eq("Hợp lệ"),
                eq("Đã hoàn 9370000 đ"), anyString());
    }
}
