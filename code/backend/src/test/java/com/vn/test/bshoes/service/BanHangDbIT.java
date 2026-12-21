package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.AddItemRequest;
import com.vn.test.bshoes.dto.ChuongTrinhGiamGiaDto;
import com.vn.test.bshoes.dto.CheckoutRequest;
import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.dto.ThanhToanDong;
import com.vn.test.bshoes.dto.ThanhToanRequest;
import com.vn.test.bshoes.dto.ThongKeTonKhoDto;
import com.vn.test.bshoes.dto.ThongKeTongQuanDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static com.vn.test.bshoes.service.HoaDonTrangThai.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Test tích hợp phần Mua hàng & bán hàng (Ngọc: UC-AD-09/10/22/23/25, UC-MH-01/02/03) trên
 * SQL Server thật, CSDL tạo từ code/sqlBshoes.sql. Mặc định bỏ qua; chạy bằng:
 * <pre>
 *   ./mvnw test -Dtest=BanHangDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 * </pre>
 * Máy không dùng sa/123 thì truyền cả chuỗi kết nối, ví dụ đăng nhập Windows:
 * {@code -Dbshoes.it.url="jdbc:sqlserver://localhost:1433;databaseName=BShoes_IT;integratedSecurity=true;encrypt=true;trustServerCertificate=true"}
 * kèm {@code -Djava.library.path=<thư mục chứa mssql-jdbc_auth-*.x64.dll>}.
 * Mỗi test rollback nên chạy lại nhiều lần không làm bẩn dữ liệu seed.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class BanHangDbIT {

    private static final int NV = 3;            // nhân viên seed

    @Autowired HoaDonService hoaDon;
    @Autowired ThongKeService thongKe;
    @Autowired ChuongTrinhGiamGiaService chuongTrinh;
    @Autowired JdbcTemplate jdbc;
    @jakarta.persistence.PersistenceContext jakarta.persistence.EntityManager em;

    /** Mã hóa đơn sinh theo ngày giờ tạo (MaHoaDon): hóa đơn mẫu HD001…HD005 là id 1…5. */
    private String maHd(int id) {
        return jdbc.queryForObject("SELECT ma_hoa_don FROM hoa_don WHERE id_hoa_don = ?", String.class, id);
    }

    private BigDecimal cot(String sql, Object... args) {
        return jdbc.queryForObject(sql, BigDecimal.class, args);
    }

    // ---------------------------------------------------------------- UC-AD-10

    @Test
    @DisplayName("UC-AD-10: đơn online HD005 đi đủ vòng, mỗi bước ghi lich_su_hoa_don cũ → mới")
    void vongDoiDonOnline() {
        int id = 5;
        hoaDon.xacNhan(id, NV);
        hoaDon.xuLy(id, NV, null);
        hoaDon.dangGiao(id, NV);
        hoaDon.daGiao(id, NV);
        HoaDonDto d = hoaDon.hoanThanh(id, NV, "Giao xong, chốt đơn");

        assertThat(d.getTrangThaiCode()).isEqualTo(HOAN_THANH);
        List<String> ls = jdbc.queryForList("SELECT CONCAT(trang_thai_cu, '>', trang_thai_moi) FROM lich_su_hoa_don "
                + "WHERE id_hoa_don = ? AND id_nhan_vien = ? ORDER BY id_lich_su", String.class, id, NV);
        assertThat(ls).endsWith("0>1", "1>8", "8>2", "2>9", "9>3");
        // #188: ghi chú nhân viên nhập ở hộp xác nhận thay cho mô tả mặc định
        assertThat(hoaDon.lichSu(id)).last().satisfies(l -> {
            assertThat(l.moTa()).isEqualTo("Giao xong, chốt đơn");
            assertThat(l.trangThai()).isEqualTo("Hoàn thành");
            assertThat(l.maNhanVien()).isNotBlank();
        });
    }

    @Test
    @DisplayName("UC-AD-10: trả cả hóa đơn HD004 hoàn kho và rút khỏi doanh thu")
    void traHangHoanKho() {
        // HD004 Hoàn thành, chưa có phiếu trả (HD001 đã hoàn đủ qua PT001 nên không còn trong doanh thu, UC-AD-65)
        int id = 4;
        BigDecimal truoc = thongKe.tongQuan().getDoanhThu();
        BigDecimal tien = cot("SELECT tong_tien_phai_tra FROM hoa_don WHERE id_hoa_don = ?", id);
        String ton = "SELECT SUM(s.so_luong_ton) FROM san_pham_chi_tiet s WHERE s.id_san_pham_chi_tiet IN "
                + "(SELECT id_san_pham_chi_tiet FROM hoa_don_chi_tiet WHERE id_hoa_don = ?)";
        BigDecimal tonTruoc = cot(ton, id);
        BigDecimal soLuong = cot("SELECT SUM(so_luong) FROM hoa_don_chi_tiet WHERE id_hoa_don = ?", id);

        hoaDon.traHang(id, NV);

        assertThat(cot(ton, id)).isEqualByComparingTo(tonTruoc.add(soLuong));
        assertThat(thongKe.tongQuan().getDoanhThu()).isEqualByComparingTo(truoc.subtract(tien));
    }

    @Test
    @DisplayName("UC-AD-65: HD001 đã hoàn tiền đủ qua PT001 → không tính vào doanh thu dashboard")
    void donDaTraKhongTinhDoanhThu() {
        BigDecimal gop = cot("SELECT ISNULL(SUM(tong_tien_phai_tra), 0) FROM hoa_don WHERE trang_thai = 3");
        BigDecimal hd001 = cot("SELECT tong_tien_phai_tra FROM hoa_don WHERE id_hoa_don = 1");
        assertThat(cot("SELECT so_tien_hoan FROM phieu_tra_hang WHERE ma_phieu_tra = 'PT001'")).isEqualByComparingTo(hd001);
        assertThat(thongKe.tongQuan().getDoanhThu()).isEqualByComparingTo(gop.subtract(hd001));
    }

    // ---------------------------------------------------------------- UC-AD-09

    @Test
    @DisplayName("UC-AD-09: POS bán 2 dòng, trả tiền mặt + chuyển khoản → 2 dòng thanh_toan_hoa_don, Hoàn thành")
    void posThanhToanNhieuDong() {
        HoaDonDto hd = hoaDon.createEmpty(NV);
        AddItemRequest a = new AddItemRequest();
        a.setIdSanPhamChiTiet(15);
        a.setSoLuong(1);
        hd = hoaDon.addItem(hd.getId(), a);
        BigDecimal phai = hd.getTongTien();

        ThanhToanRequest r = new ThanhToanRequest();
        r.setIdNhanVien(NV);
        r.setThanhToans(List.of(new ThanhToanDong("CASH", new BigDecimal("1000000"), null),
                new ThanhToanDong("BANK", phai.subtract(new BigDecimal("1000000")), "FT-IT")));
        HoaDonDto paid = hoaDon.thanhToan(hd.getId(), r);
        em.flush();

        assertThat(paid.getTrangThaiCode()).isEqualTo(HOAN_THANH);
        assertThat(paid.getTienConThieu()).isEqualByComparingTo("0");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM thanh_toan_hoa_don WHERE id_hoa_don = ? AND trang_thai = 1",
                Integer.class, hd.getId())).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT sku FROM hoa_don_chi_tiet WHERE id_hoa_don = ?", String.class, hd.getId()))
                .isEqualTo("AJ1-BLK-41");
    }

    /** Tạo hóa đơn quầy 1 dòng rồi xóa phiên (như request thanh toán mới: nhân viên của hóa đơn là proxy chưa nạp). */
    private HoaDonDto hoaDonQuay(int idSpct) {
        HoaDonDto hd = hoaDon.createEmpty(NV);
        AddItemRequest a = new AddItemRequest();
        a.setIdSanPhamChiTiet(idSpct);
        a.setSoLuong(1);
        hd = hoaDon.addItem(hd.getId(), a);
        em.flush();
        em.clear();
        return hd;
    }

    @Test
    @DisplayName("#256: thanh toán tại quầy KHÔNG gửi idNhanVien, dòng có chương trình giảm giá → 200, Hoàn thành, người thu là NV tạo đơn")
    void thanhToanKhongIdNhanVienCoKhuyenMai() {
        HoaDonDto hd = hoaDonQuay(5);   // biến thể có CTGG001
        assertThat(cot("SELECT tien_giam FROM hoa_don_chi_tiet WHERE id_hoa_don = ?", hd.getId())).isPositive();
        ThanhToanRequest r = new ThanhToanRequest();
        r.setThanhToans(List.of(new ThanhToanDong("CASH", hd.getTongTien(), null)));

        HoaDonDto paid = hoaDon.thanhToan(hd.getId(), r);

        assertThat(paid.getTrangThaiCode()).isEqualTo(HOAN_THANH);
        String tenNv = jdbc.queryForObject("SELECT ten_nhan_vien FROM nhan_vien WHERE id_nhan_vien = ?", String.class, NV);
        assertThat(jdbc.queryForObject("SELECT nguoi_tao FROM thanh_toan_hoa_don WHERE id_hoa_don = ?", String.class, hd.getId()))
                .isEqualTo(tenNv);
    }

    @Test
    @DisplayName("#256 UC-AD-09: thanh toán có phiếu (UPDATE clearAutomatically), không gửi idNhanVien → người thu là nhân viên tạo hóa đơn")
    void posThanhToanKhongGuiNhanVien() {
        String ma = jdbc.queryForObject("SELECT TOP 1 ma_phieu_giam FROM phieu_giam_gia WHERE ma_phieu_giam IN ('SALE10','SALE100','VIP300') "
                + "AND so_luong > 0 ORDER BY ma_phieu_giam", String.class);
        HoaDonDto hd = hoaDon.createEmpty(NV);
        AddItemRequest a = new AddItemRequest();
        a.setIdSanPhamChiTiet(15);
        a.setSoLuong(1);
        hd = hoaDon.addItem(hd.getId(), a);
        BigDecimal phai = hd.getTongTien().subtract(hoaDon.tinhGiamGia(idPhieu(ma), hd.getTongTien()));

        // Như một request mới: hóa đơn đọc lại từ CSDL, nhân viên của hóa đơn là proxy chưa nạp.
        em.flush();
        em.clear();
        ThanhToanRequest r = new ThanhToanRequest();          // không setIdNhanVien
        r.setIdPhieuGiamGia(idPhieu(ma));
        r.setThanhToans(List.of(new ThanhToanDong("CASH", phai, null)));
        HoaDonDto paid = hoaDon.thanhToan(hd.getId(), r);
        em.flush();

        assertThat(paid.getTrangThaiCode()).isEqualTo(HOAN_THANH);
        String tenNv = jdbc.queryForObject("SELECT ten_nhan_vien FROM nhan_vien WHERE id_nhan_vien = ?", String.class, NV);
        assertThat(jdbc.queryForObject("SELECT nguoi_cap_nhat FROM hoa_don WHERE id_hoa_don = ?", String.class, hd.getId()))
                .isEqualTo(tenNv);
    }

    @Test
    @DisplayName("UC-AD-09: phiếu SALE10 tính bằng Java khớp CSDL (10%, trần 300.000)")
    void voucherTinhBangJava() {
        BigDecimal giam = hoaDon.tinhGiamGia(idPhieu("SALE10"), new BigDecimal("5000000"));
        assertThat(giam).isEqualByComparingTo("300000");
        assertThat(hoaDon.vouchersActive()).extracting(p -> p.getMa()).contains("SALE10", "SALE100", "VIP300");
    }

    private int idPhieu(String ma) {
        return jdbc.queryForObject("SELECT id_phieu_giam_gia FROM phieu_giam_gia WHERE ma_phieu_giam = ?", Integer.class, ma);
    }

    // ---------------------------------------------------------------- UC-AD-22 / 23

    @Test
    @DisplayName("UC-AD-22: dashboard chạy trên CSDL mới; seed chưa có giá nhập → ROI rỗng, lợi nhuận ước tính")
    void roiVaTongQuan() {
        ThongKeTongQuanDto tq = thongKe.tongQuan();
        BigDecimal dt = cot("SELECT ISNULL(SUM(tong_tien_phai_tra), 0) FROM hoa_don WHERE trang_thai = 3")
                .subtract(cot("SELECT ISNULL(SUM(pt.so_tien_hoan), 0) FROM phieu_tra_hang pt JOIN hoa_don hd "
                        + "ON hd.id_hoa_don = pt.id_hoa_don WHERE pt.trang_thai = 4 AND pt.trang_thai_xoa = 0 AND hd.trang_thai = 3"));
        assertThat(tq.getDoanhThu()).isEqualByComparingTo(dt);
        assertThat(thongKe.dongTien(2026)).isNotEmpty();
        if (cot("SELECT COUNT(gia_nhap) FROM san_pham_chi_tiet").signum() == 0) {
            assertThat(thongKe.roiSanPham()).isEmpty();
            assertThat(tq.getGiaVonDayDu()).isFalse();
        }
    }

    @Test
    @DisplayName("UC-AD-23: tồn kho đủ biến thể, ít tồn lên đầu, cờ sắp hết theo ngưỡng")
    void tonKho() {
        List<ThongKeTonKhoDto> ds = thongKe.tonKho(10);
        Integer soBienThe = jdbc.queryForObject("SELECT COUNT(*) FROM san_pham_chi_tiet WHERE trang_thai_xoa = 0", Integer.class);
        assertThat(ds).hasSize(soBienThe);
        assertThat(ds).isSortedAccordingTo((a, b) -> a.getSoLuongTon() - b.getSoLuongTon());
        assertThat(ds).allMatch(r -> r.getSapHet() == (r.getSoLuongTon() <= 10));
    }

    // ---------------------------------------------------------------- UC-MH-01 / 02 / 03

    private CheckoutRequest donOnline(String ma, String hinhThuc, int idSpct) {
        CheckoutRequest r = new CheckoutRequest();
        r.setTenNguoiNhan("Khách IT");
        r.setSoDienThoai("0988000111");
        r.setDiaChi("Hà Nội");
        r.setMaPhieuGiamGia(ma);
        r.setHinhThucThanhToan(hinhThuc);
        AddItemRequest it = new AddItemRequest();
        it.setIdSanPhamChiTiet(idSpct);
        it.setSoLuong(1);
        r.setItems(List.of(it));
        return r;
    }

    @Test
    @DisplayName("UC-MH-01: khách đặt online có mã VIP300 → Online, Chờ xác nhận, trừ 1 lượt phiếu")
    void datHangOnlineCoMa() {
        Integer luot = jdbc.queryForObject("SELECT so_luong FROM phieu_giam_gia WHERE ma_phieu_giam = 'VIP300'", Integer.class);
        HoaDonDto d = hoaDon.datHangOnline(donOnline(null, "COD", 15));
        assertThat(d.getOnline()).isTrue();
        assertThat(d.getTrangThaiCode()).isEqualTo(CHO_XAC_NHAN);

        // VIP300 cần đơn tối thiểu 3.000.000: 1 đôi AJ1 (4.290.000) đủ điều kiện
        HoaDonDto c = hoaDon.datHangOnline(donOnline("vip300", "COD", 15));
        assertThat(c.getTienGiamGia()).isEqualByComparingTo("300000");
        assertThat(jdbc.queryForObject("SELECT so_luong FROM phieu_giam_gia WHERE ma_phieu_giam = 'VIP300'", Integer.class))
                .isEqualTo(luot - 1);
    }

    @Test
    @DisplayName("UC-MH-02: tra cứu phải có SĐT + mã đơn; sai chủ đơn không xác nhận được")
    void traCuu() {
        assertThat(hoaDon.traCuu("0911000003", List.of())).isEmpty();
        assertThat(hoaDon.traCuu("0911000003", List.of(maHd(3).toLowerCase()))).extracting(HoaDonDto::getMa).containsExactly(maHd(3));
        assertThat(hoaDon.traCuu("0911000003", List.of(maHd(2)))).isEmpty();
        assertThatThrownBy(() -> hoaDon.khachNhanHang(3, "0999999999")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("UC-MH-03: đặt chuyển khoản → dòng chờ; nhân viên xác nhận → Thành công, hết nợ")
    void chuyenKhoanOnline() {
        HoaDonDto d = hoaDon.datHangOnline(donOnline(null, "BANK", 15));
        Integer idTt = jdbc.queryForObject("SELECT id_thanh_toan FROM thanh_toan_hoa_don WHERE id_hoa_don = ? AND trang_thai = 0",
                Integer.class, d.getId());

        HoaDonDto x = hoaDon.xacNhanThanhToan(idTt, "FT-IT-01", NV);

        assertThat(x.getTienConThieu()).isEqualByComparingTo("0");
        assertThat(jdbc.queryForObject("SELECT ma_giao_dich FROM thanh_toan_hoa_don WHERE id_thanh_toan = ?", String.class, idTt))
                .isEqualTo("FT-IT-01");
    }

    // ---------------------------------------------------------------- UC-AD-25

    @Test
    @DisplayName("UC-AD-25: biến thể có CTGG001 bán giá 2.871.000, chốt đơn trừ suất so_luong_da_ban")
    void chuongTrinhGiamGia() {
        Integer daBan = jdbc.queryForObject(
                "SELECT so_luong_da_ban FROM chuong_trinh_giam_gia_spct WHERE id_chuong_trinh_spct = 4", Integer.class);

        HoaDonDto d = hoaDon.datHangOnline(donOnline(null, "COD", 5));

        assertThat(cot("SELECT don_gia FROM hoa_don_chi_tiet WHERE id_hoa_don = ?", d.getId())).isEqualByComparingTo("2871000");
        assertThat(cot("SELECT tien_giam FROM hoa_don_chi_tiet WHERE id_hoa_don = ?", d.getId())).isEqualByComparingTo("319000");
        assertThat(jdbc.queryForObject("SELECT so_luong_da_ban FROM chuong_trinh_giam_gia_spct WHERE id_chuong_trinh_spct = 4",
                Integer.class)).isEqualTo(daBan + 1);
    }

    @Test
    @DisplayName("UC-AD-25: quản lý chương trình — xem chi tiết seed, gán thêm biến thể")
    void quanLyChuongTrinh() {
        ChuongTrinhGiamGiaDto ct = chuongTrinh.findById(1);
        assertThat(ct.getBienThes()).hasSize(5);

        ChuongTrinhGiamGiaDto sau = chuongTrinh.ganBienThe(1, 15, 5);
        assertThat(sau.getBienThes()).anySatisfy(b -> {
            assertThat(b.getIdSanPhamChiTiet()).isEqualTo(15);
            assertThat(b.getGiaSauGiam()).isEqualByComparingTo("3861000");   // 4.290.000 − 10%
        });
    }

    @Test
    @DisplayName("#284 Gán nhiều biến thể 1 lần: giới hạn chung, trùng id gán 1 lần, đã có thì cập nhật; 1 biến thể sai → không gán gì")
    void ganNhieuBienThe() {
        ChuongTrinhGiamGiaDto sau = chuongTrinh.ganNhieu(1, java.util.Arrays.asList(15, 16, 1, 15, null), 3);
        assertThat(sau.getBienThes()).hasSize(7);                               // 5 seed + 15, 16 (biến thể 1 đã có)
        assertThat(sau.getBienThes()).filteredOn(b -> List.of(15, 16, 1).contains(b.getIdSanPhamChiTiet()))
                .hasSize(3).allSatisfy(b -> assertThat(b.getGioiHanSoLuong()).isEqualTo(3));
        assertThat(sau.getBienThes()).filteredOn(b -> b.getIdSanPhamChiTiet() == 16).singleElement()
                .satisfies(b -> assertThat(b.getGiaSauGiam()).isEqualByComparingTo("3861000"));

        int truoc = chuongTrinh.findById(2).getBienThes().size();
        assertThatThrownBy(() -> chuongTrinh.ganNhieu(2, List.of(16, 999_999), null))
                .hasMessageContaining("999999").hasMessageContaining("Chưa gán biến thể nào");
        assertThat(chuongTrinh.findById(2).getBienThes()).hasSize(truoc);
        assertThatThrownBy(() -> chuongTrinh.ganNhieu(2, List.of(), null)).hasMessageContaining("ít nhất 1");
        assertThatThrownBy(() -> chuongTrinh.ganNhieu(2, List.of(16), -1)).hasMessageContaining("không được âm");
    }
}
