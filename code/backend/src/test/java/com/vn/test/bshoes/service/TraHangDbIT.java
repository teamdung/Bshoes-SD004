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

    private TaoPhieuTraRequest req(String ma, String sdt, int loai, int idHdct, int sl) {
        TaoPhieuTraRequest r = new TaoPhieuTraRequest();
        r.setMaHoaDon(ma);
        r.setSoDienThoai(sdt);
        r.setLoaiPhieu(loai);
        TaoPhieuTraRequest.Dong d = new TaoPhieuTraRequest.Dong();
        d.setIdHoaDonChiTiet(idHdct);
        d.setSoLuong(sl);
        d.setLyDo("Test tích hợp");
        r.setDong(List.of(d));
        return r;
    }

    @Test
    @DisplayName("UC-DT-01: tra cứu HD004 → 3 dòng, còn lại đủ; HD001 dòng đã hoàn tiền → còn 0")
    void traCuuSeed() {
        HoaDonTraHangDto hd4 = service.traCuuHoaDon("HD004", "0911000004");
        assertThat(hd4.isDuocYeuCau()).isTrue();
        assertThat(hd4.getDong()).hasSize(3).allMatch(l -> l.getConLai() == 1);
        HoaDonTraHangDto hd1 = service.traCuuHoaDon("HD001", "0911000001");
        assertThat(hd1.getDong().get(0).getConLai()).isZero();
    }

    @Test
    @DisplayName("UC-DT-01: tạo phiếu ghi đủ phiếu + chi tiết, lần hai cùng dòng bị chặn")
    void taoPhieuGhiDb() {
        PhieuTraHangDto d = service.taoPhieu(req("HD004", "0911000004", 0, 5, 1), "KH 0911000004");
        assertThat(d.getMa()).startsWith("PT");
        Integer tt = jdbc.queryForObject(
                "SELECT trang_thai FROM phieu_tra_hang WHERE ma_phieu_tra = ?", Integer.class, d.getMa());
        assertThat(tt).isZero();
        String sku = jdbc.queryForObject(
                "SELECT ct.sku FROM phieu_tra_hang_chi_tiet ct JOIN phieu_tra_hang p ON p.id_phieu_tra_hang = ct.id_phieu_tra_hang WHERE p.ma_phieu_tra = ?",
                String.class, d.getMa());
        assertThat(sku).isEqualTo("UB-BLK-41");
        assertThatThrownBy(() -> service.taoPhieu(req("HD004", "0911000004", 1, 5, 1), "KH"))
                .hasMessageContaining("chỉ còn 0");
    }

    @Test
    @DisplayName("UC-DT-02: khách xem phiếu seed PT001 (HD001) và phiếu vừa tạo")
    void theoDoi() {
        PhieuTraHangDto seed = service.chiTietCuaKhach("PT001", "0911000001");
        assertThat(seed.getTrangThaiText()).isEqualTo("Hoàn tất");
        assertThat(seed.getHinhThucXuLyText()).isEqualTo("Hoàn tiền");
        assertThat(seed.getDong()).hasSize(1);

        PhieuTraHangDto moi = service.taoPhieu(req("HD004", "0911000004", 1, 6, 1), "KH");
        assertThat(service.danhSachCuaKhach("HD004", "0911000004"))
                .extracting(PhieuTraHangDto::getMa).contains(moi.getMa());
        assertThatThrownBy(() -> service.chiTietCuaKhach(moi.getMa(), "0911000001"))
                .hasMessageContaining("Không tìm thấy phiếu");
    }

    @Test
    @DisplayName("UC-DT-04: kiểm tra phiếu mới → Chờ duyệt, trong hạn, lưu NV kiểm tra")
    void kiemTra() {
        PhieuTraHangDto moi = service.taoPhieu(req("HD004", "0911000004", 1, 7, 1), "KH");
        CapNhatPhieuTraRequest r = new CapNhatPhieuTraRequest();
        r.setDatDieuKien(true);
        r.setGhiChu("Bong keo");
        PhieuTraHangDto d = service.kiemTra(moi.getId(), r, 5, "NV005");
        assertThat(d.getTrangThaiText()).isEqualTo("Chờ duyệt");
        Integer nv = jdbc.queryForObject(
                "SELECT id_nv_kiem_tra FROM phieu_tra_hang WHERE id_phieu_tra_hang = ? AND trong_han = 1 AND trang_thai = 1",
                Integer.class, moi.getId());
        assertThat(nv).isEqualTo(5);
        assertThat(service.danhSach(TraHangCodes.TT_CHO_DUYET, null)).extracting(PhieuTraHangDto::getMa).contains(moi.getMa());
    }

    @Test
    @DisplayName("UC-DT-01: đơn đang giao (HD003) không tạo được phiếu")
    void donChuaHoanThanh() {
        assertThatThrownBy(() -> service.taoPhieu(req("HD003", "0911000003", 0, 4, 1), "KH"))
                .isInstanceOf(IllegalStateException.class);
    }
}
