package com.vn.test.bshoes.service;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * #253: CA BÁN HÀNG toàn cửa hàng (tách khỏi ca làm việc / chấm công).
 * <ul>
 *   <li>Chỉ Admin / Quản lý mở ca (nhập tiền mặt đầu ca) và chốt ca. Tại 1 thời điểm chỉ 1 ca đang mở
 *       (chỉ mục UX_ca_ban_hang_dang_mo).</li>
 *   <li>Nhân viên (kiêm thu ngân) chỉ tạo / thanh toán hóa đơn tại quầy khi có ca đang mở; hóa đơn thanh toán gắn vào ca.</li>
 *   <li>Thu chi: Admin / Quản lý lập phiếu thu / chi (có loại, tiền mặt / chuyển khoản) trong ca đang mở; hủy được khi ca còn mở.</li>
 *   <li>Chốt ca: tiền mặt phải có = đầu ca + tiền mặt bán hàng + thu tiền mặt − chi tiền mặt; nhập tiền đếm thực tế,
 *       lệch thì bắt buộc lý do. Admin / Quản lý nào cũng chốt được.</li>
 * </ul>
 */
@Service
public class CaBanHangService {

    private static final DateTimeFormatter MA_NGAY = DateTimeFormatter.ofPattern("yyMMdd");
    public static final int DANG_MO = 0, DA_CHOT = 1;
    static final BigDecimal TOI_DA = BigDecimal.valueOf(1_000_000_000L);

    public record Ca(int id, String maCa, int idNvMo, String tenNvMo, Instant gioMo, BigDecimal tienDauCa, String ghiChuMo,
                     Integer idNvChot, String tenNvChot, Instant gioChot, int soDon, BigDecimal tienMat, BigDecimal chuyenKhoan,
                     BigDecimal khac, BigDecimal doanhThu, BigDecimal thuTienMat, BigDecimal chiTienMat, BigDecimal tongThu,
                     BigDecimal tongChi, BigDecimal tienMatDuKien, BigDecimal tienMatThucTe, BigDecimal chenhLech, String lyDoLech,
                     int trangThai, int soHoaDonCho) {
    }

    public record Loai(int id, String ten, String loai, boolean trangThai) {
    }

    public record Phieu(int id, String maPhieu, int idCa, int idLoai, String tenLoai, String loai, BigDecimal soTien, String hinhThuc,
                        String ghiChu, String tenNvLap, Instant thoiGian, boolean daHuy, String tenNvHuy, Instant thoiGianHuy, String lyDoHuy) {
    }

    public record HoaDonCa(int id, String ma, String tenKhach, BigDecimal tongTien, String tenNhanVien, Instant ngayTao, int trangThai) {
    }

    public record ChiTiet(Ca ca, List<Phieu> phieu, List<HoaDonCa> hoaDon) {
    }

    private final JdbcTemplate jdbc;
    private final CaLamService caLam;

    public CaBanHangService(JdbcTemplate jdbc, CaLamService caLam) {
        this.jdbc = jdbc;
        this.caLam = caLam;
    }

    private static LocalDateTime utc(LocalDateTime vn) {
        return LocalDateTime.ofInstant(vn.atZone(CaLamService.VN).toInstant(), ZoneOffset.UTC);
    }

    private static Instant docUtc(ResultSet rs, String cot) throws SQLException {
        LocalDateTime t = rs.getObject(cot, LocalDateTime.class);
        return t == null ? null : t.toInstant(ZoneOffset.UTC);
    }

    private static BigDecimal so(BigDecimal b) {
        return b == null ? BigDecimal.ZERO : b;
    }

    private static String chuoi(String s, int toiDa, String ten) {
        String t = s == null || s.isBlank() ? null : s.trim();
        if (t != null && t.length() > toiDa) throw new IllegalArgumentException(ten + " tối đa " + toiDa + " ký tự.");
        return t;
    }

    /** Chỉ Admin / Quản lý (ADMIN, MANAGER) được mở / chốt ca và lập / hủy phiếu thu chi. */
    void yeuCauQuanLy(Integer idNhanVien) {
        if (!caLam.laQuanLy(idNhanVien)) throw new IllegalStateException("Chỉ Admin hoặc Quản lý được quản lý ca bán hàng.");
    }

    // ================================================================ đọc ca

    private static final String SQL_CA = """
            SELECT c.*, m.ten_nhan_vien AS ten_nv_mo, ch.ten_nhan_vien AS ten_nv_chot
            FROM ca_ban_hang c
            JOIN nhan_vien m ON m.id_nhan_vien = c.id_nv_mo
            LEFT JOIN nhan_vien ch ON ch.id_nhan_vien = c.id_nv_chot""";

    private Ca docCa(ResultSet rs) throws SQLException {
        int tt = rs.getInt("trang_thai");
        Ca c = new Ca(rs.getInt("id_ca_ban_hang"), rs.getString("ma_ca"), rs.getInt("id_nv_mo"), rs.getString("ten_nv_mo"),
                docUtc(rs, "gio_mo"), rs.getBigDecimal("tien_dau_ca"), rs.getString("ghi_chu_mo"), (Integer) rs.getObject("id_nv_chot"),
                rs.getString("ten_nv_chot"), docUtc(rs, "gio_chot"), rs.getInt("so_don"), so(rs.getBigDecimal("tien_mat")),
                so(rs.getBigDecimal("chuyen_khoan")), so(rs.getBigDecimal("khac")), so(rs.getBigDecimal("doanh_thu")),
                so(rs.getBigDecimal("thu_tien_mat")), so(rs.getBigDecimal("chi_tien_mat")), so(rs.getBigDecimal("tong_thu")),
                so(rs.getBigDecimal("tong_chi")), rs.getBigDecimal("tien_mat_du_kien"), rs.getBigDecimal("tien_mat_thuc_te"),
                rs.getBigDecimal("chenh_lech"), rs.getString("ly_do_lech"), tt, 0);
        return c;
    }

    /** Ca đang mở thì điền số liệu tạm tính tại thời điểm hỏi. */
    private Ca dien(Ca c) {
        if (c == null || c.trangThai() != DANG_MO) return c;
        SoLieu s = soLieu(c.id(), c.tienDauCa());
        return new Ca(c.id(), c.maCa(), c.idNvMo(), c.tenNvMo(), c.gioMo(), c.tienDauCa(), c.ghiChuMo(), null, null, null, s.soDon,
                s.tienMat, s.chuyenKhoan, s.khac, s.doanhThu, s.thuTienMat, s.chiTienMat, s.tongThu, s.tongChi, s.tienMatDuKien,
                null, null, null, DANG_MO, s.soHoaDonCho);
    }

    public Ca caDangMo() {
        return jdbc.query(SQL_CA + " WHERE c.trang_thai = 0", (rs, i) -> docCa(rs)).stream().findFirst().map(this::dien).orElse(null);
    }

    public Ca ca(int id) {
        return jdbc.query(SQL_CA + " WHERE c.id_ca_ban_hang = ?", (rs, i) -> docCa(rs), id).stream().findFirst().map(this::dien)
                .orElseThrow(() -> new IllegalArgumentException("Ca bán hàng không tồn tại."));
    }

    record SoLieu(int soDon, BigDecimal tienMat, BigDecimal chuyenKhoan, BigDecimal khac, BigDecimal doanhThu, BigDecimal thuTienMat,
                  BigDecimal chiTienMat, BigDecimal tongThu, BigDecimal tongChi, BigDecimal tienMatDuKien, int soHoaDonCho) {
    }

    /** Doanh thu theo phương thức (dòng thanh toán thành công của hóa đơn gắn ca) + thu chi (phiếu chưa hủy). */
    SoLieu soLieu(int idCa, BigDecimal tienDauCa) {
        Map<String, Object> r = jdbc.queryForMap("""
                SELECT COUNT(DISTINCT CASE WHEN h.trang_thai <> 4 THEN h.id_hoa_don END) AS so_don,
                  ISNULL(SUM(CASE WHEN t.trang_thai = 1 AND pt.ma_phuong_thuc = 'CASH' THEN t.so_tien END), 0) AS tien_mat,
                  ISNULL(SUM(CASE WHEN t.trang_thai = 1 AND pt.ma_phuong_thuc IN ('BANK', 'QR') THEN t.so_tien END), 0) AS chuyen_khoan,
                  ISNULL(SUM(CASE WHEN t.trang_thai = 1 AND pt.ma_phuong_thuc NOT IN ('CASH', 'BANK', 'QR') THEN t.so_tien END), 0) AS khac
                FROM hoa_don h
                LEFT JOIN thanh_toan_hoa_don t ON t.id_hoa_don = h.id_hoa_don
                LEFT JOIN phuong_thuc_thanh_toan pt ON pt.id_phuong_thuc_thanh_toan = t.id_phuong_thuc_thanh_toan
                WHERE h.id_ca_ban_hang = ?""", idCa);
        Map<String, Object> p = jdbc.queryForMap("""
                SELECT ISNULL(SUM(CASE WHEN loai = 'THU' AND hinh_thuc = 'TIEN_MAT' THEN so_tien END), 0) AS thu_tm,
                  ISNULL(SUM(CASE WHEN loai = 'CHI' AND hinh_thuc = 'TIEN_MAT' THEN so_tien END), 0) AS chi_tm,
                  ISNULL(SUM(CASE WHEN loai = 'THU' THEN so_tien END), 0) AS thu,
                  ISNULL(SUM(CASE WHEN loai = 'CHI' THEN so_tien END), 0) AS chi
                FROM phieu_thu_chi WHERE id_ca_ban_hang = ? AND da_huy = 0""", idCa);
        Integer cho = jdbc.queryForObject("SELECT COUNT(*) FROM hoa_don WHERE trang_thai = 0 AND loai_hoa_don = 0", Integer.class);
        BigDecimal tm = (BigDecimal) r.get("tien_mat"), ck = (BigDecimal) r.get("chuyen_khoan"), kh = (BigDecimal) r.get("khac");
        BigDecimal thuTm = (BigDecimal) p.get("thu_tm"), chiTm = (BigDecimal) p.get("chi_tm");
        return new SoLieu(((Number) r.get("so_don")).intValue(), tm, ck, kh, tm.add(ck).add(kh), thuTm, chiTm, (BigDecimal) p.get("thu"),
                (BigDecimal) p.get("chi"), so(tienDauCa).add(tm).add(thuTm).subtract(chiTm), cho == null ? 0 : cho);
    }

    // ================================================================ mở / chốt

    @Transactional
    public Ca moCa(Integer idNhanVien, BigDecimal tienDauCa, String ghiChu, LocalDateTime bayGio) {
        yeuCauQuanLy(idNhanVien);
        if (tienDauCa == null || tienDauCa.signum() < 0) throw new IllegalArgumentException("Nhập tiền mặt đầu ca (0 nếu không có).");
        if (tienDauCa.compareTo(TOI_DA) > 0) throw new IllegalArgumentException("Tiền đầu ca quá lớn.");
        String gc = chuoi(ghiChu, 255, "Ghi chú");
        Ca dangMo = caDangMo();
        if (dangMo != null) throw new IllegalStateException("Đang có ca " + dangMo.maCa() + " mở — chốt ca đó trước khi mở ca mới.");
        String tienTo = "CBH" + bayGio.format(MA_NGAY) + "-";
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM ca_ban_hang WHERE ma_ca LIKE ?", Integer.class, tienTo + "%");
        try {
            jdbc.update("INSERT INTO ca_ban_hang (ma_ca, id_nv_mo, gio_mo, tien_dau_ca, ghi_chu_mo) VALUES (?, ?, ?, ?, ?)",
                    tienTo + String.format("%02d", (n == null ? 0 : n) + 1), idNhanVien, utc(bayGio.withNano(0)), tienDauCa, gc);
        } catch (DuplicateKeyException e) {
            throw new IllegalStateException("Vừa có người khác mở ca bán hàng — tải lại để xem ca đang mở.");
        }
        return caDangMo();
    }

    @Transactional
    public Ca chotCa(Integer idNhanVien, BigDecimal tienMatThucTe, String lyDo, LocalDateTime bayGio) {
        yeuCauQuanLy(idNhanVien);
        Ca c = caDangMo();
        if (c == null) throw new IllegalStateException("Không có ca bán hàng nào đang mở.");
        if (tienMatThucTe == null || tienMatThucTe.signum() < 0) throw new IllegalArgumentException("Nhập tiền mặt thực tế đếm được trong két.");
        if (tienMatThucTe.compareTo(TOI_DA) > 0) throw new IllegalArgumentException("Tiền mặt quá lớn.");
        BigDecimal lech = tienMatThucTe.subtract(c.tienMatDuKien());
        String ld = chuoi(lyDo, 255, "Lý do");
        if (lech.signum() != 0 && ld == null) {
            throw new IllegalArgumentException("Tiền mặt " + (lech.signum() > 0 ? "thừa " : "thiếu ")
                    + String.format("%,d", lech.abs().toBigInteger()).replace(',', '.') + " ₫ so với sổ sách — nhập lý do chênh lệch.");
        }
        jdbc.update("""
                UPDATE ca_ban_hang SET id_nv_chot = ?, gio_chot = ?, so_don = ?, tien_mat = ?, chuyen_khoan = ?, khac = ?, doanh_thu = ?,
                  thu_tien_mat = ?, chi_tien_mat = ?, tong_thu = ?, tong_chi = ?, tien_mat_du_kien = ?, tien_mat_thuc_te = ?, chenh_lech = ?,
                  ly_do_lech = ?, trang_thai = 1
                WHERE id_ca_ban_hang = ? AND trang_thai = 0""",
                idNhanVien, utc(bayGio.withNano(0)), c.soDon(), c.tienMat(), c.chuyenKhoan(), c.khac(), c.doanhThu(), c.thuTienMat(),
                c.chiTienMat(), c.tongThu(), c.tongChi(), c.tienMatDuKien(), tienMatThucTe, lech, lech.signum() == 0 ? null : ld, c.id());
        return ca(c.id());
    }

    // ================================================================ bán tại quầy

    /** Gọi trước khi tạo / thanh toán hóa đơn tại quầy: phải có ca bán hàng đang mở. */
    public void yeuCauCaMo() {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM ca_ban_hang WHERE trang_thai = 0", Integer.class);
        if (n == null || n == 0) {
            throw new IllegalStateException("Chưa mở ca bán hàng — nhờ Quản lý hoặc Admin mở ca rồi mới bán hàng tại quầy được.");
        }
    }

    /** Hóa đơn tại quầy vừa thanh toán → gắn vào ca đang mở. */
    @Transactional
    public void ganHoaDon(int idHoaDon) {
        jdbc.update("UPDATE hoa_don SET id_ca_ban_hang = (SELECT id_ca_ban_hang FROM ca_ban_hang WHERE trang_thai = 0) "
                + "WHERE id_hoa_don = ? AND loai_hoa_don = 0 AND id_ca_ban_hang IS NULL", idHoaDon);
    }

    // ================================================================ thu chi

    private static final String SQL_PHIEU = """
            SELECT p.*, l.ten_loai, nl.ten_nhan_vien AS ten_nv_lap, nh.ten_nhan_vien AS ten_nv_huy
            FROM phieu_thu_chi p
            JOIN loai_thu_chi l ON l.id_loai = p.id_loai
            JOIN nhan_vien nl ON nl.id_nhan_vien = p.id_nv_lap
            LEFT JOIN nhan_vien nh ON nh.id_nhan_vien = p.id_nv_huy""";

    private Phieu docPhieu(ResultSet rs) throws SQLException {
        return new Phieu(rs.getInt("id_phieu"), rs.getString("ma_phieu"), rs.getInt("id_ca_ban_hang"), rs.getInt("id_loai"),
                rs.getString("ten_loai"), rs.getString("loai"), rs.getBigDecimal("so_tien"), rs.getString("hinh_thuc"), rs.getString("ghi_chu"),
                rs.getString("ten_nv_lap"), docUtc(rs, "thoi_gian"), rs.getBoolean("da_huy"), rs.getString("ten_nv_huy"),
                docUtc(rs, "thoi_gian_huy"), rs.getString("ly_do_huy"));
    }

    public List<Phieu> phieuCuaCa(int idCa) {
        return jdbc.query(SQL_PHIEU + " WHERE p.id_ca_ban_hang = ? ORDER BY p.id_phieu DESC", (rs, i) -> docPhieu(rs), idCa);
    }

    @Transactional
    public Phieu lapPhieu(Integer idNhanVien, Integer idLoai, BigDecimal soTien, String hinhThuc, String ghiChu, LocalDateTime bayGio) {
        yeuCauQuanLy(idNhanVien);
        Ca c = caDangMo();
        if (c == null) throw new IllegalStateException("Chưa có ca bán hàng đang mở — mở ca trước khi lập phiếu thu chi.");
        if (idLoai == null) throw new IllegalArgumentException("Chọn loại thu / chi.");
        Loai l = jdbc.query("SELECT id_loai, ten_loai, loai, trang_thai FROM loai_thu_chi WHERE id_loai = ?",
                (rs, i) -> new Loai(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getBoolean(4)), idLoai).stream().findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Loại thu / chi không tồn tại."));
        if (!l.trangThai()) throw new IllegalStateException("Loại \"" + l.ten() + "\" đang ngừng dùng.");
        if (soTien == null || soTien.signum() <= 0) throw new IllegalArgumentException("Số tiền phải lớn hơn 0.");
        if (soTien.compareTo(TOI_DA) > 0) throw new IllegalArgumentException("Số tiền quá lớn.");
        if (soTien.stripTrailingZeros().scale() > 0) throw new IllegalArgumentException("Số tiền phải là số nguyên (đồng).");
        String ht = hinhThuc == null ? "" : hinhThuc.trim().toUpperCase();
        if (!ht.equals("TIEN_MAT") && !ht.equals("CHUYEN_KHOAN")) throw new IllegalArgumentException("Chọn hình thức: tiền mặt hoặc chuyển khoản.");
        String gc = chuoi(ghiChu, 255, "Ghi chú");
        if ("CHI".equals(l.loai()) && "TIEN_MAT".equals(ht)) {
            BigDecimal con = c.tienMatDuKien();
            if (soTien.compareTo(con) > 0) {
                throw new IllegalStateException("Két chỉ còn " + String.format("%,d", con.toBigInteger()).replace(',', '.')
                        + " ₫ tiền mặt theo sổ sách — không chi tiền mặt quá số này.");
            }
        }
        String tienTo = ("THU".equals(l.loai()) ? "PT" : "PC") + bayGio.format(MA_NGAY) + "-";
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM phieu_thu_chi WHERE ma_phieu LIKE ?", Integer.class, tienTo + "%");
        String ma = tienTo + String.format("%03d", (n == null ? 0 : n) + 1);
        jdbc.update("INSERT INTO phieu_thu_chi (ma_phieu, id_ca_ban_hang, id_loai, loai, so_tien, hinh_thuc, ghi_chu, id_nv_lap, thoi_gian) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)", ma, c.id(), l.id(), l.loai(), soTien, ht, gc, idNhanVien, utc(bayGio.withNano(0)));
        return jdbc.query(SQL_PHIEU + " WHERE p.ma_phieu = ?", (rs, i) -> docPhieu(rs), ma).get(0);
    }

    @Transactional
    public Phieu huyPhieu(Integer idNhanVien, int idPhieu, String lyDo, LocalDateTime bayGio) {
        yeuCauQuanLy(idNhanVien);
        Phieu p = jdbc.query(SQL_PHIEU + " WHERE p.id_phieu = ?", (rs, i) -> docPhieu(rs), idPhieu).stream().findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Phiếu không tồn tại."));
        if (p.daHuy()) throw new IllegalStateException("Phiếu " + p.maPhieu() + " đã hủy.");
        Integer mo = jdbc.queryForObject("SELECT COUNT(*) FROM ca_ban_hang WHERE id_ca_ban_hang = ? AND trang_thai = 0", Integer.class, p.idCa());
        if (mo == null || mo == 0) throw new IllegalStateException("Ca của phiếu đã chốt — không hủy được.");
        String ld = chuoi(lyDo, 255, "Lý do");
        if (ld == null) throw new IllegalArgumentException("Nhập lý do hủy phiếu.");
        jdbc.update("UPDATE phieu_thu_chi SET da_huy = 1, id_nv_huy = ?, thoi_gian_huy = ?, ly_do_huy = ? WHERE id_phieu = ? AND da_huy = 0",
                idNhanVien, utc(bayGio.withNano(0)), ld, idPhieu);
        return jdbc.query(SQL_PHIEU + " WHERE p.id_phieu = ?", (rs, i) -> docPhieu(rs), idPhieu).get(0);
    }

    // ================================================================ loại thu chi

    public List<Loai> dsLoai(Boolean chiDangDung) {
        return jdbc.query("SELECT id_loai, ten_loai, loai, trang_thai FROM loai_thu_chi"
                        + (Boolean.TRUE.equals(chiDangDung) ? " WHERE trang_thai = 1" : "") + " ORDER BY loai DESC, ten_loai",
                (rs, i) -> new Loai(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getBoolean(4)));
    }

    @Transactional
    public Loai luuLoai(Integer id, String ten, String loai, Boolean trangThai, String nguoi) {
        String t = chuoi(ten, 100, "Tên loại");
        if (t == null) throw new IllegalArgumentException("Nhập tên loại.");
        String lo = loai == null ? "" : loai.trim().toUpperCase();
        if (!lo.equals("THU") && !lo.equals("CHI")) throw new IllegalArgumentException("Chọn loại thu hoặc chi.");
        Integer trung = jdbc.queryForObject("SELECT COUNT(*) FROM loai_thu_chi WHERE ten_loai = ? AND loai = ? AND id_loai <> ?",
                Integer.class, t, lo, id == null ? -1 : id);
        if (trung != null && trung > 0) throw new IllegalArgumentException("Đã có loại \"" + t + "\".");
        boolean hd = trangThai == null || trangThai;
        if (id == null) {
            jdbc.update("INSERT INTO loai_thu_chi (ten_loai, loai, trang_thai, nguoi_tao) VALUES (?, ?, ?, ?)", t, lo, hd, nguoi);
        } else {
            Integer daDung = jdbc.queryForObject("SELECT COUNT(*) FROM phieu_thu_chi WHERE id_loai = ? AND loai <> ?", Integer.class, id, lo);
            if (daDung != null && daDung > 0) throw new IllegalStateException("Loại đã có phiếu — không đổi thu ↔ chi được.");
            if (jdbc.update("UPDATE loai_thu_chi SET ten_loai = ?, loai = ?, trang_thai = ? WHERE id_loai = ?", t, lo, hd, id) == 0) {
                throw new IllegalArgumentException("Loại không tồn tại.");
            }
        }
        return dsLoai(false).stream().filter(x -> x.ten().equals(t) && x.loai().equals(lo)).findFirst().orElseThrow();
    }

    // ================================================================ lịch sử

    public List<Ca> danhSach(LocalDate tuNgay, LocalDate denNgay) {
        if (tuNgay == null || denNgay == null) throw new IllegalArgumentException("Chọn khoảng ngày.");
        if (denNgay.isBefore(tuNgay)) throw new IllegalArgumentException("Đến ngày phải sau từ ngày.");
        return jdbc.query(SQL_CA + " WHERE CAST(DATEADD(HOUR, 7, c.gio_mo) AS DATE) BETWEEN ? AND ? ORDER BY c.gio_mo DESC",
                (rs, i) -> docCa(rs), tuNgay, denNgay).stream().map(this::dien).toList();
    }

    public Map<String, Object> tong(List<Ca> ds) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("soCa", ds.size());
        m.put("soDon", ds.stream().mapToInt(Ca::soDon).sum());
        m.put("doanhThu", ds.stream().map(Ca::doanhThu).reduce(BigDecimal.ZERO, BigDecimal::add));
        m.put("tienMat", ds.stream().map(Ca::tienMat).reduce(BigDecimal.ZERO, BigDecimal::add));
        m.put("chuyenKhoan", ds.stream().map(Ca::chuyenKhoan).reduce(BigDecimal.ZERO, BigDecimal::add));
        m.put("tongThu", ds.stream().map(Ca::tongThu).reduce(BigDecimal.ZERO, BigDecimal::add));
        m.put("tongChi", ds.stream().map(Ca::tongChi).reduce(BigDecimal.ZERO, BigDecimal::add));
        m.put("chenhLech", ds.stream().map(c -> so(c.chenhLech())).reduce(BigDecimal.ZERO, BigDecimal::add));
        return m;
    }

    public ChiTiet chiTiet(int id) {
        Ca c = ca(id);
        List<HoaDonCa> hd = new ArrayList<>(jdbc.query("""
                SELECT h.id_hoa_don, h.ma_hoa_don, ISNULL(h.ten_nguoi_nhan, N'Khách lẻ') AS ten_khach, h.tong_tien_phai_tra,
                       n.ten_nhan_vien, h.ngay_tao, h.trang_thai
                FROM hoa_don h LEFT JOIN nhan_vien n ON n.id_nhan_vien = h.id_nhan_vien
                WHERE h.id_ca_ban_hang = ? ORDER BY h.id_hoa_don DESC""",
                (rs, i) -> new HoaDonCa(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getBigDecimal(4), rs.getString(5),
                        docUtc(rs, "ngay_tao"), rs.getInt(7)), id));
        return new ChiTiet(c, phieuCuaCa(id), hd);
    }
}
