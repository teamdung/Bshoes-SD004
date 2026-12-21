package com.vn.test.bshoes.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * CA LÀM VIỆC (#226, #253): ca mẫu, xếp lịch nhân viên, CHẤM CÔNG. Ca bán hàng (tiền, thu chi) tách riêng ở
 * {@link CaBanHangService}.
 * <ul>
 *   <li>Chấm công: nhân viên bấm Vào ca từ {@link #MO_SOM_PHUT} phút trước giờ bắt đầu đến trước giờ kết thúc ca được
 *       xếp, rồi bấm Tan ca. Đi muộn / về sớm khi lệch quá {@link #CHO_PHEP_PHUT} phút.</li>
 *   <li>#272 ca gãy: ca mẫu có thể có khoảng 2 (VD 08:00–12:00 + 17:00–21:00), xếp lịch 1 lần; chấm công Vào / Tan theo
 *       TỪNG khoảng (cham_cong.khoang 1 / 2) — nút Vào ca / Tan ca tự nhận khoảng hiện tại; giờ làm = tổng các khoảng.</li>
 *   <li>Quản lý / Admin sửa giờ vào / ra (quên bấm, bấm nhầm) — bắt buộc lý do; xóa giờ vào → coi như vắng.</li>
 *   <li>Bảng chấm công: theo khoảng ngày, mỗi nhân viên số ca xếp / đi làm / vắng / muộn / về sớm, giờ theo lịch và giờ làm thực tế.</li>
 * </ul>
 * Giờ VN cho ngày làm / giờ ca; cột DATETIME lưu UTC như các bảng khác.
 */
@Service
public class CaLamService {

    public static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    public static final int MO_SOM_PHUT = 15;
    /** #253: lệch giờ vào / ra trong khoảng này không tính đi muộn / về sớm. */
    public static final int CHO_PHEP_PHUT = 5;
    private static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter NGAY_NGAN = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter GIO = DateTimeFormatter.ofPattern("HH:mm");

    /** #272: ca gãy có khoảng 2 (gioBatDau2 / gioKetThuc2), null = ca 1 khoảng. khungGio: "08:00–12:00, 17:00–21:00". */
    public record Ca(int id, String tenCa, String gioBatDau, String gioKetThuc, String gioBatDau2, String gioKetThuc2,
                     String khungGio, String moTa, boolean trangThai) {
    }

    /** #272: chấm công một khoảng của ca (so = 1 / 2); trạng thái như của lịch. */
    public record Khoang(int so, String gioBatDau, String gioKetThuc, Instant gioVao, Instant gioRa, int phutMuon, int phutVeSom,
                         int phutLam, String trangThai) {
    }

    /**
     * Lịch + chấm công. trangThai: SAP_TOI · CO_THE_VAO · DANG_LAM · CHUA_RA (hết ca chưa bấm Tan ca) · DA_XONG · VANG.
     * phutMuon / phutVeSom: 0 nếu trong {@link #CHO_PHEP_PHUT} phút; phutLam: từ vào tới ra (0 nếu chưa ra).
     */
    public record Lich(int id, int idNhanVien, String maNhanVien, String tenNhanVien, int idCa, String tenCa, String gioBatDau,
                       String gioKetThuc, LocalDate ngayLam, String ghiChu, Instant gioVao, Instant gioRa, int phutMuon,
                       int phutVeSom, int phutLam, int phutLich, String nguoiSua, String lyDoSua, String trangThai, boolean suaDuoc,
                       String khungGio, List<Khoang> khoang, Integer khoangHienTai, String gioVaoTu) {
    }

    /** Một dòng bảng chấm công (một nhân viên trong khoảng ngày). */
    public record DongCong(int idNhanVien, String maNhanVien, String tenNhanVien, int soCaXep, int soCaLam, int soVang,
                           int soMuon, int soVeSom, int soChuaRa, int phutLich, int phutLam) {
    }

    public record BangCong(List<DongCong> nhanVien, List<Lich> chiTiet, DongCong tong) {
    }

    /** Màn Lịch của tôi: ca hôm nay (bấm Vào ca / Tan ca), ca đang làm, tổng giờ tháng này. */
    public record TrangThaiCuaToi(List<Lich> caHomNay, Lich dangLam, DongCong thangNay, boolean quanLy) {
    }

    private final JdbcTemplate jdbc;
    private final ThongBaoNhanVienService thongBao;

    public CaLamService(JdbcTemplate jdbc, ThongBaoNhanVienService thongBao) {
        this.jdbc = jdbc;
        this.thongBao = thongBao;
    }

    // ================================================================ tiện ích giờ

    public static LocalDateTime bayGioVN() {
        return LocalDateTime.now(VN);
    }

    private static LocalDateTime utc(Instant t) {
        return LocalDateTime.ofInstant(t, ZoneOffset.UTC);
    }

    private static LocalDateTime vnSangUtc(LocalDateTime vn) {
        return utc(vn.atZone(VN).toInstant());
    }

    private static Instant docUtc(ResultSet rs, String cot) throws SQLException {
        LocalDateTime t = rs.getObject(cot, LocalDateTime.class);
        return t == null ? null : t.toInstant(ZoneOffset.UTC);
    }

    private static String hhmm(LocalTime t) {
        return t == null ? null : t.format(GIO);
    }

    static LocalTime gio(String s, String ten) {
        if (s == null || s.isBlank()) throw new IllegalArgumentException("Nhập " + ten + ".");
        try {
            return LocalTime.parse(s.trim().length() == 5 ? s.trim() : s.trim().substring(0, 5));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException(ten.substring(0, 1).toUpperCase() + ten.substring(1) + " không hợp lệ (HH:mm).");
        }
    }

    // ================================================================ quyền

    /** Mã vai trò thật (ADMIN / MANAGER / STAFF) — session chỉ giữ tên hiển thị. */
    public String maVaiTro(Integer idNhanVien) {
        if (idNhanVien == null) return null;
        List<String> ds = jdbc.queryForList("SELECT v.ma_vai_tro FROM nhan_vien n JOIN vai_tro v ON v.id_vai_tro = n.id_vai_tro "
                + "WHERE n.id_nhan_vien = ?", String.class, idNhanVien);
        return ds.isEmpty() ? null : ds.get(0);
    }

    public boolean laQuanLy(Integer idNhanVien) {
        String ma = maVaiTro(idNhanVien);
        return "ADMIN".equals(ma) || "MANAGER".equals(ma);
    }

    // ================================================================ ca mẫu

    /** "08:00–12:00" hoặc "08:00–12:00, 17:00–21:00". */
    static String khung(LocalTime bd, LocalTime kt, LocalTime bd2, LocalTime kt2) {
        return hhmm(bd) + "–" + hhmm(kt) + (bd2 == null ? "" : ", " + hhmm(bd2) + "–" + hhmm(kt2));
    }

    public List<Ca> danhSachCa(String q, Boolean trangThai) {
        String k = DiemThuongQlService.boDau(q);
        return jdbc.query("SELECT id_ca, ten_ca, gio_bat_dau, gio_ket_thuc, mo_ta, trang_thai, gio_bat_dau_2, gio_ket_thuc_2 FROM ca_lam_viec "
                        + "WHERE trang_thai_xoa = 0 ORDER BY gio_bat_dau, gio_ket_thuc, ten_ca", (rs, i) -> {
                    LocalTime bd = rs.getObject(3, LocalTime.class), kt = rs.getObject(4, LocalTime.class);
                    LocalTime bd2 = rs.getObject(7, LocalTime.class), kt2 = rs.getObject(8, LocalTime.class);
                    return new Ca(rs.getInt(1), rs.getString(2), hhmm(bd), hhmm(kt), hhmm(bd2), hhmm(kt2), khung(bd, kt, bd2, kt2),
                            rs.getString(5), rs.getBoolean(6));
                })
                .stream()
                .filter(c -> trangThai == null || c.trangThai() == trangThai)
                .filter(c -> k.isEmpty() || DiemThuongQlService.boDau(c.tenCa()).contains(k) || DiemThuongQlService.boDau(c.moTa()).contains(k))
                .toList();
    }

    @Transactional
    public Ca luuCa(Integer id, String tenCa, String gioBatDau, String gioKetThuc, String moTa, Boolean trangThai, String nguoi) {
        return luuCa(id, tenCa, gioBatDau, gioKetThuc, null, null, moTa, trangThai, nguoi);
    }

    /** #272: khoảng 2 (ca gãy) không bắt buộc; có thì phải sau khoảng 1 (có giờ nghỉ giữa) và dài ít nhất 30 phút. */
    @Transactional
    public Ca luuCa(Integer id, String tenCa, String gioBatDau, String gioKetThuc, String gioBatDau2, String gioKetThuc2,
                    String moTa, Boolean trangThai, String nguoi) {
        String ten = tenCa == null ? "" : tenCa.trim().replaceAll("\\s+", " ");
        if (ten.isEmpty()) throw new IllegalArgumentException("Nhập tên ca.");
        if (ten.length() > 100) throw new IllegalArgumentException("Tên ca tối đa 100 ký tự.");
        LocalTime bd = gio(gioBatDau, "giờ bắt đầu"), kt = gio(gioKetThuc, "giờ kết thúc");
        if (!kt.isAfter(bd)) throw new IllegalArgumentException("Giờ kết thúc phải sau giờ bắt đầu (ca không qua đêm).");
        if (Duration.between(bd, kt).toMinutes() < 30) throw new IllegalArgumentException("Ca phải dài ít nhất 30 phút.");
        boolean coK2 = (gioBatDau2 != null && !gioBatDau2.isBlank()) || (gioKetThuc2 != null && !gioKetThuc2.isBlank());
        LocalTime bd2 = coK2 ? gio(gioBatDau2, "giờ bắt đầu khoảng 2") : null, kt2 = coK2 ? gio(gioKetThuc2, "giờ kết thúc khoảng 2") : null;
        if (coK2) {
            if (!bd2.isAfter(kt)) throw new IllegalArgumentException("Khoảng 2 phải bắt đầu sau khi khoảng 1 kết thúc (có giờ nghỉ giữa).");
            if (!kt2.isAfter(bd2)) throw new IllegalArgumentException("Giờ kết thúc khoảng 2 phải sau giờ bắt đầu khoảng 2 (ca không qua đêm).");
            if (Duration.between(bd2, kt2).toMinutes() < 30) throw new IllegalArgumentException("Khoảng 2 phải dài ít nhất 30 phút.");
        }
        String mt = moTa == null || moTa.isBlank() ? null : moTa.trim();
        if (mt != null && mt.length() > 255) throw new IllegalArgumentException("Mô tả tối đa 255 ký tự.");
        Integer trung = jdbc.queryForObject("SELECT COUNT(*) FROM ca_lam_viec WHERE trang_thai_xoa = 0 AND ten_ca = ? AND id_ca <> ?",
                Integer.class, ten, id == null ? -1 : id);
        if (trung != null && trung > 0) throw new IllegalArgumentException("Đã có ca tên \"" + ten + "\".");
        boolean hd = trangThai == null || trangThai;
        if (id == null) {
            jdbc.update("INSERT INTO ca_lam_viec (ten_ca, gio_bat_dau, gio_ket_thuc, gio_bat_dau_2, gio_ket_thuc_2, mo_ta, trang_thai, nguoi_tao) "
                    + "VALUES (?, CAST(? AS TIME(0)), CAST(? AS TIME(0)), CAST(? AS TIME(0)), CAST(? AS TIME(0)), ?, ?, ?)",
                    ten, bd.toString(), kt.toString(), coK2 ? bd2.toString() : null, coK2 ? kt2.toString() : null, mt, hd, nguoi);
            id = jdbc.queryForObject("SELECT MAX(id_ca) FROM ca_lam_viec WHERE ten_ca = ? AND trang_thai_xoa = 0", Integer.class, ten);
        } else {
            CaGio cu = caGio(id);
            boolean doiGio = !bd.equals(cu.bd()) || !kt.equals(cu.kt()) || !java.util.Objects.equals(bd2, cu.bd2()) || !java.util.Objects.equals(kt2, cu.kt2());
            if (doiGio) {
                Integer dangDung = jdbc.queryForObject("SELECT COUNT(*) FROM lich_lam_viec WHERE id_ca = ? AND da_huy = 0 AND ngay_lam >= ?",
                        Integer.class, id, bayGioVN().toLocalDate());
                if (dangDung != null && dangDung > 0) {
                    throw new IllegalStateException("Ca đang có " + dangDung + " lịch từ hôm nay trở đi — không đổi giờ được (tạo ca mới hoặc hủy các lịch đó trước).");
                }
            }
            jdbc.update("UPDATE ca_lam_viec SET ten_ca = ?, gio_bat_dau = CAST(? AS TIME(0)), gio_ket_thuc = CAST(? AS TIME(0)), "
                    + "gio_bat_dau_2 = CAST(? AS TIME(0)), gio_ket_thuc_2 = CAST(? AS TIME(0)), mo_ta = ?, trang_thai = ?, nguoi_cap_nhat = ?, "
                    + "ngay_cap_nhat = SYSUTCDATETIME() WHERE id_ca = ?", ten, bd.toString(), kt.toString(),
                    coK2 ? bd2.toString() : null, coK2 ? kt2.toString() : null, mt, hd, nguoi, id);
        }
        int idCa = id;
        return danhSachCa(null, null).stream().filter(c -> c.id() == idCa).findFirst().orElseThrow();
    }

    @Transactional
    public void doiTrangThaiCa(int id, boolean hoatDong, String nguoi) {
        if (jdbc.update("UPDATE ca_lam_viec SET trang_thai = ?, nguoi_cap_nhat = ?, ngay_cap_nhat = SYSUTCDATETIME() WHERE id_ca = ? AND trang_thai_xoa = 0",
                hoatDong, nguoi, id) == 0) throw new IllegalArgumentException("Ca không tồn tại.");
    }

    // ================================================================ lịch

    private static final String SQL_LICH = """
            SELECT l.id_lich, l.id_nhan_vien, n.ma_nhan_vien, n.ten_nhan_vien, l.id_ca, c.ten_ca, c.gio_bat_dau, c.gio_ket_thuc,
                   c.gio_bat_dau_2, c.gio_ket_thuc_2, l.ngay_lam, l.ghi_chu
            FROM lich_lam_viec l
            JOIN nhan_vien n ON n.id_nhan_vien = l.id_nhan_vien
            JOIN ca_lam_viec c ON c.id_ca = l.id_ca
            WHERE l.da_huy = 0""";

    private static LocalDateTime vn(Instant t) {
        return t == null ? null : LocalDateTime.ofInstant(t, VN);
    }

    /** Một dòng lịch chưa ghép chấm công. */
    private record LichTho(int id, int idNhanVien, String ma, String ten, int idCa, String tenCa, LocalTime bd, LocalTime kt,
                           LocalTime bd2, LocalTime kt2, LocalDate ngay, String ghiChu) {
    }

    /** Một bản ghi chấm công (một khoảng). */
    private record ChamTho(int idLich, int khoang, Instant vao, Instant ra, String nguoiSua, String lyDoSua) {
    }

    private static LichTho docTho(ResultSet rs) throws SQLException {
        return new LichTho(rs.getInt("id_lich"), rs.getInt("id_nhan_vien"), rs.getString("ma_nhan_vien"), rs.getString("ten_nhan_vien"),
                rs.getInt("id_ca"), rs.getString("ten_ca"), rs.getObject("gio_bat_dau", LocalTime.class), rs.getObject("gio_ket_thuc", LocalTime.class),
                rs.getObject("gio_bat_dau_2", LocalTime.class), rs.getObject("gio_ket_thuc_2", LocalTime.class),
                rs.getObject("ngay_lam", LocalDate.class), rs.getString("ghi_chu"));
    }

    /** Chấm công của các lịch (theo id) → id_lich → danh sách khoảng. */
    private Map<Integer, List<ChamTho>> chamCong(List<LichTho> ls) {
        Map<Integer, List<ChamTho>> m = new java.util.HashMap<>();
        for (int i = 0; i < ls.size(); i += 1000) {
            List<LichTho> phan = ls.subList(i, Math.min(ls.size(), i + 1000));
            String ids = phan.stream().map(l -> String.valueOf(l.id())).reduce((x, y) -> x + "," + y).orElse("0");
            jdbc.query("SELECT id_lich, khoang, gio_vao, gio_ra, nguoi_sua, ly_do_sua FROM cham_cong WHERE id_lich IN (" + ids + ")", rs -> {
                ChamTho c = new ChamTho(rs.getInt("id_lich"), rs.getInt("khoang"), docUtc(rs, "gio_vao"), docUtc(rs, "gio_ra"),
                        rs.getString("nguoi_sua"), rs.getString("ly_do_sua"));
                m.computeIfAbsent(c.idLich(), k -> new ArrayList<>()).add(c);
            });
        }
        return m;
    }

    private List<Lich> ghep(List<LichTho> ls, LocalDateTime bayGio) {
        Map<Integer, List<ChamTho>> cc = chamCong(ls);
        return ls.stream().map(l -> docLich(l, cc.getOrDefault(l.id(), List.of()), bayGio)).toList();
    }

    /** Trạng thái một khoảng theo giờ hiện tại. */
    private static String trangThaiKhoang(LocalDateTime batDau, LocalDateTime ketThuc, Instant vao, Instant ra, LocalDateTime bayGio) {
        if (vao == null) {
            if (!bayGio.isBefore(ketThuc)) return "VANG";
            return !bayGio.isBefore(batDau.minusMinutes(MO_SOM_PHUT)) ? "CO_THE_VAO" : "SAP_TOI";
        }
        if (ra == null) return bayGio.isBefore(ketThuc) ? "DANG_LAM" : "CHUA_RA";
        return "DA_XONG";
    }

    private Lich docLich(LichTho t, List<ChamTho> cc, LocalDateTime bayGio) {
        List<LocalTime[]> gios = new ArrayList<>();
        gios.add(new LocalTime[]{t.bd(), t.kt()});
        if (t.bd2() != null && t.kt2() != null) gios.add(new LocalTime[]{t.bd2(), t.kt2()});
        List<Khoang> ks = new ArrayList<>();
        String nguoiSua = null, lyDoSua = null;
        int muon = 0, veSom = 0, lam = 0, phutLich = 0;
        for (int i = 0; i < gios.size(); i++) {
            int so = i + 1;
            LocalTime bd = gios.get(i)[0], kt = gios.get(i)[1];
            ChamTho c = cc.stream().filter(x -> x.khoang() == so).findFirst().orElse(null);
            Instant vao = c == null ? null : c.vao(), ra = c == null ? null : c.ra();
            LocalDateTime batDau = t.ngay().atTime(bd), ketThuc = t.ngay().atTime(kt);
            int m = 0, v = 0, lm = 0;
            if (vao != null) {
                long x = Duration.between(batDau, vn(vao)).toMinutes();
                m = x > CHO_PHEP_PHUT ? (int) x : 0;
            }
            if (ra != null) {
                long x = Duration.between(vn(ra), ketThuc).toMinutes();
                v = x > CHO_PHEP_PHUT ? (int) x : 0;
                lm = (int) Math.max(0, Duration.between(vao, ra).toMinutes());
            }
            if (c != null && c.lyDoSua() != null) { nguoiSua = c.nguoiSua(); lyDoSua = c.lyDoSua(); }
            muon += m; veSom += v; lam += lm; phutLich += (int) Duration.between(bd, kt).toMinutes();
            ks.add(new Khoang(so, hhmm(bd), hhmm(kt), vao, ra, m, v, lm, trangThaiKhoang(batDau, ketThuc, vao, ra, bayGio)));
        }
        // trạng thái cả ca: khoảng đang làm / chưa tan → có thể vào → sắp tới → (tất cả đã qua) vắng hết hoặc đã làm
        Khoang hienTai = null;
        String tt = null;
        for (String uuTien : List.of("DANG_LAM", "CHUA_RA", "CO_THE_VAO", "SAP_TOI")) {
            hienTai = ks.stream().filter(k -> uuTien.equals(k.trangThai())).findFirst().orElse(null);
            if (hienTai != null) { tt = uuTien; break; }
        }
        if (tt == null) tt = ks.stream().allMatch(k -> "VANG".equals(k.trangThai())) ? "VANG" : "DA_XONG";
        String vaoTu = hienTai != null && ("SAP_TOI".equals(tt) || "CO_THE_VAO".equals(tt))
                ? hhmm(LocalTime.parse(hienTai.gioBatDau()).minusMinutes(MO_SOM_PHUT)) : null;
        Instant vaoDau = ks.stream().map(Khoang::gioVao).filter(java.util.Objects::nonNull).findFirst().orElse(null);
        boolean conMo = ks.stream().anyMatch(k -> k.gioVao() != null && k.gioRa() == null);
        Instant raCuoi = conMo ? null : ks.stream().map(Khoang::gioRa).filter(java.util.Objects::nonNull).reduce((x, y) -> y).orElse(null);
        boolean sua = vaoDau == null && !t.ngay().isBefore(bayGio.toLocalDate());
        LocalTime ktCuoi = gios.get(gios.size() - 1)[1];
        return new Lich(t.id(), t.idNhanVien(), t.ma(), t.ten(), t.idCa(), t.tenCa(), hhmm(t.bd()), hhmm(ktCuoi), t.ngay(), t.ghiChu(),
                vaoDau, raCuoi, muon, veSom, lam, phutLich, nguoiSua, lyDoSua, tt, sua,
                khung(t.bd(), t.kt(), t.bd2(), t.kt2()), ks, hienTai == null ? null : hienTai.so(), vaoTu);
    }

    /** Nhân viên đang làm (để chọn khi xếp lịch / lọc). */
    public List<Map<String, Object>> nhanVienDangLam() {
        return jdbc.query("SELECT n.id_nhan_vien, n.ma_nhan_vien, n.ten_nhan_vien, v.ten_vai_tro, v.ma_vai_tro FROM nhan_vien n "
                        + "JOIN vai_tro v ON v.id_vai_tro = n.id_vai_tro WHERE n.trang_thai = 1 AND n.trang_thai_xoa = 0 ORDER BY n.ma_nhan_vien",
                (rs, i) -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", rs.getInt(1));
                    m.put("ma", rs.getString(2));
                    m.put("ten", rs.getString(3));
                    m.put("vaiTro", rs.getString(4));
                    m.put("maVaiTro", rs.getString(5));
                    return m;
                });
    }

    public List<Lich> danhSachLich(LocalDate tuNgay, LocalDate denNgay, Integer idNhanVien, Integer idCa, String q, LocalDateTime bayGio) {
        if (tuNgay == null || denNgay == null) throw new IllegalArgumentException("Chọn khoảng ngày.");
        if (denNgay.isBefore(tuNgay)) throw new IllegalArgumentException("Đến ngày phải sau từ ngày.");
        if (tuNgay.plusDays(366).isBefore(denNgay)) throw new IllegalArgumentException("Khoảng ngày tối đa 1 năm.");
        StringBuilder sql = new StringBuilder(SQL_LICH).append(" AND l.ngay_lam BETWEEN ? AND ?");
        List<Object> ts = new ArrayList<>(List.of(tuNgay, denNgay));
        if (idNhanVien != null) { sql.append(" AND l.id_nhan_vien = ?"); ts.add(idNhanVien); }
        if (idCa != null) { sql.append(" AND l.id_ca = ?"); ts.add(idCa); }
        sql.append(" ORDER BY l.ngay_lam, c.gio_bat_dau, n.ma_nhan_vien");
        String k = DiemThuongQlService.boDau(q);
        return ghep(jdbc.query(sql.toString(), (rs, i) -> docTho(rs), ts.toArray()), bayGio).stream()
                .filter(l -> k.isEmpty() || DiemThuongQlService.boDau(l.tenNhanVien()).contains(k) || l.maNhanVien().toLowerCase().contains(k))
                .toList();
    }

    private Lich lich(int idLich, LocalDateTime bayGio) {
        List<Lich> ds = ghep(jdbc.query(SQL_LICH + " AND l.id_lich = ?", (rs, i) -> docTho(rs), idLich), bayGio);
        if (ds.isEmpty()) throw new IllegalArgumentException("Lịch không tồn tại hoặc đã hủy.");
        return ds.get(0);
    }

    private record CaGio(int id, String ten, LocalTime bd, LocalTime kt, LocalTime bd2, LocalTime kt2, boolean hoatDong) {
        /** Giờ kết thúc cuối cùng của ca (khoảng 2 nếu có). */
        LocalTime ktCuoi() { return kt2 != null ? kt2 : kt; }
        String khungGio() { return khung(bd, kt, bd2, kt2); }
        List<LocalTime[]> khoang() {
            return bd2 == null ? List.<LocalTime[]>of(new LocalTime[]{bd, kt}) : List.of(new LocalTime[]{bd, kt}, new LocalTime[]{bd2, kt2});
        }
    }

    private CaGio caGio(Integer idCa) {
        if (idCa == null) throw new IllegalArgumentException("Chọn ca làm việc.");
        List<CaGio> ds = jdbc.query("SELECT id_ca, ten_ca, gio_bat_dau, gio_ket_thuc, trang_thai, gio_bat_dau_2, gio_ket_thuc_2 FROM ca_lam_viec "
                        + "WHERE id_ca = ? AND trang_thai_xoa = 0",
                (rs, i) -> new CaGio(rs.getInt(1), rs.getString(2), rs.getObject(3, LocalTime.class), rs.getObject(4, LocalTime.class),
                        rs.getObject(6, LocalTime.class), rs.getObject(7, LocalTime.class), rs.getBoolean(5)), idCa);
        if (ds.isEmpty()) throw new IllegalArgumentException("Ca không tồn tại.");
        return ds.get(0);
    }

    private String tenNhanVienLam(Integer idNhanVien) {
        if (idNhanVien == null) throw new IllegalArgumentException("Chọn nhân viên.");
        List<String> ds = jdbc.queryForList("SELECT ten_nhan_vien FROM nhan_vien WHERE id_nhan_vien = ? AND trang_thai = 1 AND trang_thai_xoa = 0",
                String.class, idNhanVien);
        if (ds.isEmpty()) throw new IllegalArgumentException("Nhân viên không tồn tại hoặc đã nghỉ.");
        return ds.get(0);
    }

    /** Ca đã xếp của NV trong ngày có khoảng giờ chồng với một khoảng của `ca` — "Ca sáng (08:00–12:00)"; null nếu không chồng. */
    private String chongGio(int idNhanVien, LocalDate ngay, CaGio ca, int boQuaIdLich) {
        List<CaGio> khac = jdbc.query("SELECT c.id_ca, c.ten_ca, c.gio_bat_dau, c.gio_ket_thuc, c.trang_thai, c.gio_bat_dau_2, c.gio_ket_thuc_2 "
                        + "FROM lich_lam_viec l JOIN ca_lam_viec c ON c.id_ca = l.id_ca WHERE l.id_nhan_vien = ? AND l.ngay_lam = ? AND l.da_huy = 0 AND l.id_lich <> ?",
                (rs, i) -> new CaGio(rs.getInt(1), rs.getString(2), rs.getObject(3, LocalTime.class), rs.getObject(4, LocalTime.class),
                        rs.getObject(6, LocalTime.class), rs.getObject(7, LocalTime.class), rs.getBoolean(5)),
                idNhanVien, ngay, boQuaIdLich);
        for (CaGio k : khac) {
            for (LocalTime[] a : ca.khoang()) {
                for (LocalTime[] b : k.khoang()) {
                    if (a[0].isBefore(b[1]) && b[0].isBefore(a[1])) return k.ten() + " (" + k.khungGio() + ")";
                }
            }
        }
        return null;
    }

    /** Phân ca (1 hoặc nhiều ngày) — lỗi ở ngày nào thì không thêm ngày nào, báo đủ các ngày lỗi. */
    @Transactional
    public int themLich(Integer idNhanVien, Integer idCa, List<LocalDate> ngays, String ghiChu, String nguoi, LocalDateTime bayGio) {
        String tenNv = tenNhanVienLam(idNhanVien);
        CaGio ca = caGio(idCa);
        if (!ca.hoatDong()) throw new IllegalStateException("Ca \"" + ca.ten() + "\" đang ngừng — bật lại ca trước khi xếp lịch.");
        TreeSet<LocalDate> ds = new TreeSet<>(ngays == null ? List.of() : ngays.stream().filter(java.util.Objects::nonNull).toList());
        if (ds.isEmpty()) throw new IllegalArgumentException("Chọn ít nhất 1 ngày.");
        if (ds.size() > 62) throw new IllegalArgumentException("Mỗi lần phân tối đa 62 ngày.");
        String gc = ghiChu == null || ghiChu.isBlank() ? null : ghiChu.trim();
        if (gc != null && gc.length() > 255) throw new IllegalArgumentException("Ghi chú tối đa 255 ký tự.");
        LocalDate homNay = bayGio.toLocalDate();
        List<String> loi = new ArrayList<>();
        for (LocalDate d : ds) {
            if (d.isBefore(homNay)) { loi.add(d.format(NGAY) + ": ngày đã qua"); continue; }
            if (d.equals(homNay) && !bayGio.toLocalTime().isBefore(ca.ktCuoi())) { loi.add(d.format(NGAY) + ": ca đã kết thúc"); continue; }
            String trung = chongGio(idNhanVien, d, ca, -1);
            if (trung != null) loi.add(d.format(NGAY) + ": trùng giờ " + trung);
        }
        if (!loi.isEmpty()) {
            throw new IllegalStateException(tenNv + " — không phân được ca " + ca.ten() + ": " + String.join("; ", loi) + ".");
        }
        for (LocalDate d : ds) {
            jdbc.update("INSERT INTO lich_lam_viec (id_nhan_vien, id_ca, ngay_lam, ghi_chu, nguoi_tao) VALUES (?, ?, ?, ?, ?)",
                    idNhanVien, idCa, d, gc, nguoi);
        }
        String danhSachNgay = ds.size() <= 7 ? ds.stream().map(d -> d.format(NGAY_NGAN)).reduce((a, b) -> a + ", " + b).orElse("")
                : ds.first().format(NGAY_NGAN) + " … " + ds.last().format(NGAY_NGAN) + " (" + ds.size() + " ngày)";
        thongBao.ghi(idNhanVien, "Bạn được xếp " + ds.size() + " ca mới",
                ca.ten() + " " + ca.khungGio() + ": " + danhSachNgay + (gc != null ? " · " + gc : ""), "/lich-lam-viec/cua-toi");
        return ds.size();
    }

    @Transactional
    public Lich suaLich(int idLich, Integer idCa, LocalDate ngayLam, String ghiChu, String nguoi, LocalDateTime bayGio) {
        Lich cu = lich(idLich, bayGio);
        if (cu.gioVao() != null) throw new IllegalStateException("Nhân viên đã vào ca này — không sửa được.");
        if (cu.ngayLam().isBefore(bayGio.toLocalDate())) throw new IllegalStateException("Lịch ngày đã qua — chỉ xem, không sửa.");
        CaGio ca = caGio(idCa == null ? cu.idCa() : idCa);
        if (!ca.hoatDong() && ca.id() != cu.idCa()) throw new IllegalStateException("Ca \"" + ca.ten() + "\" đang ngừng.");
        LocalDate ngay = ngayLam == null ? cu.ngayLam() : ngayLam;
        if (ngay.isBefore(bayGio.toLocalDate())) throw new IllegalStateException("Không chuyển lịch về ngày đã qua.");
        if (ngay.equals(bayGio.toLocalDate()) && !bayGio.toLocalTime().isBefore(ca.ktCuoi())) throw new IllegalStateException("Ca đã kết thúc hôm nay.");
        String trung = chongGio(cu.idNhanVien(), ngay, ca, idLich);
        if (trung != null) throw new IllegalStateException(cu.tenNhanVien() + " đã có " + trung + " ngày " + ngay.format(NGAY) + " — trùng giờ.");
        String gc = ghiChu == null || ghiChu.isBlank() ? null : ghiChu.trim();
        if (gc != null && gc.length() > 255) throw new IllegalArgumentException("Ghi chú tối đa 255 ký tự.");
        jdbc.update("UPDATE lich_lam_viec SET id_ca = ?, ngay_lam = ?, ghi_chu = ?, nguoi_cap_nhat = ?, ngay_cap_nhat = SYSUTCDATETIME() WHERE id_lich = ?",
                ca.id(), ngay, gc, nguoi, idLich);
        if (ca.id() != cu.idCa() || !ngay.equals(cu.ngayLam())) {
            thongBao.ghi(cu.idNhanVien(), "Lịch làm việc của bạn đã thay đổi",
                    cu.tenCa() + " " + cu.ngayLam().format(NGAY) + " → " + ca.ten() + " " + ca.khungGio() + " " + ngay.format(NGAY),
                    "/lich-lam-viec/cua-toi");
        }
        return lich(idLich, bayGio);
    }

    @Transactional
    public void huyLich(int idLich, String nguoi, LocalDateTime bayGio) {
        Lich cu = lich(idLich, bayGio);
        if (cu.gioVao() != null) throw new IllegalStateException("Nhân viên đã vào ca này — không hủy được.");
        if (cu.ngayLam().isBefore(bayGio.toLocalDate())) throw new IllegalStateException("Lịch ngày đã qua — chỉ xem, không hủy.");
        jdbc.update("UPDATE lich_lam_viec SET da_huy = 1, nguoi_cap_nhat = ?, ngay_cap_nhat = SYSUTCDATETIME() WHERE id_lich = ?", nguoi, idLich);
        thongBao.ghi(cu.idNhanVien(), "Ca làm việc của bạn đã bị hủy",
                cu.tenCa() + " " + cu.khungGio() + " ngày " + cu.ngayLam().format(NGAY), "/lich-lam-viec/cua-toi");
    }

    /**
     * #288: nhân viên nghỉ việc (tắt / xóa) → hủy các lịch từ hôm nay trở đi mà chưa vào ca.
     * Lịch đã qua và lịch đã có chấm công giữ nguyên để bảng công đúng.
     */
    public int huyLichSapToiCuaNhanVien(int idNhanVien, String nguoi, LocalDate homNay) {
        return jdbc.update("UPDATE lich_lam_viec SET da_huy = 1, nguoi_cap_nhat = ?, ngay_cap_nhat = SYSUTCDATETIME() "
                + "WHERE id_nhan_vien = ? AND da_huy = 0 AND ngay_lam >= ? "
                + "AND NOT EXISTS (SELECT 1 FROM cham_cong cc WHERE cc.id_lich = lich_lam_viec.id_lich)", nguoi, idNhanVien, homNay);
    }

    public int huyLichSapToiCuaNhanVien(int idNhanVien, String nguoi) {
        return huyLichSapToiCuaNhanVien(idNhanVien, nguoi, bayGioVN().toLocalDate());
    }

    // ================================================================ chấm công (#253)

    public TrangThaiCuaToi trangThaiCuaToi(int idNhanVien, LocalDateTime bayGio) {
        LocalDate homNay = bayGio.toLocalDate();
        List<Lich> homNayDs = danhSachLich(homNay, homNay, idNhanVien, null, null, bayGio);
        List<Integer> mo = jdbc.queryForList("SELECT TOP 1 l.id_lich FROM cham_cong cc JOIN lich_lam_viec l ON l.id_lich = cc.id_lich "
                + "WHERE l.id_nhan_vien = ? AND l.da_huy = 0 AND cc.gio_ra IS NULL ORDER BY l.ngay_lam DESC", Integer.class, idNhanVien);
        Lich dangLam = mo.isEmpty() ? null : lich(mo.get(0), bayGio);
        LocalDate dauThang = homNay.withDayOfMonth(1);
        List<DongCong> thang = bangChamCong(dauThang, dauThang.plusMonths(1).minusDays(1), idNhanVien, null, bayGio).nhanVien();
        return new TrangThaiCuaToi(homNayDs, dangLam, thang.isEmpty() ? null : thang.get(0), laQuanLy(idNhanVien));
    }

    /**
     * Nhân viên bấm Vào ca: đúng lịch của mình, từ {@link #MO_SOM_PHUT} phút trước giờ bắt đầu đến trước giờ kết thúc của
     * khoảng. #272 ca gãy: tự chọn khoảng chưa vào, chưa kết thúc (khoảng đang mở phải Tan ca trước).
     */
    @Transactional
    public Lich vaoCa(int idNhanVien, Integer idLich, LocalDateTime bayGio) {
        if (idLich == null) throw new IllegalArgumentException("Chọn ca cần vào.");
        Lich l = lich(idLich, bayGio);
        if (l.idNhanVien() != idNhanVien) throw new IllegalStateException("Đây không phải ca của bạn.");
        boolean gay = l.khoang().size() > 1;
        Khoang dangMo = l.khoang().stream().filter(k -> k.gioVao() != null && k.gioRa() == null).findFirst().orElse(null);
        if (dangMo != null) {
            throw new IllegalStateException("Bạn đã vào " + (gay ? "khoảng " + dangMo.so() + " " : "ca này ") + "lúc " + vn(dangMo.gioVao()).format(GIO)
                    + (gay ? " — bấm Tan ca trước." : "."));
        }
        Khoang k = l.khoang().stream().filter(x -> x.gioVao() == null && bayGio.isBefore(l.ngayLam().atTime(LocalTime.parse(x.gioKetThuc()))))
                .findFirst().orElse(null);
        if (k == null) {
            boolean daVaoHet = l.khoang().stream().allMatch(x -> x.gioVao() != null);
            if (daVaoHet) throw new IllegalStateException("Bạn đã vào ca này lúc " + vn(l.gioVao()).format(GIO) + ".");
            throw new IllegalStateException("Ca đã kết thúc lúc " + l.gioKetThuc() + " — nhờ quản lý chấm công bổ sung.");
        }
        LocalDateTime batDau = l.ngayLam().atTime(LocalTime.parse(k.gioBatDau()));
        if (bayGio.isBefore(batDau.minusMinutes(MO_SOM_PHUT))) {
            throw new IllegalStateException("Chưa đến giờ — chỉ vào " + (gay ? "khoảng " + k.so() + " " : "ca ") + "từ " + batDau.minusMinutes(MO_SOM_PHUT).format(GIO)
                    + (l.ngayLam().equals(bayGio.toLocalDate()) ? "" : " ngày " + l.ngayLam().format(NGAY)) + ".");
        }
        jdbc.update("INSERT INTO cham_cong (id_lich, khoang, gio_vao) VALUES (?, ?, ?)", idLich, k.so(), vnSangUtc(bayGio.withNano(0)));
        return lich(idLich, bayGio);
    }

    /** Nhân viên bấm Tan ca (khoảng đang mở). */
    @Transactional
    public Lich tanCa(int idNhanVien, Integer idLich, LocalDateTime bayGio) {
        if (idLich == null) throw new IllegalArgumentException("Chọn ca cần tan.");
        Lich l = lich(idLich, bayGio);
        if (l.idNhanVien() != idNhanVien) throw new IllegalStateException("Đây không phải ca của bạn.");
        Khoang k = l.khoang().stream().filter(x -> x.gioVao() != null && x.gioRa() == null).findFirst().orElse(null);
        if (k == null) {
            Khoang xong = l.khoang().stream().filter(x -> x.gioRa() != null).reduce((a, b) -> b).orElse(null);
            if (xong != null) throw new IllegalStateException("Bạn đã tan ca lúc " + vn(xong.gioRa()).format(GIO) + ".");
            throw new IllegalStateException("Bạn chưa vào ca này.");
        }
        LocalDateTime ra = bayGio.withNano(0);
        if (!ra.isAfter(vn(k.gioVao()))) ra = vn(k.gioVao()).plusMinutes(1);
        jdbc.update("UPDATE cham_cong SET gio_ra = ? WHERE id_lich = ? AND khoang = ? AND gio_ra IS NULL", vnSangUtc(ra), idLich, k.so());
        return lich(idLich, bayGio);
    }

    @Transactional
    public Lich suaChamCong(int idLich, String gioVao, String gioRa, String lyDo, String nguoi, LocalDateTime bayGio) {
        return suaChamCong(idLich, 1, gioVao, gioRa, lyDo, nguoi, bayGio);
    }

    /**
     * Quản lý / Admin sửa chấm công của 1 khoảng của lịch (ca đã qua hoặc hôm nay): giờ vào / ra "HH:mm" trong ngày làm,
     * bắt buộc lý do. gioVao trống → xóa chấm công khoảng đó (coi như vắng khoảng đó).
     */
    @Transactional
    public Lich suaChamCong(int idLich, Integer khoang, String gioVao, String gioRa, String lyDo, String nguoi, LocalDateTime bayGio) {
        Lich l = lich(idLich, bayGio);
        int so = khoang == null ? 1 : khoang;
        if (so < 1 || so > l.khoang().size()) throw new IllegalArgumentException("Ca này không có khoảng " + so + ".");
        boolean gay = l.khoang().size() > 1;
        if (l.ngayLam().isAfter(bayGio.toLocalDate())) throw new IllegalStateException("Ca chưa tới ngày — chưa chấm công được.");
        String ld = lyDo == null || lyDo.isBlank() ? null : lyDo.trim();
        if (ld == null) throw new IllegalArgumentException("Nhập lý do sửa chấm công.");
        if (ld.length() > 255) throw new IllegalArgumentException("Lý do tối đa 255 ký tự.");
        if (gioVao == null || gioVao.isBlank()) {
            if (gioRa != null && !gioRa.isBlank()) throw new IllegalArgumentException("Có giờ ra thì phải có giờ vào.");
            jdbc.update("DELETE FROM cham_cong WHERE id_lich = ? AND khoang = ?", idLich, so);
            return lich(idLich, bayGio);
        }
        LocalDateTime vao = l.ngayLam().atTime(gio(gioVao, "giờ vào"));
        LocalDateTime ra = gioRa == null || gioRa.isBlank() ? null : l.ngayLam().atTime(gio(gioRa, "giờ ra"));
        if (ra != null && !ra.isAfter(vao)) throw new IllegalArgumentException("Giờ ra phải sau giờ vào.");
        if (vao.isAfter(bayGio) || (ra != null && ra.isAfter(bayGio))) throw new IllegalArgumentException("Không chấm công cho giờ chưa tới.");
        int n = jdbc.update("UPDATE cham_cong SET gio_vao = ?, gio_ra = ?, nguoi_sua = ?, ly_do_sua = ?, ngay_sua = SYSUTCDATETIME() WHERE id_lich = ? AND khoang = ?",
                vnSangUtc(vao), ra == null ? null : vnSangUtc(ra), nguoi, ld, idLich, so);
        if (n == 0) {
            jdbc.update("INSERT INTO cham_cong (id_lich, khoang, gio_vao, gio_ra, nguoi_sua, ly_do_sua, ngay_sua) VALUES (?, ?, ?, ?, ?, ?, SYSUTCDATETIME())",
                    idLich, so, vnSangUtc(vao), ra == null ? null : vnSangUtc(ra), nguoi, ld);
        }
        thongBao.ghi(l.idNhanVien(), "Chấm công của bạn đã được điều chỉnh",
                l.tenCa() + (gay ? " (khoảng " + so + ")" : "") + " " + l.ngayLam().format(NGAY) + ": vào " + vao.format(GIO)
                        + (ra != null ? ", ra " + ra.format(GIO) : "") + " · " + ld,
                "/lich-lam-viec/cua-toi");
        return lich(idLich, bayGio);
    }

    /** Bảng chấm công trong khoảng ngày (mọi nhân viên có lịch, hoặc 1 nhân viên). Ca tương lai chỉ tính vào số ca xếp / giờ theo lịch. */
    public BangCong bangChamCong(LocalDate tuNgay, LocalDate denNgay, Integer idNhanVien, String q, LocalDateTime bayGio) {
        List<Lich> ds = danhSachLich(tuNgay, denNgay, idNhanVien, null, q, bayGio);
        Map<Integer, List<Lich>> theoNv = new LinkedHashMap<>();
        ds.stream().sorted(java.util.Comparator.comparing(Lich::maNhanVien)).forEach(l -> theoNv.computeIfAbsent(l.idNhanVien(), k -> new ArrayList<>()).add(l));
        List<DongCong> dong = theoNv.values().stream().map(CaLamService::cong).toList();
        return new BangCong(dong, ds, ds.isEmpty() ? null : tongCong(dong));
    }

    static DongCong cong(List<Lich> ls) {
        Lich a = ls.get(0);
        int lam = 0, vang = 0, muon = 0, veSom = 0, chuaRa = 0, phutLich = 0, phutLam = 0;
        for (Lich l : ls) {
            phutLich += l.phutLich();
            if (l.gioVao() != null) lam++;
            if ("VANG".equals(l.trangThai())) vang++;
            if ("CHUA_RA".equals(l.trangThai())) chuaRa++;
            if (l.phutMuon() > 0) muon++;
            if (l.phutVeSom() > 0) veSom++;
            phutLam += l.phutLam();
        }
        return new DongCong(a.idNhanVien(), a.maNhanVien(), a.tenNhanVien(), ls.size(), lam, vang, muon, veSom, chuaRa, phutLich, phutLam);
    }

    private static DongCong tongCong(List<DongCong> ds) {
        return new DongCong(0, "", "Tổng", ds.stream().mapToInt(DongCong::soCaXep).sum(), ds.stream().mapToInt(DongCong::soCaLam).sum(),
                ds.stream().mapToInt(DongCong::soVang).sum(), ds.stream().mapToInt(DongCong::soMuon).sum(),
                ds.stream().mapToInt(DongCong::soVeSom).sum(), ds.stream().mapToInt(DongCong::soChuaRa).sum(),
                ds.stream().mapToInt(DongCong::phutLich).sum(), ds.stream().mapToInt(DongCong::phutLam).sum());
    }
}
