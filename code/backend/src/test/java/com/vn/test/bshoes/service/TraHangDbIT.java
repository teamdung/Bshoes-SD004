package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.CapNhatPhieuTraRequest;
import com.vn.test.bshoes.dto.HoaDonTraHangDto;
import com.vn.test.bshoes.dto.PhieuTraHangDto;
import com.vn.test.bshoes.dto.TaoPhieuTraRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Test tích hợp module đổi trả trên SQL Server thật, CSDL tạo từ code/sqlBshoes.sql.
 * Mặc định bỏ qua; chạy bằng:
 *   ./mvnw test -Dtest=TraHangDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_UCDT_Test
 * Mỗi test rollback nên chạy lại nhiều lần không làm bẩn dữ liệu seed.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_UCDT_Test};encrypt=true;trustServerCertificate=true",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class TraHangDbIT {

    @Autowired PhieuTraHangService service;
    @Autowired JdbcTemplate jdbc;

    /** UC-AD-52: trả hàng chỉ gửi được trong 30 ngày từ ngày hoàn thành — seed HD004 hoàn thành từ 06/2026 nên dời về 3 ngày trước. */
    @org.junit.jupiter.api.BeforeEach
    void hoanThanhGanDay() {
        jdbc.update("UPDATE lich_su_hoa_don SET thoi_gian_thay_doi = DATEADD(DAY, -3, GETDATE()) "
                + "WHERE trang_thai_moi = 3 AND id_hoa_don = 4");
    }

    /** Mã hóa đơn sinh theo ngày giờ tạo (MaHoaDon): hóa đơn mẫu HD001…HD005 là id 1…5. */
    private String maHd(int id) {
        return jdbc.queryForObject("SELECT ma_hoa_don FROM hoa_don WHERE id_hoa_don = ?", String.class, id);
    }

    private TaoPhieuTraRequest req(String ma, String sdt, int loai, int idHdct, int sl) {
        TaoPhieuTraRequest r = new TaoPhieuTraRequest();
        r.setMaHoaDon(ma);
        r.setSoDienThoai(sdt);
        r.setLoaiPhieu(loai);
        TaoPhieuTraRequest.Dong d = new TaoPhieuTraRequest.Dong();
        d.setIdHoaDonChiTiet(idHdct);
        d.setSoLuong(sl);
        // UC-AD-52: trả hàng cần lý do chọn sẵn + ít nhất 1 ảnh; bảo hành ghi lý do tự do
        d.setLyDo(loai == TraHangCodes.LOAI_TRA_HANG ? "Lỗi sản phẩm" : "Test tích hợp");
        r.setDong(List.of(d));
        if (loai == TraHangCodes.LOAI_TRA_HANG) r.setAnh(List.of("/api/uploads/th-123e4567-e89b-12d3-a456-426614174000.jpg"));
        return r;
    }

    @Test
    @DisplayName("UC-DT-01: tra cứu HD004 → 3 dòng, còn lại đủ; HD001 dòng đã hoàn tiền → còn 0")
    void traCuuSeed() {
        HoaDonTraHangDto hd4 = service.traCuuHoaDon(maHd(4), "0911000004");
        assertThat(hd4.isDuocYeuCau()).isTrue();
        assertThat(hd4.getDong()).hasSize(3).allMatch(l -> l.getConLai() == 1);
        HoaDonTraHangDto hd1 = service.traCuuHoaDon(maHd(1), "0911000001");
        assertThat(hd1.getDong().get(0).getConLai()).isZero();
    }

    @Test
    @DisplayName("UC-DT-01: tạo phiếu ghi đủ phiếu + chi tiết, lần hai cùng dòng bị chặn")
    void taoPhieuGhiDb() {
        PhieuTraHangDto d = service.taoPhieu(req(maHd(4), "0911000004", 0, 5, 1), "KH 0911000004");
        assertThat(d.getMa()).startsWith("PT");
        Integer tt = jdbc.queryForObject(
                "SELECT trang_thai FROM phieu_tra_hang WHERE ma_phieu_tra = ?", Integer.class, d.getMa());
        assertThat(tt).isZero();
        String sku = jdbc.queryForObject(
                "SELECT ct.sku FROM phieu_tra_hang_chi_tiet ct JOIN phieu_tra_hang p ON p.id_phieu_tra_hang = ct.id_phieu_tra_hang WHERE p.ma_phieu_tra = ?",
                String.class, d.getMa());
        assertThat(sku).isEqualTo("UB-BLK-41");
        assertThatThrownBy(() -> service.taoPhieu(req(maHd(4), "0911000004", 1, 5, 1), "KH"))
                .hasMessageContaining("chỉ còn 0");
    }

    @Test
    @DisplayName("UC-DT-02: khách xem phiếu seed PT001 (HD001) và phiếu vừa tạo")
    void theoDoi() {
        PhieuTraHangDto seed = service.chiTietCuaKhach("PT001", "0911000001");
        assertThat(seed.getTrangThaiText()).isEqualTo("Hoàn tất");
        assertThat(seed.getHinhThucXuLyText()).isEqualTo("Hoàn tiền");
        assertThat(seed.getDong()).hasSize(1);

        PhieuTraHangDto moi = service.taoPhieu(req(maHd(4), "0911000004", 1, 6, 1), "KH");
        assertThat(service.danhSachCuaKhach(maHd(4), "0911000004"))
                .extracting(PhieuTraHangDto::getMa).contains(moi.getMa());
        assertThatThrownBy(() -> service.chiTietCuaKhach(moi.getMa(), "0911000001"))
                .hasMessageContaining("Không tìm thấy phiếu");
    }

    @Test
    @DisplayName("UC-DT-04: kiểm tra phiếu mới → Chờ duyệt, trong hạn, lưu NV kiểm tra")
    void kiemTra() {
        PhieuTraHangDto moi = service.taoPhieu(req(maHd(4), "0911000004", 1, 7, 1), "KH");
        CapNhatPhieuTraRequest r = new CapNhatPhieuTraRequest();
        r.setDatDieuKien(true);
        r.setGhiChu("Bong keo");
        PhieuTraHangDto d = service.kiemTra(moi.getId(), r, 4, "NV004");
        assertThat(d.getTrangThaiText()).isEqualTo("Chờ duyệt");
        Integer nv = jdbc.queryForObject(
                "SELECT id_nv_kiem_tra FROM phieu_tra_hang WHERE id_phieu_tra_hang = ? AND trong_han = 1 AND trang_thai = 1",
                Integer.class, moi.getId());
        assertThat(nv).isEqualTo(4);
        assertThat(service.danhSach(TraHangCodes.TT_CHO_DUYET, null)).extracting(PhieuTraHangDto::getMa).contains(moi.getMa());
    }

    private PhieuTraHangDto taoVaKiemTra(int idHdct, boolean dat) {
        PhieuTraHangDto moi = service.taoPhieu(req(maHd(4), "0911000004", 0, idHdct, 1), "KH");
        CapNhatPhieuTraRequest r = new CapNhatPhieuTraRequest();
        r.setDatDieuKien(dat);
        return service.kiemTra(moi.getId(), r, 4, "NV004");
    }

    private CapNhatPhieuTraRequest duyet(boolean ketQua, String ghiChu) {
        CapNhatPhieuTraRequest r = new CapNhatPhieuTraRequest();
        r.setKetQua(ketQua);
        r.setGhiChu(ghiChu);
        return r;
    }

    @Test
    @DisplayName("UC-DT-05: chấp nhận → Hợp lệ; không đạt chỉ từ chối được, từ chối trả lại số lượng cho khách")
    void duyetVaTuChoi() {
        PhieuTraHangDto ok = service.duyet(taoVaKiemTra(5, true).getId(), duyet(true, null), 2, "NV002");
        assertThat(jdbc.queryForObject("SELECT trang_thai FROM phieu_tra_hang WHERE id_phieu_tra_hang = ?",
                Integer.class, ok.getId())).isEqualTo(TraHangCodes.TT_HOP_LE);

        PhieuTraHangDto khongDat = taoVaKiemTra(6, false);
        assertThatThrownBy(() -> service.duyet(khongDat.getId(), duyet(true, null), 2, "NV002"))
                .isInstanceOf(IllegalStateException.class);
        service.duyet(khongDat.getId(), duyet(false, "Đế mòn do sử dụng"), 2, "NV002");
        // phiếu bị từ chối không còn giữ số lượng → khách gửi lại được
        assertThat(service.traCuuHoaDon(maHd(4), "0911000004").getDong())
                .filteredOn(l -> l.getIdHoaDonChiTiet() == 6).singleElement()
                .extracting(HoaDonTraHangDto.Dong::getConLai).isEqualTo(1);
    }

    private Integer ton(int idSpct) {
        return jdbc.queryForObject("SELECT so_luong_ton FROM san_pham_chi_tiet WHERE id_san_pham_chi_tiet = ?", Integer.class, idSpct);
    }

    private PhieuTraHangDto hopLe(int idHdct) {
        return service.duyet(taoVaKiemTra(idHdct, true).getId(), duyet(true, null), 2, "NV002");
    }

    private CapNhatPhieuTraRequest xuLy(int hinhThuc) {
        CapNhatPhieuTraRequest r = new CapNhatPhieuTraRequest();
        r.setHinhThuc(hinhThuc);
        return r;
    }

    @Test
    @DisplayName("UC-DT-03: hoàn tiền ghi thanh_toan_hoa_don trạng thái 3 + hàng trả về; kho không đổi")
    void xuLyHoanTien() {
        int tonTruoc = ton(11);
        PhieuTraHangDto d = service.xuLy(hopLe(5).getId(), xuLy(TraHangCodes.XL_HOAN_TIEN), 2, "NV002");
        assertThat(d.getSoTienHoan()).isEqualByComparingTo("3890000");
        assertThat(d.getTrangThaiText()).isEqualTo("Hoàn tất");
        java.math.BigDecimal hoan = jdbc.queryForObject(
                "SELECT so_tien FROM thanh_toan_hoa_don WHERE id_hoa_don = 4 AND trang_thai = 3 AND ghi_chu LIKE ?",
                java.math.BigDecimal.class, "%" + d.getMa());
        assertThat(hoan).isEqualByComparingTo("3890000");
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM san_pham_tra_ve tv JOIN phieu_tra_hang_chi_tiet ct ON ct.id_phieu_tra_hang_chi_tiet = tv.id_phieu_tra_hang_chi_tiet "
                        + "WHERE ct.id_phieu_tra_hang = ? AND tv.trang_thai = 0", Integer.class, d.getId())).isEqualTo(1);
        assertThat(ton(11)).isEqualTo(tonTruoc);
    }

    @Test
    @DisplayName("UC-DT-03: đổi mới trừ 1 tồn kho của đúng biến thể đã mua")
    void xuLyDoiMoi() {
        int tonTruoc = ton(12);
        service.xuLy(hopLe(6).getId(), xuLy(TraHangCodes.XL_DOI_MOI), 2, "NV002");
        assertThat(ton(12)).isEqualTo(tonTruoc - 1);
    }

    @Test
    @DisplayName("UC-DT-06: hàng trả về sau hoàn tiền → nhập lại kho cộng tồn, xử lý lần hai bị chặn")
    void sanPhamTraVe() {
        service.xuLy(hopLe(7).getId(), xuLy(TraHangCodes.XL_HOAN_TIEN), 2, "NV002");
        var cho = service.danhSachTraVe(TraHangCodes.SPTV_CHO_KIEM_TRA);
        assertThat(cho).extracting(com.vn.test.bshoes.dto.SanPhamTraVeDto::getSku).contains("CON-WHT-40");
        var tv = cho.stream().filter(x -> x.getSku().equals("CON-WHT-40")).findFirst().orElseThrow();

        int tonTruoc = ton(17);
        com.vn.test.bshoes.dto.XuLyTraVeRequest r = new com.vn.test.bshoes.dto.XuLyTraVeRequest();
        r.setTrangThai(TraHangCodes.SPTV_NHAP_LAI_KHO);
        assertThat(service.xuLyTraVe(tv.getId(), r, 4).getTrangThaiText()).isEqualTo("Nhập lại kho");
        assertThat(ton(17)).isEqualTo(tonTruoc + 1);
        assertThatThrownBy(() -> service.xuLyTraVe(tv.getId(), r, 4)).isInstanceOf(IllegalStateException.class);
        assertThat(ton(17)).isEqualTo(tonTruoc + 1);
    }

    @Test
    @DisplayName("UC-DT-01: đơn đang giao (HD003) không tạo được phiếu")
    void donChuaHoanThanh() {
        assertThatThrownBy(() -> service.taoPhieu(req(maHd(3), "0911000003", 0, 4, 1), "KH"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("UC-AD-52: đơn của khách vãng lai (không có id khách) vẫn gửi được yêu cầu, lưu bằng chứng ảnh")
    void donKhachVangLai() {
        jdbc.update("UPDATE hoa_don SET id_khach_hang = NULL WHERE id_hoa_don = 4");
        PhieuTraHangDto d = service.taoPhieu(req(maHd(4), "0911000004", 0, 6, 1), "KH");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM phieu_tra_hang WHERE ma_phieu_tra = ? AND id_khach_hang IS NULL",
                Integer.class, d.getMa())).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM bang_chung_tra_hang b JOIN phieu_tra_hang p ON p.id_phieu_tra_hang = b.id_phieu_tra_hang "
                + "WHERE p.ma_phieu_tra = ? AND b.loai = 0", Integer.class, d.getMa())).isEqualTo(1);
        assertThat(d.getAnh()).hasSize(1);
    }
}
