package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.HoaDonTraHangDto;
import com.vn.test.bshoes.dto.PhieuTraHangDto;
import com.vn.test.bshoes.dto.TaoPhieuTraRequest;
import com.vn.test.bshoes.entity.PhieuTraHang;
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

/** UC-DT-01 — gửi yêu cầu trả hàng. Mock repository, không cần SQL Server. */
class PhieuTraHangTaoPhieuTest {

    private PhieuTraHangRepository repo;
    private TraHangHoaDonReader reader;
    private PhieuTraHangServiceImpl service;

    private static final LocalDateTime NGAY_MUA = LocalDateTime.of(2026, 10, 1, 10, 0);

    @BeforeEach
    void setUp() {
        repo = mock(PhieuTraHangRepository.class);
        reader = mock(TraHangHoaDonReader.class);
        service = new PhieuTraHangServiceImpl(repo, reader,
                mock(com.vn.test.bshoes.repository.SanPhamTraVeRepository.class),
                mock(com.vn.test.bshoes.repository.TraHangKhoWriter.class));
        org.mockito.stubbing.Answer<PhieuTraHang> giaLapIdentity = inv -> {
            PhieuTraHang p = inv.getArgument(0);
            if (p.getId() == null) p.setId(7);
            return p;
        };
        when(repo.save(any(PhieuTraHang.class))).thenAnswer(giaLapIdentity);
        when(repo.saveAndFlush(any(PhieuTraHang.class))).thenAnswer(giaLapIdentity);
        hoaDon(3);
        when(reader.findDong(10)).thenReturn(List.of(
                new DongHoaDon(101, 5, "DUNK-40", "Nike Dunk", new BigDecimal("3190000"), 2, 0),
                new DongHoaDon(102, 6, "DUNK-41", "Nike Dunk", new BigDecimal("3190000"), 1, 1)));
    }

    private void hoaDon(int trangThai) {
        when(reader.findHoaDonByMa("HD010")).thenReturn(Optional.of(
                new HoaDonInfo(10, "HD010", 4, "0911 000 004", "Phạm D", trangThai, NGAY_MUA)));
    }

    private TaoPhieuTraRequest req(Integer idHdct, Integer sl, String lyDo) {
        TaoPhieuTraRequest r = new TaoPhieuTraRequest();
        r.setMaHoaDon("HD010");
        r.setSoDienThoai("0911000004");
        TaoPhieuTraRequest.Dong d = new TaoPhieuTraRequest.Dong();
        d.setIdHoaDonChiTiet(idHdct);
        d.setSoLuong(sl);
        d.setLyDo(lyDo);
        r.setDong(List.of(d));
        return r;
    }

    @Test
    @DisplayName("tra cứu: SĐT không khớp thì báo không tìm thấy (không lộ hóa đơn có thật)")
    void traCuuSaiSdt() {
        assertThatThrownBy(() -> service.traCuuHoaDon("HD010", "0999999999"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Không tìm thấy hóa đơn");
    }

    @Test
    @DisplayName("tra cứu: SĐT so khớp theo chữ số, trả số lượng còn lại và hạn trả hàng")
    void traCuuOk() {
        HoaDonTraHangDto d = service.traCuuHoaDon(" HD010 ", "0911-000-004");
        assertThat(d.isDuocYeuCau()).isTrue();
        assertThat(d.getDong()).extracting(HoaDonTraHangDto.Dong::getConLai).containsExactly(2, 0);
        assertThat(d.getDong().get(0).getHanTraHang()).startsWith("2026-10-31");
    }

    @Test
    @DisplayName("tra cứu: đơn chưa hoàn thành thì không được yêu cầu")
    void traCuuDonChuaHoanThanh() {
        hoaDon(2);
        HoaDonTraHangDto d = service.traCuuHoaDon("HD010", "0911000004");
        assertThat(d.isDuocYeuCau()).isFalse();
        assertThat(d.getLyDoKhongDuoc()).contains("đã hoàn thành");
    }

    @Test
    @DisplayName("tạo phiếu: thành công → mã PT theo id, trạng thái Chờ kiểm tra, chụp sku/giá")
    void taoPhieuOk() {
        hoaDonHoanThanhCach(5);
        TaoPhieuTraRequest r = req(101, 2, "  Sai size ");
        r.setAnh(List.of(ANH));
        PhieuTraHangDto d = service.taoPhieu(r, "KH 0911000004");
        assertThat(d.getMa()).isEqualTo("PT00007");
        assertThat(d.getTrangThai()).isEqualTo(TraHangCodes.TT_CHO_KIEM_TRA);
        assertThat(d.getTrangThaiText()).isEqualTo("Chờ kiểm tra");
        assertThat(d.getMaHoaDon()).isEqualTo("HD010");
        assertThat(d.getDong()).hasSize(1);
        PhieuTraHangDto.Dong l = d.getDong().get(0);
        assertThat(l.getSku()).isEqualTo("DUNK-40");
        assertThat(l.getDonGia()).isEqualByComparingTo("3190000");
        assertThat(l.getSoLuong()).isEqualTo(2);
        assertThat(l.getLyDo()).isEqualTo("Sai size");
        verify(repo).save(any(PhieuTraHang.class));
        verify(repo).saveAndFlush(any(PhieuTraHang.class));
    }

    @Test
    @DisplayName("tạo phiếu: đơn chưa hoàn thành bị từ chối")
    void taoPhieuDonChuaHoanThanh() {
        hoaDon(0);
        assertThatThrownBy(() -> service.taoPhieu(req(101, 1, "x"), "KH"))
                .isInstanceOf(IllegalStateException.class);
        verify(repo, never()).save(any());
    }

    @Test
    @DisplayName("tạo phiếu: không vượt số lượng còn lại (đã trừ phiếu khác)")
    void taoPhieuVuotSoLuong() {
        assertThatThrownBy(() -> service.taoPhieu(req(102, 1, "x"), "KH"))
                .hasMessageContaining("chỉ còn 0");
        assertThatThrownBy(() -> service.taoPhieu(req(101, 3, "x"), "KH"))
                .hasMessageContaining("chỉ còn 2");
        verify(repo, never()).save(any());
    }

    @Test
    @DisplayName("tạo phiếu: dòng không thuộc hóa đơn / số lượng 0 / thiếu lý do đều bị chặn")
    void taoPhieuDuLieuSai() {
        assertThatThrownBy(() -> service.taoPhieu(req(999, 1, "x"), "KH")).hasMessageContaining("không thuộc hóa đơn");
        assertThatThrownBy(() -> service.taoPhieu(req(101, 0, "x"), "KH")).hasMessageContaining("lớn hơn 0");
        assertThatThrownBy(() -> service.taoPhieu(req(101, 1, "   "), "KH")).hasMessageContaining("lý do");
        verify(repo, never()).save(any());
    }

    @Test
    @DisplayName("tạo phiếu: một dòng chọn hai lần bị chặn")
    void taoPhieuTrungDong() {
        TaoPhieuTraRequest r = req(101, 1, "x");
        r.setDong(List.of(r.getDong().get(0), r.getDong().get(0)));
        assertThatThrownBy(() -> service.taoPhieu(r, "KH")).hasMessageContaining("hai lần");
    }

    // ---------- UC-AD-52: trả hàng kèm bằng chứng, lý do chọn sẵn, trong hạn ----------

    private static final String ANH = "/api/uploads/th-123e4567-e89b-12d3-a456-426614174000.jpg";
    private static final String VIDEO = "/api/uploads/th-123e4567-e89b-12d3-a456-426614174001.mp4";

    /** Đơn hoàn thành cách đây {@code soNgay} ngày (hạn trả hàng tính từ ngày hoàn thành). */
    private void hoaDonHoanThanhCach(int soNgay) {
        LocalDateTime ht = LocalDateTime.now().minusDays(soNgay);
        when(reader.findHoaDonByMa("HD010")).thenReturn(Optional.of(
                new HoaDonInfo(10, "HD010", 4, "0911 000 004", "Phạm D", 3, ht.minusDays(3), ht)));
    }

    private TaoPhieuTraRequest traHang(String lyDo, List<String> anh, List<String> video) {
        TaoPhieuTraRequest r = req(101, 1, lyDo);
        r.setAnh(anh);
        r.setVideo(video);
        return r;
    }

    @Test
    @DisplayName("trả hàng: đủ ảnh + video, lý do chọn sẵn, trong hạn → tạo phiếu kèm bằng chứng")
    void traHangOk() {
        hoaDonHoanThanhCach(5);
        PhieuTraHangDto d = service.taoPhieu(traHang("Khác: đế bị bong keo", List.of(ANH), List.of(VIDEO)), "KH");
        assertThat(d.getMa()).isEqualTo("PT00007");
        assertThat(d.getAnh()).containsExactly(ANH);
        assertThat(d.getVideo()).containsExactly(VIDEO);
        assertThat(d.getDong().get(0).getLyDo()).isEqualTo("Khác: đế bị bong keo");
    }

    @Test
    @DisplayName("trả hàng: thiếu ảnh / lý do tự gõ / quá hạn 30 ngày đều không gửi được")
    void traHangBiChan() {
        hoaDonHoanThanhCach(5);
        assertThatThrownBy(() -> service.taoPhieu(traHang("Sai size", List.of(), null), "KH")).hasMessageContaining("ít nhất 1 ảnh");
        assertThatThrownBy(() -> service.taoPhieu(traHang("không thích nữa", List.of(ANH), null), "KH")).hasMessageContaining("Chọn lý do trả hàng");
        hoaDonHoanThanhCach(31);
        assertThatThrownBy(() -> service.taoPhieu(traHang("Sai size", List.of(ANH), null), "KH")).hasMessageContaining("quá hạn đổi trả");
        verify(repo, never()).save(any());
    }

    // ---------- #261 (TC-BH-08-01): nhân viên nhập CSV ----------

    private com.vn.test.bshoes.dto.NhapPhieuTraCsvRequest.Dong dongCsv(String ma, String sku, int sl, String lyDo, String anh) {
        var d = new com.vn.test.bshoes.dto.NhapPhieuTraCsvRequest.Dong();
        d.setMaHoaDon(ma); d.setSku(sku); d.setSoLuong(sl); d.setLyDo(lyDo); d.setAnh(anh);
        return d;
    }

    @Test
    @DisplayName("#261 nhập CSV: gộp theo mã hóa đơn, SKU không phân biệt hoa thường → tạo phiếu; hóa đơn sai / thiếu ảnh báo lỗi riêng")
    void nhapCsv() {
        hoaDonHoanThanhCach(5);
        var req = new com.vn.test.bshoes.dto.NhapPhieuTraCsvRequest();
        req.setDong(List.of(dongCsv(" HD010 ", "dunk-40", 1, "Sai size", ANH),
                dongCsv("HD999", "X", 1, "Sai size", ANH),
                dongCsv("HD010", "DUNK-41", 1, "Sai size", "")));
        var kq = service.nhapCsv(req, "NV01");
        assertThat(kq).hasSize(2);
        // HD010: dòng DUNK-41 đã hết số lượng có thể yêu cầu → cả hóa đơn báo lỗi, không tạo phiếu nửa vời
        assertThat(kq.get(0).maHoaDon()).isEqualTo("HD010");
        assertThat(kq.get(0).loi()).contains("chỉ còn 0");
        assertThat(kq.get(1).loi()).contains("Không tìm thấy hóa đơn HD999");
        verify(repo, never()).save(any());

        req.setDong(List.of(dongCsv("HD010", "dunk-40", 2, "Sai size", ANH + " | " + ANH)));
        kq = service.nhapCsv(req, "NV01");
        assertThat(kq).singleElement().satisfies(k -> {
            assertThat(k.maPhieu()).isEqualTo("PT00007");
            assertThat(k.loi()).isNull();
        });

        req.setDong(List.of(dongCsv("HD010", "DUNK-40", 1, "Sai size", "")));
        assertThat(service.nhapCsv(req, "NV01").get(0).loi()).contains("ít nhất 1 ảnh");
        assertThatThrownBy(() -> service.nhapCsv(new com.vn.test.bshoes.dto.NhapPhieuTraCsvRequest(), "NV01"))
                .hasMessageContaining("không có dòng");
    }

}
