package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.PhieuTraHangDto;
import com.vn.test.bshoes.entity.PhieuTraHang;
import com.vn.test.bshoes.repository.PhieuTraHangRepository;
import com.vn.test.bshoes.repository.TraHangHoaDonReader;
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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** UC-DT-02 — khách theo dõi xử lý yêu cầu. */
class PhieuTraHangTheoDoiTest {

    private PhieuTraHangRepository repo;
    private TraHangHoaDonReader reader;
    private PhieuTraHangServiceImpl service;

    @BeforeEach
    void setUp() {
        repo = mock(PhieuTraHangRepository.class);
        reader = mock(TraHangHoaDonReader.class);
        service = new PhieuTraHangServiceImpl(repo, reader,
                mock(com.vn.test.bshoes.repository.SanPhamTraVeRepository.class),
                mock(com.vn.test.bshoes.repository.TraHangKhoWriter.class));
        HoaDonInfo hd = new HoaDonInfo(10, "HD010", 4, "0911000004", "Phạm D", 3, LocalDateTime.now());
        when(reader.findHoaDonByMa("HD010")).thenReturn(Optional.of(hd));
        when(reader.findHoaDonById(10)).thenReturn(Optional.of(hd));
        when(repo.findByHoaDon(10)).thenReturn(List.of(phieu(9, "BH00009", TraHangCodes.TT_TU_CHOI), phieu(8, "PT00008", TraHangCodes.TT_HOP_LE)));
        when(repo.findByMa("PT00008")).thenReturn(Optional.of(phieu(8, "PT00008", TraHangCodes.TT_HOP_LE)));
    }

    private PhieuTraHang phieu(int id, String ma, int trangThai) {
        PhieuTraHang p = new PhieuTraHang();
        p.setId(id);
        p.setMaPhieuTra(ma);
        p.setIdHoaDon(10);
        p.setLoaiPhieu(ma.startsWith("BH") ? 1 : 0);
        p.setTrangThai(trangThai);
        p.setSoTienHoan(BigDecimal.ZERO);
        p.setGhiChuDuyet("Sản phẩm đã qua sử dụng");
        return p;
    }

    @Test
    @DisplayName("danh sách: trả các phiếu của hóa đơn kèm nhãn trạng thái")
    void danhSach() {
        List<PhieuTraHangDto> ds = service.danhSachCuaKhach("HD010", "0911000004");
        assertThat(ds).extracting(PhieuTraHangDto::getMa).containsExactly("BH00009", "PT00008");
        assertThat(ds).extracting(PhieuTraHangDto::getTrangThaiText).containsExactly("Từ chối", "Hợp lệ");
        assertThat(ds.get(0).getGhiChuDuyet()).isEqualTo("Sản phẩm đã qua sử dụng");
    }

    @Test
    @DisplayName("danh sách: SĐT sai bị chặn")
    void danhSachSaiSdt() {
        assertThatThrownBy(() -> service.danhSachCuaKhach("HD010", "0900000000"))
                .hasMessageContaining("Không tìm thấy hóa đơn");
    }

    @Test
    @DisplayName("chi tiết: đúng mã phiếu + SĐT của hóa đơn thì xem được")
    void chiTietOk() {
        PhieuTraHangDto d = service.chiTietCuaKhach("PT00008", "0911.000.004");
        assertThat(d.getMaHoaDon()).isEqualTo("HD010");
        assertThat(d.getTrangThaiText()).isEqualTo("Hợp lệ");
    }

    @Test
    @DisplayName("chi tiết: SĐT khác hoặc mã không tồn tại → cùng một thông báo")
    void chiTietKhongLoThongTin() {
        assertThatThrownBy(() -> service.chiTietCuaKhach("PT00008", "0900000000"))
                .hasMessage("Không tìm thấy phiếu khớp mã và số điện thoại.");
        assertThatThrownBy(() -> service.chiTietCuaKhach("PT99999", "0911000004"))
                .hasMessage("Không tìm thấy phiếu khớp mã và số điện thoại.");
    }
}
