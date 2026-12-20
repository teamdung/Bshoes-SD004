package com.vn.test.bshoes.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #229: thống kê theo kỳ — số liệu khoảng, 4 ô so cùng kỳ, biểu đồ tháng / quý / năm, bảng theo khoảng ngày.
 * Dữ liệu năm 2031 (không đụng số liệu thật). Chạy: ./mvnw test -Dtest=ThongKeKyDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class ThongKeKyDbIT {

    @Autowired ThongKeKyService tk;
    @Autowired JdbcTemplate jdbc;

    int spct, idSp, idKhach;
    String ten;
    int stt = 0;

    @BeforeEach
    void chuanBi() {
        spct = jdbc.queryForObject("SELECT TOP 1 id_san_pham_chi_tiet FROM san_pham_chi_tiet WHERE trang_thai_xoa = 0 ORDER BY id_san_pham_chi_tiet", Integer.class);
        idSp = jdbc.queryForObject("SELECT id_san_pham FROM san_pham_chi_tiet WHERE id_san_pham_chi_tiet = ?", Integer.class, spct);
        ten = jdbc.queryForObject("SELECT ten_san_pham FROM san_pham WHERE id_san_pham = ?", String.class, idSp);
        jdbc.update("UPDATE san_pham_chi_tiet SET gia_nhap = 60000 WHERE id_san_pham_chi_tiet = ?", spct);
        jdbc.update("INSERT INTO khach_hang (ma_khach_hang, ten_khach_hang, so_dien_thoai, email) VALUES ('T229K', N'Khách Thống Kê', '0922290001', 't229@example.invalid')");
        idKhach = jdbc.queryForObject("SELECT id_khach_hang FROM khach_hang WHERE ma_khach_hang = 'T229K'", Integer.class);
    }

    /** Hóa đơn ngày (giờ VN 10:00 = 03:00 UTC), 1 dòng so_luong × 100.000. */
    private void don(String ngay, int trangThai, int soLuong, Integer khach) {
        String ma = "T229HD" + (++stt);
        long tien = 100_000L * soLuong;
        jdbc.update("INSERT INTO hoa_don (id_khach_hang, ma_hoa_don, tong_tien_ban_dau, tong_tien_phai_tra, trang_thai, loai_hoa_don, ngay_tao) "
                + "VALUES (?, ?, ?, ?, ?, 1, ?)", khach, ma, tien, tien, trangThai, ngay + " 03:00:00");
        int id = jdbc.queryForObject("SELECT id_hoa_don FROM hoa_don WHERE ma_hoa_don = ?", Integer.class, ma);
        jdbc.update("INSERT INTO hoa_don_chi_tiet (id_hoa_don, id_san_pham_chi_tiet, sku, ten_san_pham, don_gia, so_luong, thanh_tien) "
                + "VALUES (?, ?, 'T229', N'T229', 100000, ?, ?)", id, spct, soLuong, tien);
    }

    @Test
    @DisplayName("Số liệu khoảng: chỉ đơn Hoàn thành vào doanh thu; lợi nhuận = doanh thu − số lượng × giá nhập; đếm hoàn thành / hủy / xử lý")
    void soLieu() {
        don("2031-03-10", 3, 2, idKhach);
        don("2031-03-10", 4, 1, null);
        don("2031-03-11", 0, 1, null);   // đơn online chờ xác nhận → đang xử lý
        var s = tk.soLieu(LocalDate.of(2031, 3, 10), LocalDate.of(2031, 3, 11));
        assertThat(s.doanhThu()).isEqualByComparingTo("200000");
        assertThat(s.loiNhuan()).isEqualByComparingTo("80000");
        assertThat(s.soSanPhamBan()).isEqualTo(2);
        assertThat(List.of(s.soDon(), s.hoanThanh(), s.huy(), s.xuLy())).containsExactly(3, 1, 1, 1);
        assertThat(ThongKeKyService.phanTram(BigDecimal.valueOf(150), BigDecimal.valueOf(100))).isEqualTo(50);
        assertThat(ThongKeKyService.phanTram(BigDecimal.ONE, BigDecimal.ZERO)).isNull();
    }

    @Test
    @DisplayName("4 ô: tháng này so với cùng số ngày tháng trước")
    void bonKy() {
        don("2031-03-05", 3, 3, null);
        don("2031-02-04", 3, 1, null);
        don("2031-02-20", 3, 5, null);   // sau ngày 10/02 → không tính vào cùng kỳ
        var thang = tk.bonKy(LocalDate.of(2031, 3, 10)).stream().filter(t -> t.ma().equals("THANG")).findFirst().orElseThrow();
        assertThat(thang.tuNgay()).isEqualTo(LocalDate.of(2031, 3, 1));
        assertThat(thang.nay().doanhThu()).isEqualByComparingTo("300000");
        assertThat(thang.truoc().doanhThu()).isEqualByComparingTo("100000");
        assertThat(thang.phanTramDoi()).isEqualTo(200);
    }

    @Test
    @DisplayName("Biểu đồ: tháng theo ngày (31 điểm), quý theo tuần, năm theo tháng; tổng khớp")
    void bieuDo() {
        don("2031-03-10", 3, 2, null);
        don("2031-03-31", 3, 1, null);
        don("2031-01-02", 3, 4, null);
        var t = tk.bieuDo("THANG", 2031, 3, null);
        assertThat(t.nhan()).hasSize(31);
        assertThat(t.doanhThu().get(9)).isEqualByComparingTo("200000");
        assertThat(t.loiNhuan().get(9)).isEqualByComparingTo("80000");
        assertThat(t.tongDoanhThu()).isEqualByComparingTo("300000");
        var q = tk.bieuDo("QUY", 2031, null, 1);
        assertThat(q.nhan().get(0)).isEqualTo("Tuần 1");
        assertThat(q.doanhThu().get(0)).isEqualByComparingTo("400000");   // 02/01 thuộc tuần 1 của Q1
        assertThat(q.tongDoanhThu()).isEqualByComparingTo("700000");
        var n = tk.bieuDo("NAM", 2031, null, null);
        assertThat(n.nhan()).hasSize(12);
        assertThat(n.doanhThu().get(2)).isEqualByComparingTo("300000");
        assertThat(n.doanhThu().get(0)).isEqualByComparingTo("400000");
        assertThatThrownBy(() -> tk.bieuDo("QUY", 2031, null, 5)).hasMessageContaining("Quý");
    }

    @Test
    @DisplayName("#280 Biểu đồ theo khoảng ngày: mỗi ngày 1 điểm (qua tháng / năm), nhãn dd/MM, tổng khớp; 1 ngày; kiểm tra khoảng")
    void bieuDoKhoangNgay() {
        don("2030-12-30", 3, 1, null);
        don("2031-01-02", 3, 4, null);
        don("2031-01-02", 4, 9, null);     // đơn hủy: không vào doanh thu
        don("2031-01-05", 3, 2, null);     // ngoài khoảng
        LocalDate tu = LocalDate.of(2030, 12, 29), den = LocalDate.of(2031, 1, 3);
        var b = tk.bieuDo("NGAY", null, null, null, tu, den);
        assertThat(b.nhan()).containsExactly("29/12", "30/12", "31/12", "01/01", "02/01", "03/01");
        assertThat(b.tieuDe()).isEqualTo("29/12/2030 – 03/01/2031");
        assertThat(b.doanhThu().get(1)).isEqualByComparingTo("100000");
        assertThat(b.doanhThu().get(4)).isEqualByComparingTo("400000");
        assertThat(b.loiNhuan().get(4)).isEqualByComparingTo("160000");
        assertThat(b.tongDoanhThu()).isEqualByComparingTo("500000");

        var motNgay = tk.bieuDo("NGAY", null, null, null, LocalDate.of(2031, 1, 2), LocalDate.of(2031, 1, 2));
        assertThat(motNgay.nhan()).containsExactly("02/01");
        assertThat(motNgay.tieuDe()).isEqualTo("ngày 02/01/2031");
        assertThat(motNgay.tongDoanhThu()).isEqualByComparingTo("400000");

        assertThatThrownBy(() -> tk.bieuDo("NGAY", null, null, null, den, tu)).hasMessageContaining("Đến ngày phải sau");
        assertThatThrownBy(() -> tk.bieuDo("NGAY", null, null, null, null, den)).hasMessageContaining("Chọn từ ngày");
        assertThatThrownBy(() -> tk.bieuDo("NGAY", null, null, null, tu, tu.plusDays(ThongKeKyService.NGAY_TOI_DA)))
                .hasMessageContaining("tối đa 366");
        assertThat(tk.bieuDo("NGAY", null, null, null, tu, tu.plusDays(ThongKeKyService.NGAY_TOI_DA - 1)).nhan()).hasSize(366);
        assertThatThrownBy(() -> tk.bieuDo("THANG", null, 3, null, null, null)).hasMessageContaining("Chọn năm");
    }

    @Test
    @DisplayName("Bảng theo khoảng: top bán chạy, đơn theo trạng thái, khách tiềm năng có hạng, danh mục, ROI")
    @SuppressWarnings("unchecked")
    void khoang() {
        don("2031-03-10", 3, 5, idKhach);
        don("2031-03-11", 3, 1, idKhach);
        don("2031-03-11", 4, 1, null);
        Map<String, Object> m = tk.khoang(LocalDate.of(2031, 3, 1), LocalDate.of(2031, 3, 31), LocalDate.of(2031, 3, 31));
        var top = (List<Map<String, Object>>) m.get("topBanChay");
        assertThat(top.get(0).get("id")).isEqualTo(idSp);
        assertThat(((Number) top.get(0).get("daBan")).intValue()).isEqualTo(6);
        var tt = (List<Map<String, Object>>) m.get("donTheoTrangThai");
        assertThat(tt).anyMatch(r -> ((Number) r.get("trangThai")).intValue() == 3 && ((Number) r.get("soLuong")).intValue() == 2);
        var khach = (List<Map<String, Object>>) m.get("khachTiemNang");
        assertThat(khach.get(0).get("id")).isEqualTo(idKhach);
        assertThat(khach.get(0)).containsKeys("maHang", "tenHang");
        assertThat(((Number) khach.get(0).get("soDon")).intValue()).isEqualTo(2);
        assertThat((List<?>) m.get("theoDanhMuc")).isNotEmpty();
        var roi = (List<Map<String, Object>>) m.get("roi");
        assertThat(roi).anyMatch(r -> ten.equals(r.get("ten")) && new BigDecimal(r.get("roi").toString()).compareTo(new BigDecimal("66.7")) == 0);
        assertThat((List<?>) m.get("banCham")).allMatch(r -> r instanceof Map);
        assertThatThrownBy(() -> tk.khoang(LocalDate.of(2031, 3, 2), LocalDate.of(2031, 3, 1), LocalDate.now())).hasMessageContaining("sau từ ngày");
    }
}
