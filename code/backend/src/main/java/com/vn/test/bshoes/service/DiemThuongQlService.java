package com.vn.test.bshoes.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * #221: dữ liệu cho màn quản lý Điểm thưởng (Khuyến Mãi): tổng quan, thành viên, lịch sử điểm.
 * Chi tiêu 12 tháng và mốc hoạt động tính gộp bằng SQL cho cả danh sách (không gọi từng khách).
 */
@Service
public class DiemThuongQlService {

    public record ThanhVien(int id, String ma, String ten, String soDienThoai, String email, String maHang, String tenHang,
                            BigDecimal chiTieu12Thang, int diem, String hangKe, BigDecimal conThieuLenHang, Instant hanDiem) {
    }

    public record TongQuan(long diemLuuHanh, BigDecimal quyRaTien, long tichThangNay, long tichThangTruoc, long dungThangNay,
                           long dungThangTruoc, Map<String, Integer> soKhachTheoHang, List<ThanhVien> sapLenHang,
                           List<ThanhVien> sapHetHan, int ngayBaoTruoc) {
    }

    public record DongLichSu(int id, int idKhachHang, String maKhach, String tenKhach, int soDiem, String loai, String ghiChu,
                             String maHoaDon, Instant ngayTao) {
    }

    public record Trang<T>(List<T> noiDung, long tong, int trang, int moiTrang) {
    }

    /** Cộng điểm (số dương), dùng điểm (DUNG) — tách cho thẻ tổng quan. */
    static final String LOAI_TICH = "('TICH', 'SINH_NHAT', 'HOAN_DUNG')";

    private final JdbcTemplate jdbc;
    private final DiemThuongService diem;
    private final CauHinhDiemService cauHinh;

    public DiemThuongQlService(JdbcTemplate jdbc, DiemThuongService diem, CauHinhDiemService cauHinh) {
        this.jdbc = jdbc;
        this.diem = diem;
        this.cauHinh = cauHinh;
    }

    /** Toàn bộ thành viên (khách chưa xóa): chi tiêu 12 tháng, điểm, hạng, hạn điểm. */
    /** #222: gợi ý khách khi cộng / trừ điểm — lọc ngay trong SQL (không dấu: tên / mã / SĐT / email), tối đa {@code toiDa} khách. */
    public record GoiYKhach(int id, String ma, String ten, String soDienThoai, String email, int diem, String maHang, String tenHang) {
    }

    @Transactional(readOnly = true)
    public List<GoiYKhach> timKhach(String tuKhoa, int toiDa) {
        String q = boDau(tuKhoa).trim();
        if (q.isEmpty()) return List.of();
        String mau = "%" + q.replace("[", "[[]").replace("%", "[%]").replace("_", "[_]") + "%";
        String khongDau = "REPLACE(REPLACE(ISNULL(%s, ''), N'đ', 'd'), N'Đ', 'D') COLLATE Latin1_General_CI_AI LIKE ?";
        List<Object[]> hang = jdbc.query("SELECT TOP (?) id_khach_hang, ma_khach_hang, ten_khach_hang, so_dien_thoai, email, diem_tich_luy "
                        + "FROM khach_hang WHERE trang_thai_xoa = 0 AND (" + khongDau.formatted("ten_khach_hang") + " OR "
                        + khongDau.formatted("ma_khach_hang") + " OR " + khongDau.formatted("so_dien_thoai") + " OR "
                        + khongDau.formatted("email") + ") ORDER BY CASE WHEN so_dien_thoai = ? OR ma_khach_hang = ? THEN 0 ELSE 1 END, ten_khach_hang",
                (rs, i) -> new Object[]{rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getInt(6)},
                Math.max(1, Math.min(toiDa, 50)), mau, mau, mau, mau, q, q);
        return hang.stream().map(r -> {
            DiemThuongService.Hang h = diem.hangHienTai((Integer) r[0]);
            return new GoiYKhach((Integer) r[0], (String) r[1], (String) r[2], (String) r[3], (String) r[4], (Integer) r[5], h.name(), h.ten);
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<ThanhVien> thanhVien(String hangLoc, String tuKhoa) {
        cauHinh.lay();   // áp mốc hạng hiện hành
        int thang = diem.thangHetHan();
        String sql = """
                SELECT k.id_khach_hang, k.ma_khach_hang, k.ten_khach_hang, k.so_dien_thoai, k.email, k.diem_tich_luy,
                  ISNULL((SELECT SUM(h.tong_tien_phai_tra) FROM hoa_don h WHERE h.id_khach_hang = k.id_khach_hang AND h.trang_thai = 3
                          AND h.ngay_tao >= DATEADD(DAY, -365, SYSUTCDATETIME())), 0) AS chi_tieu,
                  (SELECT MAX(h.ngay_tao) FROM hoa_don h WHERE h.id_khach_hang = k.id_khach_hang AND h.trang_thai = 3) AS don_cuoi,
                  (SELECT MIN(l.ngay_tao) FROM lich_su_diem l WHERE l.id_khach_hang = k.id_khach_hang AND l.so_diem > 0
                     AND l.ngay_tao > ISNULL((SELECT MAX(l2.ngay_tao) FROM lich_su_diem l2 WHERE l2.id_khach_hang = k.id_khach_hang
                     AND l2.loai = 'HET_HAN'), '19000101')) AS cong_dau
                FROM khach_hang k WHERE k.trang_thai_xoa = 0 ORDER BY k.id_khach_hang""";
        List<ThanhVien> ds = jdbc.query(sql, (rs, i) -> {
            BigDecimal ct = rs.getBigDecimal("chi_tieu");
            DiemThuongService.Hang h = DiemThuongService.Hang.theoChiTieu(ct);
            DiemThuongService.Hang ke = h.ke();
            int d = rs.getInt("diem_tich_luy");
            Instant donCuoi = utc(rs, "don_cuoi");
            Instant congDau = utc(rs, "cong_dau");
            Instant moc = donCuoi == null ? congDau : congDau == null ? donCuoi : (donCuoi.isAfter(congDau) ? donCuoi : congDau);
            Instant han = d > 0 && moc != null ? moc.atZone(DiemThuongService.VN).plusMonths(thang).toInstant() : null;
            return new ThanhVien(rs.getInt("id_khach_hang"), rs.getString("ma_khach_hang"), rs.getString("ten_khach_hang"),
                    rs.getString("so_dien_thoai"), rs.getString("email"), h.name(), h.ten, ct, d, ke == null ? null : ke.ten,
                    ke == null ? BigDecimal.ZERO : BigDecimal.valueOf(ke.tuChiTieu).subtract(ct).max(BigDecimal.ZERO), han);
        });
        String q = boDau(tuKhoa);
        return ds.stream()
                .filter(t -> hangLoc == null || hangLoc.isBlank() || hangLoc.equals(t.maHang()))
                .filter(t -> q.isEmpty() || boDau(t.ten()).contains(q) || (t.ma() != null && t.ma().toLowerCase().contains(q))
                        || (t.soDienThoai() != null && t.soDienThoai().contains(q)) || (t.email() != null && t.email().toLowerCase().contains(q)))
                .toList();
    }

    /** Cột DATETIME do Hibernate ghi (Instant → giờ UTC) → Instant. JdbcTemplate + Timestamp sẽ hiểu theo giờ máy (lệch 7 tiếng). */
    static Instant utc(java.sql.ResultSet rs, String cot) throws java.sql.SQLException {
        java.time.LocalDateTime t = rs.getObject(cot, java.time.LocalDateTime.class);
        return t == null ? null : t.toInstant(java.time.ZoneOffset.UTC);
    }

    /** Instant → tham số so với cột giờ UTC. */
    static java.time.LocalDateTime thamSo(Instant t) {
        return java.time.LocalDateTime.ofInstant(t, java.time.ZoneOffset.UTC);
    }

    static String boDau(String s) {
        if (s == null) return "";
        return java.text.Normalizer.normalize(s.trim().toLowerCase(), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replace('đ', 'd');
    }

    /** Nhân viên có mã vai trò ADMIN / MANAGER (session chỉ giữ tên hiển thị vai trò). */
    public boolean laQuanLy(Integer idNhanVien) {
        if (idNhanVien == null) return false;
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM nhan_vien n JOIN vai_tro v ON v.id_vai_tro = n.id_vai_tro "
                + "WHERE n.id_nhan_vien = ? AND v.ma_vai_tro IN ('ADMIN', 'MANAGER')", Integer.class, idNhanVien);
        return n != null && n > 0;
    }

    @Transactional(readOnly = true)
    public TongQuan tongQuan(Instant bayGio) {
        var c = cauHinh.lay();
        List<ThanhVien> ds = thanhVien(null, null);
        long luuHanh = ds.stream().mapToLong(ThanhVien::diem).sum();
        ZonedDateTime vn = bayGio.atZone(DiemThuongService.VN);
        LocalDate dauThang = vn.toLocalDate().withDayOfMonth(1);
        Instant dauNay = dauThang.atStartOfDay(DiemThuongService.VN).toInstant();
        Instant dauTruoc = dauThang.minusMonths(1).atStartOfDay(DiemThuongService.VN).toInstant();
        long tichNay = tong(LOAI_TICH, true, dauNay, bayGio), tichTruoc = tong(LOAI_TICH, true, dauTruoc, dauNay);
        long dungNay = -tong("('DUNG')", false, dauNay, bayGio), dungTruoc = -tong("('DUNG')", false, dauTruoc, dauNay);
        Map<String, Integer> theoHang = new LinkedHashMap<>();
        for (DiemThuongService.Hang h : DiemThuongService.Hang.values()) theoHang.put(h.name(), 0);
        ds.forEach(t -> theoHang.merge(t.maHang(), 1, Integer::sum));
        List<ThanhVien> sapLen = ds.stream().filter(t -> t.hangKe() != null && t.conThieuLenHang().compareTo(BigDecimal.valueOf(1_000_000)) <= 0)
                .sorted((a, b) -> a.conThieuLenHang().compareTo(b.conThieuLenHang())).toList();
        Instant moc = bayGio.plus(java.time.Duration.ofDays(c.ngayBaoTruoc()));
        List<ThanhVien> sapHet = ds.stream().filter(t -> t.hanDiem() != null && t.hanDiem().isBefore(moc))
                .sorted((a, b) -> a.hanDiem().compareTo(b.hanDiem())).toList();
        return new TongQuan(luuHanh, BigDecimal.valueOf(luuHanh * c.giaTriDiem()), tichNay, tichTruoc, dungNay, dungTruoc,
                theoHang, sapLen, sapHet, c.ngayBaoTruoc());
    }

    private long tong(String loai, boolean chiDuong, Instant tu, Instant den) {
        Long v = jdbc.queryForObject("SELECT ISNULL(SUM(CAST(so_diem AS BIGINT)), 0) FROM lich_su_diem WHERE loai IN " + loai
                + (chiDuong ? " AND so_diem > 0" : "") + " AND ngay_tao >= ? AND ngay_tao < ?", Long.class,
                thamSo(tu), thamSo(den));
        return v == null ? 0 : v;
    }

    /** Lịch sử điểm toàn hệ thống: lọc khách / loại / khoảng ngày (yyyy-MM-dd, giờ VN) / từ khóa khách. */
    @Transactional(readOnly = true)
    public Trang<DongLichSu> lichSu(Integer idKhachHang, String loai, String tuNgay, String denNgay, String tuKhoa, int trang, int moiTrang) {
        int n = Math.max(1, Math.min(200, moiTrang));
        int t = Math.max(1, trang);
        List<String> dk = new ArrayList<>();
        List<Object> ts = new ArrayList<>();
        if (idKhachHang != null) { dk.add("l.id_khach_hang = ?"); ts.add(idKhachHang); }
        if (loai != null && !loai.isBlank()) { dk.add("l.loai = ?"); ts.add(loai.trim()); }
        if (tuNgay != null && !tuNgay.isBlank()) {
            dk.add("l.ngay_tao >= ?");
            ts.add(thamSo(LocalDate.parse(tuNgay).atStartOfDay(DiemThuongService.VN).toInstant()));
        }
        if (denNgay != null && !denNgay.isBlank()) {
            dk.add("l.ngay_tao < ?");
            ts.add(thamSo(LocalDate.parse(denNgay).plusDays(1).atStartOfDay(DiemThuongService.VN).toInstant()));
        }
        if (tuKhoa != null && !tuKhoa.isBlank()) {
            dk.add("(k.ten_khach_hang LIKE ? OR k.ma_khach_hang LIKE ? OR k.so_dien_thoai LIKE ?)");
            String q = "%" + tuKhoa.trim() + "%";
            ts.add(q); ts.add(q); ts.add(q);
        }
        String where = dk.isEmpty() ? "" : " WHERE " + String.join(" AND ", dk);
        String tu = " FROM lich_su_diem l JOIN khach_hang k ON k.id_khach_hang = l.id_khach_hang LEFT JOIN hoa_don h ON h.id_hoa_don = l.id_hoa_don";
        Long tong = jdbc.queryForObject("SELECT COUNT(*)" + tu + where, Long.class, ts.toArray());
        List<Object> ts2 = new ArrayList<>(ts);
        ts2.add((t - 1) * n);
        ts2.add(n);
        List<DongLichSu> ds = jdbc.query("SELECT l.id_lich_su_diem, l.id_khach_hang, k.ma_khach_hang, k.ten_khach_hang, l.so_diem, l.loai, l.ghi_chu, "
                        + "h.ma_hoa_don, l.ngay_tao" + tu + where + " ORDER BY l.ngay_tao DESC, l.id_lich_su_diem DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY",
                (rs, i) -> new DongLichSu(rs.getInt(1), rs.getInt(2), rs.getString(3), rs.getString(4), rs.getInt(5), rs.getString(6),
                        rs.getString(7), rs.getString(8), utc(rs, "ngay_tao")), ts2.toArray());
        return new Trang<>(ds, tong == null ? 0 : tong, t, n);
    }
}
