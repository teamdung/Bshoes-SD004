package com.vn.test.bshoes.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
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
 * #226: ca bán hàng theo mô hình CHỐT CA — ca mẫu, xếp lịch nhân viên, mở ca / chốt ca, đối chiếu tiền mặt.
 * <ul>
 *   <li>Ai mở ca thì chính người đó chốt ca; quản lý không chốt hộ, chỉ xác nhận ca bị lệch tiền.</li>
 *   <li>Mở ca: có ca được xếp hôm nay, từ {@link #MO_SOM_PHUT} phút trước giờ bắt đầu đến trước giờ kết thúc;
 *       còn ca chưa chốt thì không mở ca mới.</li>
 *   <li>Hóa đơn tại quầy thanh toán khi đang mở ca được gắn vào phiên (hoa_don.id_phien_ca).
 *       Tiền mặt dự kiến = tiền đầu ca + tiền mặt thu được trong phiên.</li>
 *   <li>Nhân viên bán hàng (STAFF) phải đang mở ca của hôm nay mới tạo / thanh toán hóa đơn tại quầy.</li>
 * </ul>
 * Giờ VN cho ngày làm / giờ ca; cột DATETIME lưu UTC như các bảng khác.
 */
@Service
public class CaLamService {

    public static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    public static final int MO_SOM_PHUT = 15;
    private static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter NGAY_NGAN = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter GIO = DateTimeFormatter.ofPattern("HH:mm");

    public static final int DANG_MO = 0, DA_CHOT = 1, CHO_XAC_NHAN = 2, DA_XAC_NHAN = 3;

    public record Ca(int id, String tenCa, String gioBatDau, String gioKetThuc, String moTa, boolean trangThai) {
    }

    /** trangThai: SAP_TOI · CO_THE_MO · DANG_LAM · CHUA_CHOT · DA_CHOT · CHO_XAC_NHAN · DA_XAC_NHAN · VANG */
    public record Lich(int id, int idNhanVien, String maNhanVien, String tenNhanVien, int idCa, String tenCa, String gioBatDau,
                       String gioKetThuc, LocalDate ngayLam, String ghiChu, Integer idPhien, String trangThai, boolean suaDuoc) {
    }

    public record Phien(int id, int idLich, int idNhanVien, String maNhanVien, String tenNhanVien, String tenCa, LocalDate ngayLam,
                        String gioBatDau, String gioKetThuc, Instant gioMo, BigDecimal tienDauCa, int phutMuon, Instant gioChot,
                        Integer soDon, BigDecimal tienMat, BigDecimal chuyenKhoan, BigDecimal khac, BigDecimal doanhThu,
                        BigDecimal tienMatDuKien, BigDecimal tienMatThucTe, BigDecimal chenhLech, String lyDoLech, int trangThai,
                        String nguoiXacNhan, Instant ngayXacNhan, String ghiChuXacNhan, boolean quaGio) {
    }

    /** Số liệu tính tại thời điểm hỏi (phiên đang mở) — cũng là số được chụp lại khi chốt. */
    public record SoLieu(int soDon, BigDecimal tienMat, BigDecimal chuyenKhoan, BigDecimal khac, BigDecimal doanhThu,
                         BigDecimal tienDauCa, BigDecimal tienMatDuKien, int soHoaDonCho) {
    }

    public record TrangThaiCuaToi(Phien phienDangMo, SoLieu soLieu, List<Lich> caHomNay, boolean phaiMoCaMoiBan) {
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

    private static BigDecimal so(BigDecimal b) {
        return b == null ? BigDecimal.ZERO : b;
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

    public List<Ca> danhSachCa(String q, Boolean trangThai) {
        String k = DiemThuongQlService.boDau(q);
        return jdbc.query("SELECT id_ca, ten_ca, gio_bat_dau, gio_ket_thuc, mo_ta, trang_thai FROM ca_lam_viec WHERE trang_thai_xoa = 0 "
                        + "ORDER BY gio_bat_dau, gio_ket_thuc, ten_ca", (rs, i) -> new Ca(rs.getInt(1), rs.getString(2),
                        hhmm(rs.getObject(3, LocalTime.class)), hhmm(rs.getObject(4, LocalTime.class)), rs.getString(5), rs.getBoolean(6)))
                .stream()
                .filter(c -> trangThai == null || c.trangThai() == trangThai)
                .filter(c -> k.isEmpty() || DiemThuongQlService.boDau(c.tenCa()).contains(k) || DiemThuongQlService.boDau(c.moTa()).contains(k))
                .toList();
    }

    @Transactional
    public Ca luuCa(Integer id, String tenCa, String gioBatDau, String gioKetThuc, String moTa, Boolean trangThai, String nguoi) {
        String ten = tenCa == null ? "" : tenCa.trim().replaceAll("\\s+", " ");
        if (ten.isEmpty()) throw new IllegalArgumentException("Nhập tên ca.");
        if (ten.length() > 100) throw new IllegalArgumentException("Tên ca tối đa 100 ký tự.");
        LocalTime bd = gio(gioBatDau, "giờ bắt đầu"), kt = gio(gioKetThuc, "giờ kết thúc");
        if (!kt.isAfter(bd)) throw new IllegalArgumentException("Giờ kết thúc phải sau giờ bắt đầu (ca không qua đêm).");
        if (Duration.between(bd, kt).toMinutes() < 30) throw new IllegalArgumentException("Ca phải dài ít nhất 30 phút.");
        String mt = moTa == null || moTa.isBlank() ? null : moTa.trim();
        if (mt != null && mt.length() > 255) throw new IllegalArgumentException("Mô tả tối đa 255 ký tự.");
        Integer trung = jdbc.queryForObject("SELECT COUNT(*) FROM ca_lam_viec WHERE trang_thai_xoa = 0 AND ten_ca = ? AND id_ca <> ?",
                Integer.class, ten, id == null ? -1 : id);
        if (trung != null && trung > 0) throw new IllegalArgumentException("Đã có ca tên \"" + ten + "\".");
        boolean hd = trangThai == null || trangThai;
        if (id == null) {
            jdbc.update("INSERT INTO ca_lam_viec (ten_ca, gio_bat_dau, gio_ket_thuc, mo_ta, trang_thai, nguoi_tao) VALUES (?, CAST(? AS TIME(0)), CAST(? AS TIME(0)), ?, ?, ?)",
                    ten, bd.toString(), kt.toString(), mt, hd, nguoi);
            id = jdbc.queryForObject("SELECT MAX(id_ca) FROM ca_lam_viec WHERE ten_ca = ? AND trang_thai_xoa = 0", Integer.class, ten);
        } else {
            CaGio cu = caGio(id);
            boolean doiGio = !bd.equals(cu.bd()) || !kt.equals(cu.kt());
            if (doiGio) {
                Integer dangDung = jdbc.queryForObject("SELECT COUNT(*) FROM lich_lam_viec WHERE id_ca = ? AND da_huy = 0 AND ngay_lam >= ?",
                        Integer.class, id, bayGioVN().toLocalDate());
                if (dangDung != null && dangDung > 0) {
                    throw new IllegalStateException("Ca đang có " + dangDung + " lịch từ hôm nay trở đi — không đổi giờ được (tạo ca mới hoặc hủy các lịch đó trước).");
                }
            }
            jdbc.update("UPDATE ca_lam_viec SET ten_ca = ?, gio_bat_dau = CAST(? AS TIME(0)), gio_ket_thuc = CAST(? AS TIME(0)), mo_ta = ?, trang_thai = ?, nguoi_cap_nhat = ?, "
                    + "ngay_cap_nhat = SYSUTCDATETIME() WHERE id_ca = ?", ten, bd.toString(), kt.toString(), mt, hd, nguoi, id);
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
                   l.ngay_lam, l.ghi_chu, p.id_phien, p.trang_thai AS tt_phien
            FROM lich_lam_viec l
            JOIN nhan_vien n ON n.id_nhan_vien = l.id_nhan_vien
            JOIN ca_lam_viec c ON c.id_ca = l.id_ca
            LEFT JOIN phien_ca p ON p.id_lich = l.id_lich
            WHERE l.da_huy = 0""";

    private Lich docLich(ResultSet rs, LocalDateTime bayGio) throws SQLException {
        LocalDate ngay = rs.getObject("ngay_lam", LocalDate.class);
        LocalTime bd = rs.getObject("gio_bat_dau", LocalTime.class), kt = rs.getObject("gio_ket_thuc", LocalTime.class);
        Integer idPhien = (Integer) rs.getObject("id_phien");
        Integer ttPhien = rs.getObject("tt_phien") == null ? null : ((Number) rs.getObject("tt_phien")).intValue();
        LocalDateTime batDau = ngay.atTime(bd), ketThuc = ngay.atTime(kt);
        String tt;
        if (idPhien == null) {
            if (!bayGio.isBefore(ketThuc)) tt = "VANG";
            else if (!bayGio.isBefore(batDau.minusMinutes(MO_SOM_PHUT))) tt = "CO_THE_MO";
            else tt = "SAP_TOI";
        } else if (ttPhien == DANG_MO) {
            tt = bayGio.isBefore(ketThuc) ? "DANG_LAM" : "CHUA_CHOT";
        } else {
            tt = ttPhien == DA_CHOT ? "DA_CHOT" : ttPhien == CHO_XAC_NHAN ? "CHO_XAC_NHAN" : "DA_XAC_NHAN";
        }
        boolean sua = idPhien == null && !ngay.isBefore(bayGio.toLocalDate());
        return new Lich(rs.getInt("id_lich"), rs.getInt("id_nhan_vien"), rs.getString("ma_nhan_vien"), rs.getString("ten_nhan_vien"),
                rs.getInt("id_ca"), rs.getString("ten_ca"), hhmm(bd), hhmm(kt), ngay, rs.getString("ghi_chu"), idPhien, tt, sua);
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
        return jdbc.query(sql.toString(), (rs, i) -> docLich(rs, bayGio), ts.toArray()).stream()
                .filter(l -> k.isEmpty() || DiemThuongQlService.boDau(l.tenNhanVien()).contains(k) || l.maNhanVien().toLowerCase().contains(k))
                .toList();
    }

    private Lich lich(int idLich, LocalDateTime bayGio) {
        List<Lich> ds = jdbc.query(SQL_LICH + " AND l.id_lich = ?", (rs, i) -> docLich(rs, bayGio), idLich);
        if (ds.isEmpty()) throw new IllegalArgumentException("Lịch không tồn tại hoặc đã hủy.");
        return ds.get(0);
    }

    private record CaGio(int id, String ten, LocalTime bd, LocalTime kt, boolean hoatDong) {
    }

    private CaGio caGio(Integer idCa) {
        if (idCa == null) throw new IllegalArgumentException("Chọn ca làm việc.");
        List<CaGio> ds = jdbc.query("SELECT id_ca, ten_ca, gio_bat_dau, gio_ket_thuc, trang_thai FROM ca_lam_viec WHERE id_ca = ? AND trang_thai_xoa = 0",
                (rs, i) -> new CaGio(rs.getInt(1), rs.getString(2), rs.getObject(3, LocalTime.class), rs.getObject(4, LocalTime.class), rs.getBoolean(5)), idCa);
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

    /** Ca đã xếp của NV trong ngày chồng giờ với [bd, kt) — "Ca sáng (08:00–12:00)"; null nếu không chồng. */
    private String chongGio(int idNhanVien, LocalDate ngay, LocalTime bd, LocalTime kt, int boQuaIdLich) {
        List<String> ds = jdbc.query("SELECT c.ten_ca, c.gio_bat_dau, c.gio_ket_thuc FROM lich_lam_viec l JOIN ca_lam_viec c ON c.id_ca = l.id_ca "
                        + "WHERE l.id_nhan_vien = ? AND l.ngay_lam = ? AND l.da_huy = 0 AND l.id_lich <> ? AND c.gio_bat_dau < CAST(? AS TIME(0)) AND CAST(? AS TIME(0)) < c.gio_ket_thuc",
                (rs, i) -> rs.getString(1) + " (" + hhmm(rs.getObject(2, LocalTime.class)) + "–" + hhmm(rs.getObject(3, LocalTime.class)) + ")",
                idNhanVien, ngay, boQuaIdLich, kt.toString(), bd.toString());
        return ds.isEmpty() ? null : ds.get(0);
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
            if (d.equals(homNay) && !bayGio.toLocalTime().isBefore(ca.kt())) { loi.add(d.format(NGAY) + ": ca đã kết thúc"); continue; }
            String trung = chongGio(idNhanVien, d, ca.bd(), ca.kt(), -1);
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
                ca.ten() + " " + hhmm(ca.bd()) + "–" + hhmm(ca.kt()) + ": " + danhSachNgay + (gc != null ? " · " + gc : ""), "/lich-lam-viec/cua-toi");
        return ds.size();
    }

    @Transactional
    public Lich suaLich(int idLich, Integer idCa, LocalDate ngayLam, String ghiChu, String nguoi, LocalDateTime bayGio) {
        Lich cu = lich(idLich, bayGio);
        if (cu.idPhien() != null) throw new IllegalStateException("Ca này đã mở — không sửa được.");
        if (cu.ngayLam().isBefore(bayGio.toLocalDate())) throw new IllegalStateException("Lịch ngày đã qua — chỉ xem, không sửa.");
        CaGio ca = caGio(idCa == null ? cu.idCa() : idCa);
        if (!ca.hoatDong() && ca.id() != cu.idCa()) throw new IllegalStateException("Ca \"" + ca.ten() + "\" đang ngừng.");
        LocalDate ngay = ngayLam == null ? cu.ngayLam() : ngayLam;
        if (ngay.isBefore(bayGio.toLocalDate())) throw new IllegalStateException("Không chuyển lịch về ngày đã qua.");
        if (ngay.equals(bayGio.toLocalDate()) && !bayGio.toLocalTime().isBefore(ca.kt())) throw new IllegalStateException("Ca đã kết thúc hôm nay.");
        String trung = chongGio(cu.idNhanVien(), ngay, ca.bd(), ca.kt(), idLich);
        if (trung != null) throw new IllegalStateException(cu.tenNhanVien() + " đã có " + trung + " ngày " + ngay.format(NGAY) + " — trùng giờ.");
        String gc = ghiChu == null || ghiChu.isBlank() ? null : ghiChu.trim();
        if (gc != null && gc.length() > 255) throw new IllegalArgumentException("Ghi chú tối đa 255 ký tự.");
        jdbc.update("UPDATE lich_lam_viec SET id_ca = ?, ngay_lam = ?, ghi_chu = ?, nguoi_cap_nhat = ?, ngay_cap_nhat = SYSUTCDATETIME() WHERE id_lich = ?",
                ca.id(), ngay, gc, nguoi, idLich);
        if (ca.id() != cu.idCa() || !ngay.equals(cu.ngayLam())) {
            thongBao.ghi(cu.idNhanVien(), "Lịch làm việc của bạn đã thay đổi",
                    cu.tenCa() + " " + cu.ngayLam().format(NGAY) + " → " + ca.ten() + " " + hhmm(ca.bd()) + "–" + hhmm(ca.kt()) + " " + ngay.format(NGAY),
                    "/lich-lam-viec/cua-toi");
        }
        return lich(idLich, bayGio);
    }

    @Transactional
    public void huyLich(int idLich, String nguoi, LocalDateTime bayGio) {
        Lich cu = lich(idLich, bayGio);
        if (cu.idPhien() != null) throw new IllegalStateException("Ca này đã mở — không hủy được.");
        if (cu.ngayLam().isBefore(bayGio.toLocalDate())) throw new IllegalStateException("Lịch ngày đã qua — chỉ xem, không hủy.");
        jdbc.update("UPDATE lich_lam_viec SET da_huy = 1, nguoi_cap_nhat = ?, ngay_cap_nhat = SYSUTCDATETIME() WHERE id_lich = ?", nguoi, idLich);
        thongBao.ghi(cu.idNhanVien(), "Ca làm việc của bạn đã bị hủy",
                cu.tenCa() + " " + cu.gioBatDau() + "–" + cu.gioKetThuc() + " ngày " + cu.ngayLam().format(NGAY), "/lich-lam-viec/cua-toi");
    }

    // ================================================================ phiên ca (mở ca / chốt ca)

    private static final String SQL_PHIEN = """
            SELECT p.*, n.ma_nhan_vien, n.ten_nhan_vien, c.ten_ca, c.gio_bat_dau, c.gio_ket_thuc, l.ngay_lam
            FROM phien_ca p
            JOIN lich_lam_viec l ON l.id_lich = p.id_lich
            JOIN ca_lam_viec c ON c.id_ca = l.id_ca
            JOIN nhan_vien n ON n.id_nhan_vien = p.id_nhan_vien""";

    private Phien docPhien(ResultSet rs, LocalDateTime bayGio) throws SQLException {
        LocalDate ngay = rs.getObject("ngay_lam", LocalDate.class);
        LocalTime kt = rs.getObject("gio_ket_thuc", LocalTime.class);
        int tt = rs.getInt("trang_thai");
        return new Phien(rs.getInt("id_phien"), rs.getInt("id_lich"), rs.getInt("id_nhan_vien"), rs.getString("ma_nhan_vien"),
                rs.getString("ten_nhan_vien"), rs.getString("ten_ca"), ngay, hhmm(rs.getObject("gio_bat_dau", LocalTime.class)), hhmm(kt),
                docUtc(rs, "gio_mo"), rs.getBigDecimal("tien_dau_ca"), rs.getInt("phut_muon"), docUtc(rs, "gio_chot"),
                (Integer) rs.getObject("so_don"), rs.getBigDecimal("tien_mat"), rs.getBigDecimal("chuyen_khoan"), rs.getBigDecimal("khac"),
                rs.getBigDecimal("doanh_thu"), rs.getBigDecimal("tien_mat_du_kien"), rs.getBigDecimal("tien_mat_thuc_te"),
                rs.getBigDecimal("chenh_lech"), rs.getString("ly_do_lech"), tt, rs.getString("nguoi_xac_nhan"), docUtc(rs, "ngay_xac_nhan"),
                rs.getString("ghi_chu_xac_nhan"), tt == DANG_MO && !bayGio.isBefore(ngay.atTime(kt)));
    }

    public Phien phien(int idPhien, LocalDateTime bayGio) {
        List<Phien> ds = jdbc.query(SQL_PHIEN + " WHERE p.id_phien = ?", (rs, i) -> docPhien(rs, bayGio), idPhien);
        if (ds.isEmpty()) throw new IllegalArgumentException("Phiên ca không tồn tại.");
        return ds.get(0);
    }

    public Phien phienDangMo(int idNhanVien, LocalDateTime bayGio) {
        List<Phien> ds = jdbc.query(SQL_PHIEN + " WHERE p.id_nhan_vien = ? AND p.trang_thai = 0", (rs, i) -> docPhien(rs, bayGio), idNhanVien);
        return ds.isEmpty() ? null : ds.get(0);
    }

    /** Doanh thu / tiền thu theo phương thức của các hóa đơn gắn với phiên (chỉ dòng thanh toán thành công). */
    public SoLieu soLieu(int idPhien) {
        Map<String, Object> r = jdbc.queryForMap("""
                SELECT COUNT(DISTINCT CASE WHEN h.trang_thai <> 4 THEN h.id_hoa_don END) AS so_don,
                  ISNULL(SUM(CASE WHEN t.trang_thai = 1 AND pt.ma_phuong_thuc = 'CASH' THEN t.so_tien END), 0) AS tien_mat,
                  ISNULL(SUM(CASE WHEN t.trang_thai = 1 AND pt.ma_phuong_thuc IN ('BANK', 'QR') THEN t.so_tien END), 0) AS chuyen_khoan,
                  ISNULL(SUM(CASE WHEN t.trang_thai = 1 AND pt.ma_phuong_thuc NOT IN ('CASH', 'BANK', 'QR') THEN t.so_tien END), 0) AS khac
                FROM hoa_don h
                LEFT JOIN thanh_toan_hoa_don t ON t.id_hoa_don = h.id_hoa_don
                LEFT JOIN phuong_thuc_thanh_toan pt ON pt.id_phuong_thuc_thanh_toan = t.id_phuong_thuc_thanh_toan
                WHERE h.id_phien_ca = ?""", idPhien);
        Map<String, Object> p = jdbc.queryForMap("SELECT p.tien_dau_ca, p.id_nhan_vien FROM phien_ca p WHERE p.id_phien = ?", idPhien);
        Integer cho = jdbc.queryForObject("SELECT COUNT(*) FROM hoa_don WHERE trang_thai = 0 AND loai_hoa_don = 0 AND id_nhan_vien = ?",
                Integer.class, p.get("id_nhan_vien"));
        BigDecimal tm = (BigDecimal) r.get("tien_mat"), ck = (BigDecimal) r.get("chuyen_khoan"), kh = (BigDecimal) r.get("khac");
        BigDecimal dau = (BigDecimal) p.get("tien_dau_ca");
        return new SoLieu(((Number) r.get("so_don")).intValue(), tm, ck, kh, tm.add(ck).add(kh), dau, dau.add(tm), cho == null ? 0 : cho);
    }

    public TrangThaiCuaToi trangThaiCuaToi(int idNhanVien, LocalDateTime bayGio) {
        Phien mo = phienDangMo(idNhanVien, bayGio);
        LocalDate homNay = bayGio.toLocalDate();
        List<Lich> homNayDs = danhSachLich(homNay, homNay, idNhanVien, null, null, bayGio);
        boolean phaiMo = "STAFF".equals(maVaiTro(idNhanVien));
        return new TrangThaiCuaToi(mo, mo == null ? null : soLieu(mo.id()), homNayDs, phaiMo);
    }

    @Transactional
    public Phien moCa(int idNhanVien, Integer idLich, BigDecimal tienDauCa, LocalDateTime bayGio) {
        if (idLich == null) throw new IllegalArgumentException("Chọn ca cần mở.");
        if (tienDauCa == null || tienDauCa.signum() < 0) throw new IllegalArgumentException("Nhập tiền mặt đầu ca (0 nếu không có).");
        if (tienDauCa.compareTo(BigDecimal.valueOf(1_000_000_000L)) > 0) throw new IllegalArgumentException("Tiền đầu ca quá lớn.");
        Phien dangMo = phienDangMo(idNhanVien, bayGio);
        if (dangMo != null) {
            throw new IllegalStateException("Bạn còn " + dangMo.tenCa() + " ngày " + dangMo.ngayLam().format(NGAY)
                    + " chưa chốt — chốt ca đó trước khi mở ca mới.");
        }
        Lich l = lich(idLich, bayGio);
        if (l.idNhanVien() != idNhanVien) throw new IllegalStateException("Đây không phải ca của bạn.");
        if (l.idPhien() != null) throw new IllegalStateException("Ca này đã được mở trước đó.");
        LocalDateTime batDau = l.ngayLam().atTime(LocalTime.parse(l.gioBatDau())), ketThuc = l.ngayLam().atTime(LocalTime.parse(l.gioKetThuc()));
        if (bayGio.isBefore(batDau.minusMinutes(MO_SOM_PHUT))) {
            throw new IllegalStateException("Chưa đến giờ — chỉ mở ca từ " + batDau.minusMinutes(MO_SOM_PHUT).format(GIO)
                    + (l.ngayLam().equals(bayGio.toLocalDate()) ? "" : " ngày " + l.ngayLam().format(NGAY)) + ".");
        }
        if (!bayGio.isBefore(ketThuc)) throw new IllegalStateException("Ca đã kết thúc lúc " + l.gioKetThuc() + " — không mở được nữa.");
        int muon = (int) Math.max(0, Duration.between(batDau, bayGio).toMinutes());
        jdbc.update("INSERT INTO phien_ca (id_lich, id_nhan_vien, gio_mo, tien_dau_ca, phut_muon) VALUES (?, ?, ?, ?, ?)",
                idLich, idNhanVien, vnSangUtc(bayGio), tienDauCa, muon);
        return phienDangMo(idNhanVien, bayGio);
    }

    /** Chốt ca: chỉ người mở ca; đếm tiền mặt thực tế, lệch thì bắt buộc lý do và chờ quản lý xác nhận. */
    @Transactional
    public Phien chotCa(int idNhanVien, int idPhien, BigDecimal tienMatThucTe, String lyDo, LocalDateTime bayGio) {
        Phien p = phien(idPhien, bayGio);
        if (p.idNhanVien() != idNhanVien) throw new IllegalStateException("Chỉ người mở ca (" + p.tenNhanVien() + ") mới chốt được ca này.");
        if (p.trangThai() != DANG_MO) throw new IllegalStateException("Ca này đã chốt.");
        if (tienMatThucTe == null || tienMatThucTe.signum() < 0) throw new IllegalArgumentException("Nhập tiền mặt thực tế đếm được trong két.");
        SoLieu s = soLieu(idPhien);
        BigDecimal lech = tienMatThucTe.subtract(s.tienMatDuKien());
        String ld = lyDo == null || lyDo.isBlank() ? null : lyDo.trim();
        if (ld != null && ld.length() > 255) throw new IllegalArgumentException("Lý do tối đa 255 ký tự.");
        if (lech.signum() != 0 && ld == null) {
            throw new IllegalArgumentException("Tiền mặt " + (lech.signum() > 0 ? "thừa " : "thiếu ") + lech.abs().toBigInteger()
                    + " ₫ so với sổ sách — nhập lý do chênh lệch.");
        }
        int tt = lech.signum() == 0 ? DA_CHOT : CHO_XAC_NHAN;
        jdbc.update("""
                UPDATE phien_ca SET gio_chot = ?, so_don = ?, tien_mat = ?, chuyen_khoan = ?, khac = ?, doanh_thu = ?, tien_mat_du_kien = ?,
                  tien_mat_thuc_te = ?, chenh_lech = ?, ly_do_lech = ?, trang_thai = ? WHERE id_phien = ? AND trang_thai = 0""",
                vnSangUtc(bayGio), s.soDon(), s.tienMat(), s.chuyenKhoan(), s.khac(), s.doanhThu(), s.tienMatDuKien(), tienMatThucTe, lech,
                ld, tt, idPhien);
        if (tt == CHO_XAC_NHAN) {
            thongBao.ghiQuanLy("Ca lệch tiền chờ xác nhận",
                    p.tenNhanVien() + " — " + p.tenCa() + " " + p.ngayLam().format(NGAY) + ": tiền mặt " + (lech.signum() > 0 ? "thừa " : "thiếu ")
                            + String.format("%,d", lech.abs().toBigInteger()).replace(',', '.') + " ₫ (" + ld + ")", "/lich-lam-viec/doanh-thu");
        }
        return phien(idPhien, bayGio);
    }

    @Transactional
    public Phien xacNhanLech(int idPhien, String ghiChu, String nguoi, LocalDateTime bayGio) {
        Phien p = phien(idPhien, bayGio);
        if (p.trangThai() != CHO_XAC_NHAN) throw new IllegalStateException("Ca này không chờ xác nhận.");
        String gc = ghiChu == null || ghiChu.isBlank() ? null : ghiChu.trim();
        if (gc != null && gc.length() > 255) throw new IllegalArgumentException("Ghi chú tối đa 255 ký tự.");
        jdbc.update("UPDATE phien_ca SET trang_thai = 3, nguoi_xac_nhan = ?, ngay_xac_nhan = ?, ghi_chu_xac_nhan = ? WHERE id_phien = ? AND trang_thai = 2",
                nguoi, vnSangUtc(bayGio), gc, idPhien);
        thongBao.ghi(p.idNhanVien(), "Quản lý đã xác nhận ca lệch tiền",
                p.tenCa() + " " + p.ngayLam().format(NGAY) + (gc != null ? ": " + gc : ""), "/lich-lam-viec/doanh-thu");
        return phien(idPhien, bayGio);
    }

    /** Danh sách phiên ca (màn Doanh thu ca làm); idNhanVien != null → chỉ của người đó. */
    public List<Phien> danhSachPhien(LocalDate tuNgay, LocalDate denNgay, Integer idNhanVien, Integer trangThai, String q, LocalDateTime bayGio) {
        if (tuNgay == null || denNgay == null) throw new IllegalArgumentException("Chọn khoảng ngày.");
        StringBuilder sql = new StringBuilder(SQL_PHIEN).append(" WHERE l.ngay_lam BETWEEN ? AND ?");
        List<Object> ts = new ArrayList<>(List.of(tuNgay, denNgay));
        if (idNhanVien != null) { sql.append(" AND p.id_nhan_vien = ?"); ts.add(idNhanVien); }
        if (trangThai != null) { sql.append(" AND p.trang_thai = ?"); ts.add(trangThai); }
        sql.append(" ORDER BY l.ngay_lam DESC, c.gio_bat_dau DESC, n.ma_nhan_vien");
        String k = DiemThuongQlService.boDau(q);
        List<Phien> ds = jdbc.query(sql.toString(), (rs, i) -> docPhien(rs, bayGio), ts.toArray()).stream()
                .filter(p -> k.isEmpty() || DiemThuongQlService.boDau(p.tenNhanVien()).contains(k) || p.maNhanVien().toLowerCase().contains(k))
                .toList();
        // phiên đang mở: điền số liệu tạm tính để báo cáo không trống
        return ds.stream().map(p -> {
            if (p.trangThai() != DANG_MO) return p;
            SoLieu s = soLieu(p.id());
            return new Phien(p.id(), p.idLich(), p.idNhanVien(), p.maNhanVien(), p.tenNhanVien(), p.tenCa(), p.ngayLam(), p.gioBatDau(),
                    p.gioKetThuc(), p.gioMo(), p.tienDauCa(), p.phutMuon(), null, s.soDon(), s.tienMat(), s.chuyenKhoan(), s.khac(),
                    s.doanhThu(), s.tienMatDuKien(), null, null, null, DANG_MO, null, null, null, p.quaGio());
        }).toList();
    }

    /** Tổng cộng cho màn Doanh thu ca làm. */
    public Map<String, Object> tong(List<Phien> ds) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("soPhien", ds.size());
        m.put("soDon", ds.stream().mapToInt(p -> p.soDon() == null ? 0 : p.soDon()).sum());
        m.put("doanhThu", ds.stream().map(p -> so(p.doanhThu())).reduce(BigDecimal.ZERO, BigDecimal::add));
        m.put("tienMat", ds.stream().map(p -> so(p.tienMat())).reduce(BigDecimal.ZERO, BigDecimal::add));
        m.put("chuyenKhoan", ds.stream().map(p -> so(p.chuyenKhoan())).reduce(BigDecimal.ZERO, BigDecimal::add));
        m.put("khac", ds.stream().map(p -> so(p.khac())).reduce(BigDecimal.ZERO, BigDecimal::add));
        m.put("chenhLech", ds.stream().map(p -> so(p.chenhLech())).reduce(BigDecimal.ZERO, BigDecimal::add));
        m.put("choXacNhan", ds.stream().filter(p -> p.trangThai() == CHO_XAC_NHAN).count());
        m.put("chuaChot", ds.stream().filter(Phien::quaGio).count());
        return m;
    }

    // ================================================================ bán tại quầy

    /**
     * Gọi trước khi tạo / thanh toán hóa đơn tại quầy. STAFF phải đang mở ca của hôm nay; quản lý / admin luôn được.
     */
    public void yeuCauDangTrongCa(Integer idNhanVien, LocalDateTime bayGio) {
        if (idNhanVien == null || !"STAFF".equals(maVaiTro(idNhanVien))) return;
        Phien p = phienDangMo(idNhanVien, bayGio);
        if (p == null) throw new IllegalStateException("Bạn chưa mở ca — bấm \"Mở ca\" ở đầu màn Bán tại quầy để bán hàng.");
        if (!p.ngayLam().equals(bayGio.toLocalDate())) {
            throw new IllegalStateException("Bạn còn " + p.tenCa() + " ngày " + p.ngayLam().format(NGAY) + " chưa chốt — chốt ca đó rồi mở ca hôm nay.");
        }
    }

    /** Hóa đơn tại quầy vừa thanh toán → gắn vào phiên đang mở của người thu (nếu có). */
    @Transactional
    public void ganHoaDon(int idHoaDon, Integer idNhanVien, LocalDateTime bayGio) {
        if (idNhanVien == null) return;
        Phien p = phienDangMo(idNhanVien, bayGio);
        if (p == null || !p.ngayLam().equals(bayGio.toLocalDate())) return;
        jdbc.update("UPDATE hoa_don SET id_phien_ca = ? WHERE id_hoa_don = ? AND loai_hoa_don = 0 AND id_phien_ca IS NULL", p.id(), idHoaDon);
    }
}
