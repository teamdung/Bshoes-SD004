package com.vn.test.bshoes.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * #229: thống kê theo kỳ cho màn Thống kê — 4 ô (hôm nay / tuần / tháng / năm, so với cùng kỳ trước), biểu đồ doanh thu
 * + lợi nhuận theo tháng / quý / năm, và các bảng theo khoảng ngày.
 * <p>Cùng quy ước với ThongKeRepository: doanh thu = tong_tien_phai_tra của hóa đơn Hoàn thành (3); ngày theo giờ VN
 * ({@code DATEADD(HOUR, 7, ngay_tao)}); đếm đơn bỏ hóa đơn chờ ở quầy (0 + POS). Lợi nhuận = doanh thu − giá vốn
 * (so_luong × gia_nhap; biến thể chưa có giá nhập tính giá vốn 0).
 */
@Service
public class ThongKeKyService {

    static final String NGAY_VN = "CAST(DATEADD(HOUR, 7, hd.ngay_tao) AS DATE)";
    static final String DON = "NOT (hd.trang_thai = 0 AND hd.loai_hoa_don = 0)";

    public record SoLieu(BigDecimal doanhThu, BigDecimal loiNhuan, int soSanPhamBan, int soDon, int hoanThanh, int huy, int xuLy) {
    }

    public record The(String ma, String ten, LocalDate tuNgay, LocalDate denNgay, SoLieu nay, SoLieu truoc, Integer phanTramDoi) {
    }

    private static final java.time.format.DateTimeFormatter NGAY_VN_FMT = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final java.time.format.DateTimeFormatter NHAN_NGAY = java.time.format.DateTimeFormatter.ofPattern("dd/MM");

    public record BieuDo(String tieuDe, List<String> nhan, List<BigDecimal> doanhThu, List<BigDecimal> loiNhuan,
                         BigDecimal tongDoanhThu, BigDecimal tongLoiNhuan) {
    }

    private final JdbcTemplate jdbc;
    private final DiemThuongService diem;

    public ThongKeKyService(JdbcTemplate jdbc, DiemThuongService diem) {
        this.jdbc = jdbc;
        this.diem = diem;
    }

    private static BigDecimal bd(Object o) {
        return o == null ? BigDecimal.ZERO : new BigDecimal(o.toString());
    }

    private static int so(Object o) {
        return o == null ? 0 : ((Number) o).intValue();
    }

    // ============================================================ số liệu 1 khoảng

    public SoLieu soLieu(LocalDate tu, LocalDate den) {
        Map<String, Object> r = jdbc.queryForMap("SELECT COUNT(*) AS so_don, "
                + "SUM(CASE WHEN hd.trang_thai = 3 THEN 1 ELSE 0 END) AS hoan_thanh, SUM(CASE WHEN hd.trang_thai = 4 THEN 1 ELSE 0 END) AS huy, "
                + "ISNULL(SUM(CASE WHEN hd.trang_thai = 3 THEN hd.tong_tien_phai_tra END), 0) AS doanh_thu "
                + "FROM hoa_don hd WHERE " + DON + " AND " + NGAY_VN + " BETWEEN ? AND ?", tu, den);
        Map<String, Object> c = jdbc.queryForMap("SELECT ISNULL(SUM(hdct.so_luong), 0) AS sl, ISNULL(SUM(hdct.so_luong * ISNULL(spct.gia_nhap, 0)), 0) AS gv "
                + "FROM hoa_don_chi_tiet hdct JOIN hoa_don hd ON hd.id_hoa_don = hdct.id_hoa_don "
                + "JOIN san_pham_chi_tiet spct ON spct.id_san_pham_chi_tiet = hdct.id_san_pham_chi_tiet "
                + "WHERE hd.trang_thai = 3 AND " + NGAY_VN + " BETWEEN ? AND ?", tu, den);
        int soDon = so(r.get("so_don")), ht = so(r.get("hoan_thanh")), huy = so(r.get("huy"));
        BigDecimal dt = bd(r.get("doanh_thu"));
        return new SoLieu(dt, dt.subtract(bd(c.get("gv"))), so(c.get("sl")), soDon, ht, huy, soDon - ht - huy);
    }

    static Integer phanTram(BigDecimal nay, BigDecimal truoc) {
        if (truoc == null || truoc.signum() == 0) return null;
        return nay.subtract(truoc).multiply(BigDecimal.valueOf(100)).divide(truoc, 0, RoundingMode.HALF_UP).intValue();
    }

    /** 4 ô: hôm nay / tuần này / tháng này / năm nay — mỗi ô so với cùng kỳ trước (cùng số ngày đã qua). */
    public List<The> bonKy(LocalDate homNay) {
        LocalDate thu2 = homNay.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate dauThang = homNay.withDayOfMonth(1), dauNam = homNay.withDayOfYear(1);
        List<The> ds = new ArrayList<>();
        ds.add(the("HOM_NAY", "Hôm nay", homNay, homNay, homNay.minusDays(1), homNay.minusDays(1)));
        ds.add(the("TUAN", "Tuần này", thu2, homNay, thu2.minusWeeks(1), homNay.minusWeeks(1)));
        ds.add(the("THANG", "Tháng này", dauThang, homNay, dauThang.minusMonths(1), homNay.minusMonths(1)));
        ds.add(the("NAM", "Năm nay", dauNam, homNay, dauNam.minusYears(1), homNay.minusYears(1)));
        return ds;
    }

    private The the(String ma, String ten, LocalDate tu, LocalDate den, LocalDate tuTruoc, LocalDate denTruoc) {
        SoLieu nay = soLieu(tu, den), truoc = soLieu(tuTruoc, denTruoc);
        return new The(ma, ten, tu, den, nay, truoc, phanTram(nay.doanhThu(), truoc.doanhThu()));
    }

    // ============================================================ biểu đồ

    /** Doanh thu + giá vốn theo từng ngày (giờ VN) trong [tu, den]. */
    private Map<LocalDate, BigDecimal[]> theoNgay(LocalDate tu, LocalDate den) {
        Map<LocalDate, BigDecimal[]> m = new LinkedHashMap<>();
        jdbc.query("SELECT " + NGAY_VN + " AS ngay, SUM(hd.tong_tien_phai_tra) AS dt FROM hoa_don hd "
                        + "WHERE hd.trang_thai = 3 AND " + NGAY_VN + " BETWEEN ? AND ? GROUP BY " + NGAY_VN,
                rs -> { m.computeIfAbsent(rs.getObject("ngay", LocalDate.class), k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO})[0] = rs.getBigDecimal("dt"); },
                tu, den);
        jdbc.query("SELECT " + NGAY_VN + " AS ngay, SUM(hdct.so_luong * ISNULL(spct.gia_nhap, 0)) AS gv FROM hoa_don_chi_tiet hdct "
                        + "JOIN hoa_don hd ON hd.id_hoa_don = hdct.id_hoa_don JOIN san_pham_chi_tiet spct ON spct.id_san_pham_chi_tiet = hdct.id_san_pham_chi_tiet "
                        + "WHERE hd.trang_thai = 3 AND " + NGAY_VN + " BETWEEN ? AND ? GROUP BY " + NGAY_VN,
                rs -> { m.computeIfAbsent(rs.getObject("ngay", LocalDate.class), k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO})[1] = rs.getBigDecimal("gv"); },
                tu, den);
        return m;
    }

    /** #280: khoảng ngày tự chọn tối đa 366 ngày (1 năm nhuận). */
    public static final int NGAY_TOI_DA = 366;

    public BieuDo bieuDo(String kieu, int nam, Integer thang, Integer quy) {
        return bieuDo(kieu, nam, thang, quy, null, null);
    }

    /**
     * kieu = THANG (từng ngày của tháng), QUY (từng tuần của quý: tuần 1 = 7 ngày đầu quý), NAM (từng tháng),
     * NGAY (#280: từng ngày từ tuNgay đến denNgay, tối đa {@link #NGAY_TOI_DA} ngày; nam / thang / quy bỏ qua).
     * Các kỳ cùng kiểu có cùng số điểm (THANG lấy 31 điểm) để vẽ so sánh 2 kỳ trên cùng trục; NGAY so sánh 2 khoảng
     * cùng số ngày (giao diện tự tính ngày cuối của khoảng so sánh).
     */
    public BieuDo bieuDo(String kieu, Integer nam, Integer thang, Integer quy, LocalDate tuNgay, LocalDate denNgay) {
        String k = kieu == null ? "THANG" : kieu.toUpperCase();
        if (!"NGAY".equals(k) && nam == null) throw new IllegalArgumentException("Chọn năm.");
        LocalDate tu, den;
        String tieuDe;
        int soDiem;
        switch (k) {
            case "NGAY" -> {
                if (tuNgay == null || denNgay == null) throw new IllegalArgumentException("Chọn từ ngày và đến ngày.");
                if (denNgay.isBefore(tuNgay)) throw new IllegalArgumentException("Đến ngày phải sau từ ngày.");
                long n = ChronoUnit.DAYS.between(tuNgay, denNgay) + 1;
                if (n > NGAY_TOI_DA) throw new IllegalArgumentException("Khoảng ngày tối đa " + NGAY_TOI_DA + " ngày.");
                tu = tuNgay; den = denNgay; soDiem = (int) n;
                tieuDe = tu.equals(den) ? "ngày " + NGAY_VN_FMT.format(tu) : NGAY_VN_FMT.format(tu) + " – " + NGAY_VN_FMT.format(den);
            }
            case "NAM" -> { tu = LocalDate.of(nam, 1, 1); den = LocalDate.of(nam, 12, 31); tieuDe = "năm " + nam; soDiem = 12; }
            case "QUY" -> {
                int q = quy == null ? 1 : quy;
                if (q < 1 || q > 4) throw new IllegalArgumentException("Quý từ 1 đến 4.");
                tu = LocalDate.of(nam, (q - 1) * 3 + 1, 1); den = tu.plusMonths(3).minusDays(1); tieuDe = "Q" + q + "/" + nam;
                soDiem = (int) ((ChronoUnit.DAYS.between(tu, den)) / 7) + 1;
            }
            case "THANG" -> {
                int t = thang == null ? 1 : thang;
                if (t < 1 || t > 12) throw new IllegalArgumentException("Tháng từ 1 đến 12.");
                tu = LocalDate.of(nam, t, 1); den = tu.plusMonths(1).minusDays(1); tieuDe = "tháng " + String.format("%02d", t) + "/" + nam;
                soDiem = 31;
            }
            default -> throw new IllegalArgumentException("Kiểu biểu đồ: NGAY, THANG, QUY hoặc NAM.");
        }
        BigDecimal[] dt = new BigDecimal[soDiem], gv = new BigDecimal[soDiem];
        java.util.Arrays.fill(dt, BigDecimal.ZERO);
        java.util.Arrays.fill(gv, BigDecimal.ZERO);
        for (var e : theoNgay(tu, den).entrySet()) {
            int i = switch (k) {
                case "NAM" -> e.getKey().getMonthValue() - 1;
                case "QUY" -> (int) (ChronoUnit.DAYS.between(tu, e.getKey()) / 7);
                case "NGAY" -> (int) ChronoUnit.DAYS.between(tu, e.getKey());
                default -> e.getKey().getDayOfMonth() - 1;
            };
            if (i < 0 || i >= soDiem) continue;
            dt[i] = dt[i].add(e.getValue()[0]);
            gv[i] = gv[i].add(e.getValue()[1]);
        }
        List<String> nhan = new ArrayList<>();
        List<BigDecimal> ln = new ArrayList<>();
        for (int i = 0; i < soDiem; i++) {
            nhan.add(switch (k) { case "NAM" -> "T" + (i + 1); case "QUY" -> "Tuần " + (i + 1);
                case "NGAY" -> NHAN_NGAY.format(tu.plusDays(i)); default -> String.valueOf(i + 1); });
            ln.add(dt[i].subtract(gv[i]));
        }
        BigDecimal tong = List.of(dt).stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return new BieuDo(tieuDe, nhan, List.of(dt), ln, tong, ln.stream().reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    // ============================================================ bảng theo khoảng ngày

    public Map<String, Object> khoang(LocalDate tu, LocalDate den, LocalDate homNay) {
        if (tu == null || den == null) throw new IllegalArgumentException("Chọn từ ngày và đến ngày.");
        if (den.isBefore(tu)) throw new IllegalArgumentException("Đến ngày phải sau từ ngày.");
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tuNgay", tu);
        m.put("denNgay", den);
        m.put("tong", soLieu(tu, den));

        m.put("topBanChay", jdbc.queryForList("""
                SELECT TOP 10 sp.id_san_pham AS id, sp.ma_san_pham AS ma, sp.ten_san_pham AS ten, SUM(hdct.so_luong) AS daBan,
                  SUM(hdct.thanh_tien) AS doanhThu,
                  (SELECT ISNULL(SUM(x.so_luong_ton), 0) FROM san_pham_chi_tiet x WHERE x.id_san_pham = sp.id_san_pham AND x.trang_thai_xoa = 0) AS ton
                FROM hoa_don_chi_tiet hdct JOIN hoa_don hd ON hd.id_hoa_don = hdct.id_hoa_don
                JOIN san_pham_chi_tiet spct ON spct.id_san_pham_chi_tiet = hdct.id_san_pham_chi_tiet
                JOIN san_pham sp ON sp.id_san_pham = spct.id_san_pham
                WHERE hd.trang_thai = 3 AND""" + " " + NGAY_VN + " BETWEEN ? AND ? "
                + "GROUP BY sp.id_san_pham, sp.ma_san_pham, sp.ten_san_pham ORDER BY daBan DESC, doanhThu DESC", tu, den));

        List<Map<String, Object>> tt = jdbc.queryForList("SELECT hd.trang_thai AS trangThai, COUNT(*) AS soLuong FROM hoa_don hd WHERE "
                + DON + " AND " + NGAY_VN + " BETWEEN ? AND ? GROUP BY hd.trang_thai", tu, den);
        m.put("donTheoTrangThai", tt);

        List<Map<String, Object>> khach = jdbc.queryForList("""
                SELECT TOP 10 k.id_khach_hang AS id, k.ma_khach_hang AS ma, k.ten_khach_hang AS ten, k.so_dien_thoai AS soDienThoai,
                  COUNT(*) AS soDon, SUM(hd.tong_tien_phai_tra) AS tongChiTieu
                FROM hoa_don hd JOIN khach_hang k ON k.id_khach_hang = hd.id_khach_hang
                WHERE hd.trang_thai = 3 AND""" + " " + NGAY_VN + " BETWEEN ? AND ? "
                + "GROUP BY k.id_khach_hang, k.ma_khach_hang, k.ten_khach_hang, k.so_dien_thoai ORDER BY tongChiTieu DESC", tu, den);
        for (Map<String, Object> r : khach) {
            var h = diem.hangHienTai(((Number) r.get("id")).intValue());
            r.put("maHang", h.name());
            r.put("tenHang", h.ten);
        }
        m.put("khachTiemNang", khach);

        // bán chậm: sản phẩm đang bán còn tồn, bán ít nhất trong khoảng; số ngày chưa bán tính tới hôm nay (đơn Hoàn thành gần nhất)
        List<Map<String, Object>> cham = jdbc.queryForList("""
                SELECT TOP 10 sp.id_san_pham AS id, sp.ma_san_pham AS ma, sp.ten_san_pham AS ten, t.ton,
                  ISNULL(b.daBan, 0) AS daBan, lc.lanCuoi
                FROM san_pham sp
                JOIN (SELECT id_san_pham, SUM(so_luong_ton) AS ton FROM san_pham_chi_tiet WHERE trang_thai_xoa = 0 GROUP BY id_san_pham) t
                  ON t.id_san_pham = sp.id_san_pham
                LEFT JOIN (SELECT spct.id_san_pham, SUM(hdct.so_luong) AS daBan FROM hoa_don_chi_tiet hdct
                           JOIN hoa_don hd ON hd.id_hoa_don = hdct.id_hoa_don
                           JOIN san_pham_chi_tiet spct ON spct.id_san_pham_chi_tiet = hdct.id_san_pham_chi_tiet
                           WHERE hd.trang_thai = 3 AND CAST(DATEADD(HOUR, 7, hd.ngay_tao) AS DATE) BETWEEN ? AND ?
                           GROUP BY spct.id_san_pham) b ON b.id_san_pham = sp.id_san_pham
                LEFT JOIN (SELECT spct.id_san_pham, MAX(CAST(DATEADD(HOUR, 7, hd.ngay_tao) AS DATE)) AS lanCuoi FROM hoa_don_chi_tiet hdct
                           JOIN hoa_don hd ON hd.id_hoa_don = hdct.id_hoa_don
                           JOIN san_pham_chi_tiet spct ON spct.id_san_pham_chi_tiet = hdct.id_san_pham_chi_tiet
                           WHERE hd.trang_thai = 3 GROUP BY spct.id_san_pham) lc ON lc.id_san_pham = sp.id_san_pham
                WHERE sp.trang_thai_xoa = 0 AND sp.trang_thai = 1 AND t.ton > 0
                ORDER BY ISNULL(b.daBan, 0) ASC, t.ton DESC""", tu, den);
        for (Map<String, Object> r : cham) {
            Object lc = r.get("lanCuoi");
            LocalDate lanCuoi = lc == null ? null : (lc instanceof java.sql.Date d ? d.toLocalDate() : (LocalDate) lc);
            r.put("lanCuoi", lanCuoi);
            r.put("soNgayChuaBan", lanCuoi == null ? null : ChronoUnit.DAYS.between(lanCuoi, homNay));
        }
        m.put("banCham", cham);

        m.put("theoDanhMuc", jdbc.queryForList("""
                SELECT lsp.ten_loai_san_pham AS ten, SUM(hdct.thanh_tien) AS doanhThu, SUM(hdct.so_luong) AS daBan
                FROM hoa_don_chi_tiet hdct JOIN hoa_don hd ON hd.id_hoa_don = hdct.id_hoa_don
                JOIN san_pham_chi_tiet spct ON spct.id_san_pham_chi_tiet = hdct.id_san_pham_chi_tiet
                JOIN san_pham sp ON sp.id_san_pham = spct.id_san_pham
                JOIN loai_san_pham lsp ON lsp.id_loai_san_pham = sp.id_loai_san_pham
                WHERE hd.trang_thai = 3 AND""" + " " + NGAY_VN + " BETWEEN ? AND ? "
                + "GROUP BY lsp.ten_loai_san_pham ORDER BY doanhThu DESC", tu, den));

        // ROI chỉ cho sản phẩm mà mọi dòng bán đều có giá nhập (thiếu giá nhập thì ROI bị thổi phồng)
        m.put("roi", jdbc.queryForList("""
                SELECT TOP 8 sp.ten_san_pham AS ten, SUM(hdct.thanh_tien) AS doanhThu, SUM(hdct.so_luong * spct.gia_nhap) AS giaVon,
                  CAST((SUM(hdct.thanh_tien) - SUM(hdct.so_luong * spct.gia_nhap)) * 100.0 / NULLIF(SUM(hdct.so_luong * spct.gia_nhap), 0) AS DECIMAL(9, 1)) AS roi
                FROM hoa_don_chi_tiet hdct JOIN hoa_don hd ON hd.id_hoa_don = hdct.id_hoa_don
                JOIN san_pham_chi_tiet spct ON spct.id_san_pham_chi_tiet = hdct.id_san_pham_chi_tiet
                JOIN san_pham sp ON sp.id_san_pham = spct.id_san_pham
                WHERE hd.trang_thai = 3 AND""" + " " + NGAY_VN + " BETWEEN ? AND ? "
                + "GROUP BY sp.id_san_pham, sp.ten_san_pham HAVING COUNT(spct.gia_nhap) = COUNT(*) AND SUM(hdct.so_luong * spct.gia_nhap) > 0 "
                + "ORDER BY roi DESC", tu, den));
        return m;
    }
}
