package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.CheckoutRequest;
import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.dto.ThanhToanDong;
import com.vn.test.bshoes.dto.ThanhToanRequest;
import com.vn.test.bshoes.service.impl.HoaDonServiceImpl;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #165 UC-AD-99: tiền khi giao thất bại — COD ghi chi phí ship 2 chiều; trả trước có yêu cầu hoàn tiền (trừ phí ship
 * nếu bật chính sách và lỗi do khách); đơn quầy cần ship giữ hàng chờ khách lấy, lấy thì Hoàn thành, quá hạn hoàn tiền + hủy.
 * Chạy: ./mvnw test -Dtest=HoanTienGiaoThatBaiDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class HoanTienGiaoThatBaiDbIT {

    private static final int NV = 3;
    private static final int BT = 15;

    @Autowired HoaDonService hoaDon;
    @Autowired BaoCaoKinhDoanhService baoCao;
    @Autowired PhiShipService phiShip;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;

    private int so(String sql, Object... a) {
        em.flush();
        Integer v = jdbc.queryForObject(sql, Integer.class, a);
        return v == null ? 0 : v;
    }

    private int ton() { return so("SELECT so_luong_ton FROM san_pham_chi_tiet WHERE id_san_pham_chi_tiet = ?", BT); }

    /** Đơn online đang giao; BANK = khách đã chuyển khoản (nhân viên xác nhận tiền về). */
    private HoaDonDto donOnline(String hinhThuc) {
        CheckoutRequest r = new CheckoutRequest();
        r.setIdKhachHang(1);
        r.setTenNguoiNhan("Khách Hoàn Tiền");
        r.setSoDienThoai("0911650165");
        r.setDiaChi("1 Tây Sơn, Kim Liên, Hà Nội");
        r.setHinhThucThanhToan(hinhThuc);
        AddItemRequest it = new AddItemRequest();
        it.setIdSanPhamChiTiet(BT);
        it.setSoLuong(1);
        r.setItems(List.of(it));
        HoaDonDto d = hoaDon.datHangOnline(r);
        if ("BANK".equals(hinhThuc)) {
            d.getThanhToans().stream().filter(t -> t.getTrangThai() == 0).findFirst()
                    .ifPresent(t -> hoaDon.xacNhanThanhToan(t.getId(), "FT-IT", NV));
        }
        hoaDon.xacNhan(d.getId(), NV);
        hoaDon.xuLy(d.getId(), NV, null);
        return hoaDon.dangGiao(d.getId(), NV);
    }

    /** Đơn mua tại quầy cần ship, khách trả trước 500.000 tiền mặt (còn lại COD), đang giao. */
    private HoaDonDto donQuayCanShip() {
        HoaDonDto hd = hoaDon.createEmpty(NV);
        AddItemRequest a = new AddItemRequest();
        a.setIdSanPhamChiTiet(BT);
        a.setSoLuong(1);
        hoaDon.addItem(hd.getId(), a);
        ThanhToanRequest r = new ThanhToanRequest();
        r.setIdNhanVien(NV);
        r.setGiaoHang(true);
        r.setTenNguoiNhan("Khách Tại Quầy");
        r.setSoDienThoai("0911650166");
        r.setDiaChi("1 Tây Sơn, Kim Liên, Hà Nội");
        r.setThanhToans(List.of(new ThanhToanDong("CASH", new BigDecimal("500000"), null)));
        HoaDonDto d = hoaDon.thanhToan(hd.getId(), r);
        assertThat(d.getTrangThaiCode()).isEqualTo(DA_XAC_NHAN);
        hoaDon.xuLy(d.getId(), NV, null);
        return hoaDon.dangGiao(d.getId(), NV);
    }

    private void datTruPhiShip(boolean bat) {
        Object that = AopTestUtils.getTargetObject(hoaDon);
        ReflectionTestUtils.setField(that, "truPhiShipLoiKhach", bat);
    }

    @Test
    @DisplayName("COD giao thất bại: không hoàn tiền, ghi chi phí = phí ship gốc theo vùng × 2 (kể cả đơn được miễn phí ship), vào báo cáo")
    void cod() {
        int truoc = baoCao.baoCao(com.vn.test.bshoes.repository.GioVN.homNay(), com.vn.test.bshoes.repository.GioVN.homNay(), "ngay", com.vn.test.bshoes.repository.GioVN.homNay()).giaoThatBai().soDon();
        HoaDonDto d = donOnline("COD");
        hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.TU_CHOI_NHAN, null, null, NV);
        HoaDonDto x = hoaDon.nhanLaiHang(d.getId(), NV);
        assertThat(x.getTienHoan()).isNull();
        BigDecimal goc = phiShip.baoGia(d.getDiaChi(), d.getTongTienBanDau()).phiShipGoc().max(d.getPhiShip().add(nzt(d.getTienGiamPhiShip())));
        assertThat(goc.signum()).isPositive();
        assertThat(x.getChiPhiHoanHang()).isEqualByComparingTo(goc.multiply(BigDecimal.valueOf(2)));
        assertThat(so("SELECT COUNT(*) FROM thanh_toan_hoa_don WHERE id_hoa_don = ? AND trang_thai = 3", d.getId())).isZero();
        em.flush();
        assertThat(baoCao.baoCao(com.vn.test.bshoes.repository.GioVN.homNay(), com.vn.test.bshoes.repository.GioVN.homNay(), "ngay", com.vn.test.bshoes.repository.GioVN.homNay()).giaoThatBai().soDon())
                .isEqualTo(truoc + 1);
    }

    private static BigDecimal nzt(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }

    @Test
    @DisplayName("trả trước: Đã hoàn hàng có yêu cầu hoàn đủ; xác nhận → các dòng thanh toán HOAN_TIEN, khách nhận thông báo; không xác nhận lần 2")
    void traTruocHoanDu() {
        datTruPhiShip(false);
        HoaDonDto d = donOnline("BANK");
        BigDecimal daTra = d.getTongTienDaThanhToan();
        assertThat(daTra.signum()).isPositive();
        hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.TU_CHOI_NHAN, null, null, NV);
        HoaDonDto x = hoaDon.nhanLaiHang(d.getId(), NV);
        assertThat(x.getTienHoan()).isEqualByComparingTo(daTra);
        assertThat(x.getNgayHoanTien()).isNull();
        assertThat(x.getChiPhiHoanHang()).isNull();
        assertThat(so("SELECT COUNT(*) FROM thong_bao WHERE id_hoa_don = ? AND tieu_de LIKE N'%sẽ được hoàn%'", d.getId())).isEqualTo(1);

        HoaDonDto h = hoaDon.xacNhanHoanTien(d.getId(), NV);
        assertThat(h.getNgayHoanTien()).isNotNull();
        assertThat(so("SELECT COUNT(*) FROM thanh_toan_hoa_don WHERE id_hoa_don = ? AND trang_thai = 1", d.getId())).isZero();
        assertThat(so("SELECT COUNT(*) FROM thanh_toan_hoa_don WHERE id_hoa_don = ? AND trang_thai = 3", d.getId())).isPositive();
        assertThat(so("SELECT COUNT(*) FROM thong_bao WHERE id_hoa_don = ? AND tieu_de LIKE N'Đã hoàn%'", d.getId())).isEqualTo(1);
        assertThatThrownBy(() -> hoaDon.xacNhanHoanTien(d.getId(), NV)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("bật 'trừ phí ship khi lỗi do khách': từ chối nhận → hoàn = đã trả − phí ship; sai địa chỉ (lỗi shop) → hoàn đủ")
    void truPhiShip() {
        datTruPhiShip(true);
        try {
            HoaDonDto a = donOnline("BANK");
            hoaDon.giaoThatBai(a.getId(), GiaoHangLyDo.TU_CHOI_NHAN, null, null, NV);
            assertThat(hoaDon.nhanLaiHang(a.getId(), NV).getTienHoan())
                    .isEqualByComparingTo(a.getTongTienDaThanhToan().subtract(a.getPhiShip()));

            HoaDonDto b = donOnline("BANK");
            for (int i = 0; i < 3; i++) hoaDon.giaoThatBai(b.getId(), GiaoHangLyDo.SAI_DIA_CHI, null, null, NV);
            assertThat(hoaDon.nhanLaiHang(b.getId(), NV).getTienHoan()).isEqualByComparingTo(b.getTongTienDaThanhToan());
        } finally {
            datTruPhiShip(false);
        }
    }

    @Test
    @DisplayName("đơn quầy cần ship: nhận lại hàng → Chờ khách lấy (giữ hàng, chưa cộng tồn, hạn 7 ngày); khách lấy → thu nốt, Hoàn thành")
    void quayKhachLay() {
        HoaDonDto d = donQuayCanShip();
        int tonSauBan = ton();
        hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.KHONG_NGHE_MAY, null, null, NV);
        hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.KHONG_NGHE_MAY, null, null, NV);
        hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.KHONG_NGHE_MAY, null, null, NV);
        HoaDonDto cho = hoaDon.nhanLaiHang(d.getId(), NV);
        assertThat(cho.getTrangThaiCode()).isEqualTo(CHO_KHACH_LAY);
        assertThat(cho.getTrangThai()).isEqualTo("Chờ khách lấy");
        assertThat(ton()).isEqualTo(tonSauBan);
        Instant han = Instant.parse(cho.getHanLayHang());
        assertThat(Duration.between(Instant.now(), han).toDays()).isBetween(6L, 7L);

        HoaDonDto xong = hoaDon.khachLayHang(d.getId(), NV);
        assertThat(xong.getTrangThaiCode()).isEqualTo(HOAN_THANH);
        assertThat(xong.getTienConThieu()).isEqualByComparingTo("0");
        assertThat(xong.getTongTienDaThanhToan()).isEqualByComparingTo(xong.getTongTien());
        assertThatThrownBy(() -> hoaDon.khachLayHang(d.getId(), NV)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("đơn quầy chờ khách lấy quá hạn → job hoàn 500.000 đã trả (HOAN_TIEN), cộng lại tồn, hủy; đơn còn hạn không đụng")
    void quayQuaHan() {
        int tonTruoc = ton();
        HoaDonDto d = donQuayCanShip();
        hoaDon.giaoThatBai(d.getId(), GiaoHangLyDo.TU_CHOI_NHAN, null, null, NV);
        hoaDon.nhanLaiHang(d.getId(), NV);
        assertThat(hoaDon.huyDonQuaHanLayHang(Instant.now())).isZero();          // còn hạn
        em.flush();
        jdbc.update("UPDATE hoa_don SET han_lay_hang = DATEADD(day, -1, GETDATE()) WHERE id_hoa_don = ?", d.getId());
        em.clear();

        assertThat(hoaDon.huyDonQuaHanLayHang(Instant.now())).isEqualTo(1);
        HoaDonDto huy = hoaDon.findById(d.getId());
        assertThat(huy.getTrangThaiCode()).isEqualTo(DA_HUY);
        assertThat(huy.getTienHoan()).isEqualByComparingTo("500000");
        assertThat(huy.getNgayHoanTien()).isNotNull();
        assertThat(ton()).isEqualTo(tonTruoc);
        assertThat(so("SELECT COUNT(*) FROM thanh_toan_hoa_don WHERE id_hoa_don = ? AND trang_thai = 3", d.getId())).isEqualTo(1);
    }
}
