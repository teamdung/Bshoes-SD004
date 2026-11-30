package com.vn.test.bshoes.service.chat;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * #203: box chat khách ↔ cửa hàng. Trạng thái cuộc chat:
 * <ul>
 *   <li>AI — trợ lý AI trả lời (mặc định, kể cả khi khách đã bấm Gặp nhân viên mà chưa ai nhận);</li>
 *   <li>NHAN_VIEN — một nhân viên đã bấm Nhận / gõ trả lời: AI dừng. Nhân viên đó không mở màn Chat quá
 *       {@code bshoes.chat.nv-roi-sau-giay} (mặc định 120 giây) thì cuộc chat tự trả về AI;</li>
 *   <li>DONG — đã kết thúc; khách nhắn tiếp thì mở lại với AI.</li>
 * </ul>
 * Khách vãng lai được xác định bằng {@code khoa} (chuỗi ngẫu nhiên trình duyệt giữ). Nhân viên "đang online"
 * = đang mở màn Chat (mỗi lần màn Chat hỏi tin mới thì ghi nhận).
 */
@Service
public class ChatService {

    public static final String AI = "AI";
    public static final String NHAN_VIEN = "NHAN_VIEN";
    public static final String DONG = "DONG";

    public static final int DO_DAI_TOI_DA = 1000;
    private static final Pattern KHOA = Pattern.compile("^[A-Za-z0-9-]{16,64}$");

    /** {@code anh}: đường dẫn ảnh đính kèm (#211), tin chỉ có ảnh thì noiDung rỗng. */
    public record TinNhan(int id, String nguoiGui, String tenNhanVien, String noiDung, String anh, LocalDateTime thoiGian) {
    }

    /** #211: thông tin khách cho cột bên phải màn Chat (vãng lai thì chỉ có tên hiển thị). */
    public record ThongTinKhach(String ten, boolean coTaiKhoan, String maKhachHang, String soDienThoai, String email,
                                LocalDateTime batDauLuc) {
    }

    public record CuocChat(int id, String khoa, Integer idKhachHang, String tenKhach, String trangThai, boolean canNhanVien,
                           Integer idNhanVien, String tenNhanVien, LocalDateTime tinCuoiLuc) {
    }

    /** Trả cho khách: trạng thái + tin nhắn (mới). */
    public record ChoKhach(int id, String khoa, String trangThai, boolean canNhanVien, String tenNhanVien,
                           boolean nhanVienOnline, boolean aiDangTraLoi, List<TinNhan> tin) {
    }

    /** Một dòng trong danh sách cuộc chat của nhân viên. */
    public record DongCuocChat(int id, String tenKhach, boolean coTaiKhoan, String trangThai, boolean canNhanVien,
                               Integer idNhanVien, String tenNhanVien, String tinCuoi, String nguoiGuiCuoi,
                               LocalDateTime tinCuoiLuc, int soChuaDoc) {
    }

    private final JdbcTemplate jdbc;
    private final ChatAiService ai;
    private final Clock clock;
    private final Duration nvRoiSau;
    private final int tinMoiPhut;
    /** idNhanVien → lần cuối mở màn Chat. */
    private final Map<Integer, Instant> nvLanCuoi = new ConcurrentHashMap<>();
    /** id cuộc chat → thời điểm các tin gần đây của khách (giới hạn số tin / phút). */
    private final Map<Integer, Deque<Instant>> tinGanDay = new ConcurrentHashMap<>();

    @org.springframework.beans.factory.annotation.Autowired
    public ChatService(JdbcTemplate jdbc, @Lazy ChatAiService ai,
                       @Value("${bshoes.chat.nv-roi-sau-giay:120}") long nvRoiSauGiay,
                       @Value("${bshoes.chat.tin-moi-phut:10}") int tinMoiPhut) {
        this(jdbc, ai, Clock.systemDefaultZone(), Duration.ofSeconds(nvRoiSauGiay), tinMoiPhut);
    }

    ChatService(JdbcTemplate jdbc, ChatAiService ai, Clock clock, Duration nvRoiSau, int tinMoiPhut) {
        this.jdbc = jdbc;
        this.ai = ai;
        this.clock = clock;
        this.nvRoiSau = nvRoiSau;
        this.tinMoiPhut = tinMoiPhut;
        this.batDau = clock.instant();
    }

    /** Lúc khởi động: danh sách nhân viên online nằm trong bộ nhớ nên chưa trả cuộc chat về AI trong {@code nvRoiSau} đầu. */
    private final Instant batDau;

    // ------------------------------------------------------------------ đọc

    private static final String SELECT_CUOC = "SELECT c.*, nv.ten_nhan_vien FROM cuoc_tro_chuyen c "
            + "LEFT JOIN nhan_vien nv ON nv.id_nhan_vien = c.id_nhan_vien ";

    private static final RowMapper<CuocChat> CUOC = (rs, i) -> new CuocChat(rs.getInt("id_cuoc_tro_chuyen"), rs.getString("khoa"),
            (Integer) rs.getObject("id_khach_hang"), rs.getString("ten_khach"), rs.getString("trang_thai"),
            rs.getBoolean("can_nhan_vien"), (Integer) rs.getObject("id_nhan_vien"), rs.getString("ten_nhan_vien"),
            rs.getTimestamp("tin_cuoi_luc").toLocalDateTime());

    private static final RowMapper<TinNhan> TIN = (rs, i) -> new TinNhan(rs.getInt("id_tin_nhan"), rs.getString("nguoi_gui"),
            rs.getString("ten_nhan_vien"), rs.getString("noi_dung"), rs.getString("anh"), rs.getTimestamp("thoi_gian").toLocalDateTime());

    public CuocChat cuoc(int id) {
        List<CuocChat> l = jdbc.query(SELECT_CUOC + "WHERE c.id_cuoc_tro_chuyen = ?", CUOC, id);
        if (l.isEmpty()) throw new IllegalArgumentException("Không tìm thấy cuộc trò chuyện.");
        return l.get(0);
    }

    private CuocChat cuocTheoKhoa(String khoa) {
        if (khoa == null || !KHOA.matcher(khoa).matches()) throw new IllegalArgumentException("Phiên chat không hợp lệ.");
        List<CuocChat> l = jdbc.query(SELECT_CUOC + "WHERE c.khoa = ?", CUOC, khoa);
        if (l.isEmpty()) throw new IllegalArgumentException("Không tìm thấy cuộc trò chuyện — vui lòng tải lại trang.");
        return l.get(0);
    }

    /** Tin sau {@code sauId} (0 = 50 tin gần nhất), cũ trước. */
    public List<TinNhan> tin(int idCuoc, int sauId) {
        String sql = "SELECT t.*, nv.ten_nhan_vien FROM tin_nhan t LEFT JOIN nhan_vien nv ON nv.id_nhan_vien = t.id_nhan_vien "
                + "WHERE t.id_cuoc_tro_chuyen = ? ";
        if (sauId > 0) return jdbc.query(sql + "AND t.id_tin_nhan > ? ORDER BY t.id_tin_nhan", TIN, idCuoc, sauId);
        List<TinNhan> l = new java.util.ArrayList<>(jdbc.query(
                "SELECT * FROM (SELECT TOP 50 t.*, nv.ten_nhan_vien FROM tin_nhan t LEFT JOIN nhan_vien nv ON nv.id_nhan_vien = t.id_nhan_vien "
                        + "WHERE t.id_cuoc_tro_chuyen = ? ORDER BY t.id_tin_nhan DESC) x ORDER BY x.id_tin_nhan", TIN, idCuoc));
        return l;
    }

    /** Lịch sử cho trợ lý AI: {@code n} tin gần nhất, cũ trước. */
    List<TinNhan> tinGanNhat(int idCuoc, int n) {
        return jdbc.query("SELECT * FROM (SELECT TOP (?) t.*, nv.ten_nhan_vien FROM tin_nhan t "
                + "LEFT JOIN nhan_vien nv ON nv.id_nhan_vien = t.id_nhan_vien WHERE t.id_cuoc_tro_chuyen = ? "
                + "ORDER BY t.id_tin_nhan DESC) x ORDER BY x.id_tin_nhan", TIN, n, idCuoc);
    }

    public boolean coNhanVienOnline() {
        Instant moc = clock.instant().minus(nvRoiSau);
        return nvLanCuoi.values().stream().anyMatch(t -> t.isAfter(moc));
    }

    private boolean nvOnline(Integer idNv) {
        Instant t = idNv == null ? null : nvLanCuoi.get(idNv);
        return t != null && t.isAfter(clock.instant().minus(nvRoiSau));
    }

    // ------------------------------------------------------------------ ghi

    int ghiTin(int idCuoc, String nguoiGui, Integer idNv, String noiDung) {
        return ghiTin(idCuoc, nguoiGui, idNv, noiDung, null);
    }

    int ghiTin(int idCuoc, String nguoiGui, Integer idNv, String noiDung, String anh) {
        GeneratedKeyHolder k = new GeneratedKeyHolder();
        Timestamp bayGio = Timestamp.from(clock.instant());
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO tin_nhan (id_cuoc_tro_chuyen, nguoi_gui, id_nhan_vien, noi_dung, anh, thoi_gian) VALUES (?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, idCuoc);
            ps.setString(2, nguoiGui);
            ps.setObject(3, idNv);
            ps.setString(4, noiDung == null ? "" : noiDung);
            ps.setString(5, anh);
            ps.setTimestamp(6, bayGio);
            return ps;
        }, k);
        jdbc.update("UPDATE cuoc_tro_chuyen SET tin_cuoi_luc = ? WHERE id_cuoc_tro_chuyen = ?", bayGio, idCuoc);
        return k.getKey().intValue();
    }

    private void doiTrangThai(int idCuoc, String tt, Integer idNv) {
        jdbc.update("UPDATE cuoc_tro_chuyen SET trang_thai = ?, id_nhan_vien = ?, can_nhan_vien = CASE WHEN ? = 'AI' THEN can_nhan_vien ELSE 0 END "
                + "WHERE id_cuoc_tro_chuyen = ?", tt, idNv, tt, idCuoc);
    }

    private static String sachNoiDung(String noiDung) {
        String s = noiDung == null ? "" : noiDung.strip();
        if (s.isEmpty()) throw new IllegalArgumentException("Nhập nội dung tin nhắn.");
        if (s.length() > DO_DAI_TOI_DA) throw new IllegalArgumentException("Tin nhắn tối đa " + DO_DAI_TOI_DA + " ký tự.");
        return s;
    }

    // ------------------------------------------------------------------ phía khách

    /**
     * Mở (hoặc tiếp tục) cuộc chat. Khách đã đăng nhập: dùng lại cuộc chat chưa đóng của tài khoản (trên máy khác
     * cũng thấy); còn lại theo {@code khoa} trình duyệt gửi lên, chưa có thì tạo mới (khóa không hợp lệ thì server sinh).
     */
    @Transactional
    public ChoKhach mo(String khoa, Integer idKhachHang, String tenKhach) {
        CuocChat c = null;
        if (idKhachHang != null) {
            List<CuocChat> l = jdbc.query(SELECT_CUOC + "WHERE c.id_khach_hang = ? AND c.trang_thai <> 'DONG' "
                    + "ORDER BY c.tin_cuoi_luc DESC", CUOC, idKhachHang);
            if (!l.isEmpty()) c = l.get(0);
        }
        if (c == null && khoa != null && KHOA.matcher(khoa).matches()) {
            List<CuocChat> l = jdbc.query(SELECT_CUOC + "WHERE c.khoa = ?", CUOC, khoa);
            if (!l.isEmpty()) {
                c = l.get(0);
                // cuộc chat của tài khoản khác thì không cho khách khác mở bằng khóa
                if (c.idKhachHang() != null && !c.idKhachHang().equals(idKhachHang)) c = null;
                else if (c.idKhachHang() == null && idKhachHang != null) {
                    jdbc.update("UPDATE cuoc_tro_chuyen SET id_khach_hang = ?, ten_khach = ? WHERE id_cuoc_tro_chuyen = ?",
                            idKhachHang, tenKhach, c.id());
                }
            }
        }
        if (c == null) {
            String k = khoa != null && KHOA.matcher(khoa).matches() && jdbc.queryForObject(
                    "SELECT COUNT(*) FROM cuoc_tro_chuyen WHERE khoa = ?", Integer.class, khoa) == 0
                    ? khoa : UUID.randomUUID().toString();
            jdbc.update("INSERT INTO cuoc_tro_chuyen (khoa, id_khach_hang, ten_khach, ngay_tao, tin_cuoi_luc) VALUES (?, ?, ?, ?, ?)",
                    k, idKhachHang, tenKhach, Timestamp.from(clock.instant()), Timestamp.from(clock.instant()));
            c = cuocTheoKhoa(k);
            ghiTin(c.id(), "AI", null, "Chào bạn 👋 BShoes có thể giúp gì cho bạn? Mình là trợ lý AI, có thể tư vấn mẫu giày, "
                    + "size, giá, khuyến mãi và chính sách. Cần gặp nhân viên, bạn bấm nút \"Gặp nhân viên\" nhé.");
        }
        return choKhach(cuoc(c.id()), 0);
    }

    private ChoKhach choKhach(CuocChat c, int sauId) {
        return new ChoKhach(c.id(), c.khoa(), c.trangThai(), c.canNhanVien(), c.tenNhanVien(), coNhanVienOnline(),
                ai.dangTraLoi(c.id()), tin(c.id(), sauId));
    }

    public ChoKhach tinChoKhach(String khoa, int sauId) {
        return choKhach(cuocTheoKhoa(khoa), Math.max(0, sauId));
    }

    /** Giới hạn số tin (kể cả ảnh) khách gửi mỗi phút trong một cuộc chat. */
    private void kiemTraTocDo(int idCuoc) {
        Instant bayGio = clock.instant();
        Deque<Instant> q = tinGanDay.computeIfAbsent(idCuoc, x -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && q.peekFirst().isBefore(bayGio.minusSeconds(60))) q.pollFirst();
            if (q.size() >= tinMoiPhut) throw new IllegalStateException("Bạn gửi tin quá nhanh — vui lòng đợi một chút.");
            q.addLast(bayGio);
        }
    }

    @Transactional
    public TinNhan khachGui(String khoa, String noiDung) {
        return khachGui(khoa, sachNoiDung(noiDung), null);
    }

    /** #211: khách gửi ảnh (đường dẫn đã lưu bởi ChatAnhService). */
    @Transactional
    public TinNhan khachGuiAnh(String khoa, String anh) {
        return khachGui(khoa, "", anh);
    }

    private TinNhan khachGui(String khoa, String s, String anh) {
        CuocChat c = cuocTheoKhoa(khoa);
        kiemTraTocDo(c.id());
        if (DONG.equals(c.trangThai())) doiTrangThai(c.id(), AI, null);
        int id = ghiTin(c.id(), "KHACH", null, s, anh);
        if (!NHAN_VIEN.equals(c.trangThai())) ai.henTraLoi(c.id());
        return tin(c.id(), id - 1).get(0);
    }

    /** Kiểm tra khóa trước khi lưu ảnh (khóa sai thì không ghi file nào). */
    public void kiemTraKhoa(String khoa) {
        cuocTheoKhoa(khoa);
    }

    /** Khách bấm Gặp nhân viên: đánh dấu cần nhân viên; AI vẫn hỗ trợ tới khi có người nhận. */
    @Transactional
    public ChoKhach goiNhanVien(String khoa) {
        CuocChat c = cuocTheoKhoa(khoa);
        if (NHAN_VIEN.equals(c.trangThai())) return choKhach(c, 0);
        if (DONG.equals(c.trangThai())) doiTrangThai(c.id(), AI, null);
        jdbc.update("UPDATE cuoc_tro_chuyen SET can_nhan_vien = 1 WHERE id_cuoc_tro_chuyen = ?", c.id());
        ghiTin(c.id(), "HE_THONG", null, coNhanVienOnline()
                ? "Đã báo nhân viên, vui lòng chờ trong giây lát. Trong lúc chờ, trợ lý AI vẫn hỗ trợ bạn."
                : "Hiện chưa có nhân viên trực tuyến. Trợ lý AI sẽ tiếp tục hỗ trợ bạn; nhân viên sẽ phản hồi khi trực tuyến.");
        return choKhach(cuoc(c.id()), 0);
    }

    // ------------------------------------------------------------------ phía nhân viên

    /** Ghi nhận nhân viên đang mở màn Chat. */
    public void nvCoMat(int idNv) {
        nvLanCuoi.put(idNv, clock.instant());
    }

    /** Danh sách cuộc chat: chưa đóng (cần nhân viên lên đầu), hoặc cả đã đóng trong 7 ngày. */
    public List<DongCuocChat> danhSach(int idNv, boolean caDaDong) {
        nvCoMat(idNv);
        String sql = "SELECT TOP 100 c.*, nv.ten_nhan_vien, "
                + "(SELECT TOP 1 CASE WHEN t.noi_dung = '' AND t.anh IS NOT NULL THEN N'[Ảnh]' ELSE t.noi_dung END FROM tin_nhan t "
                + "WHERE t.id_cuoc_tro_chuyen = c.id_cuoc_tro_chuyen ORDER BY t.id_tin_nhan DESC) tin_cuoi, "
                + "(SELECT TOP 1 t.nguoi_gui FROM tin_nhan t WHERE t.id_cuoc_tro_chuyen = c.id_cuoc_tro_chuyen ORDER BY t.id_tin_nhan DESC) nguoi_gui_cuoi, "
                + "(SELECT COUNT(*) FROM tin_nhan t WHERE t.id_cuoc_tro_chuyen = c.id_cuoc_tro_chuyen AND t.nguoi_gui = 'KHACH' "
                + "AND t.id_tin_nhan > c.nv_da_doc_den) chua_doc "
                + "FROM cuoc_tro_chuyen c LEFT JOIN nhan_vien nv ON nv.id_nhan_vien = c.id_nhan_vien "
                + "WHERE EXISTS (SELECT 1 FROM tin_nhan t WHERE t.id_cuoc_tro_chuyen = c.id_cuoc_tro_chuyen AND t.nguoi_gui = 'KHACH') "
                + (caDaDong ? "AND (c.trang_thai <> 'DONG' OR c.tin_cuoi_luc > DATEADD(DAY, -7, GETDATE())) " : "AND c.trang_thai <> 'DONG' ")
                + "ORDER BY CASE WHEN c.trang_thai = 'DONG' THEN 1 ELSE 0 END, c.can_nhan_vien DESC, c.tin_cuoi_luc DESC";
        return jdbc.query(sql, (rs, i) -> new DongCuocChat(rs.getInt("id_cuoc_tro_chuyen"),
                tenHienThi(rs.getString("ten_khach"), rs.getInt("id_cuoc_tro_chuyen")), rs.getObject("id_khach_hang") != null,
                rs.getString("trang_thai"), rs.getBoolean("can_nhan_vien"), (Integer) rs.getObject("id_nhan_vien"),
                rs.getString("ten_nhan_vien"), rs.getString("tin_cuoi"), rs.getString("nguoi_gui_cuoi"),
                rs.getTimestamp("tin_cuoi_luc").toLocalDateTime(), rs.getInt("chua_doc")));
    }

    static String tenHienThi(String ten, int id) {
        return ten != null && !ten.isBlank() ? ten : "Khách #" + id;
    }

    /** Số cuộc chat cần nhân viên + có tin khách chưa đọc (chấm đỏ ở menu). Không tính là đang mở màn Chat. */
    public int demCanXuLy() {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM cuoc_tro_chuyen c WHERE c.trang_thai <> 'DONG' AND (c.can_nhan_vien = 1 "
                + "OR EXISTS (SELECT 1 FROM tin_nhan t WHERE t.id_cuoc_tro_chuyen = c.id_cuoc_tro_chuyen AND t.nguoi_gui = 'KHACH' "
                + "AND t.id_tin_nhan > c.nv_da_doc_den AND c.trang_thai = 'NHAN_VIEN'))", Integer.class);
        return n == null ? 0 : n;
    }

    public record ChoNhanVien(CuocChat cuoc, boolean aiDangTraLoi, List<TinNhan> tin, ThongTinKhach khach) {
    }

    /** #211: thông tin khách của cuộc chat (có tài khoản thì lấy SĐT / email / mã từ hồ sơ). */
    ThongTinKhach thongTinKhach(CuocChat c) {
        LocalDateTime batDau = jdbc.queryForObject("SELECT ngay_tao FROM cuoc_tro_chuyen WHERE id_cuoc_tro_chuyen = ?",
                java.sql.Timestamp.class, c.id()).toLocalDateTime();
        if (c.idKhachHang() != null) {
            List<ThongTinKhach> l = jdbc.query("SELECT ten_khach_hang, ma_khach_hang, so_dien_thoai, email FROM khach_hang WHERE id_khach_hang = ?",
                    (rs, i) -> new ThongTinKhach(rs.getString(1), true, rs.getString(2), rs.getString(3), rs.getString(4), batDau),
                    c.idKhachHang());
            if (!l.isEmpty()) return l.get(0);
        }
        return new ThongTinKhach(tenHienThi(c.tenKhach(), c.id()), false, null, null, null, batDau);
    }

    /** Tin của một cuộc chat cho nhân viên; đánh dấu đã đọc. */
    @Transactional
    public ChoNhanVien tinChoNhanVien(int idCuoc, int sauId, int idNv) {
        nvCoMat(idNv);
        CuocChat c = cuoc(idCuoc);
        List<TinNhan> l = tin(idCuoc, Math.max(0, sauId));
        if (!l.isEmpty()) {
            jdbc.update("UPDATE cuoc_tro_chuyen SET nv_da_doc_den = CASE WHEN nv_da_doc_den > ? THEN nv_da_doc_den ELSE ? END "
                    + "WHERE id_cuoc_tro_chuyen = ?", l.get(l.size() - 1).id(), l.get(l.size() - 1).id(), idCuoc);
        }
        return new ChoNhanVien(c, ai.dangTraLoi(idCuoc), l, sauId <= 0 ? thongTinKhach(c) : null);
    }

    private String tenNv(int idNv) {
        List<String> l = jdbc.queryForList("SELECT ten_nhan_vien FROM nhan_vien WHERE id_nhan_vien = ?", String.class, idNv);
        return l.isEmpty() ? "Nhân viên" : l.get(0);
    }

    /** Nhân viên nhận cuộc chat: AI dừng. Đang do nhân viên khác (còn online) phụ trách thì báo lỗi. */
    @Transactional
    public CuocChat nhan(int idCuoc, int idNv) {
        nvCoMat(idNv);
        CuocChat c = cuoc(idCuoc);
        if (NHAN_VIEN.equals(c.trangThai()) && Integer.valueOf(idNv).equals(c.idNhanVien())) return c;
        if (NHAN_VIEN.equals(c.trangThai()) && nvOnline(c.idNhanVien())) {
            throw new IllegalStateException("Cuộc trò chuyện đang do " + c.tenNhanVien() + " phụ trách.");
        }
        doiTrangThai(idCuoc, NHAN_VIEN, idNv);
        ghiTin(idCuoc, "HE_THONG", null, "Nhân viên " + tenNv(idNv) + " đã tham gia cuộc trò chuyện.");
        return cuoc(idCuoc);
    }

    /** Nhân viên gửi tin — chưa nhận thì tự nhận. */
    @Transactional
    public TinNhan nvGui(int idCuoc, int idNv, String noiDung) {
        return nvGui(idCuoc, idNv, sachNoiDung(noiDung), null);
    }

    /** #211: nhân viên gửi ảnh — chưa nhận thì tự nhận như gửi chữ. */
    @Transactional
    public TinNhan nvGuiAnh(int idCuoc, int idNv, String anh) {
        return nvGui(idCuoc, idNv, "", anh);
    }

    private TinNhan nvGui(int idCuoc, int idNv, String s, String anh) {
        nhan(idCuoc, idNv);
        int id = ghiTin(idCuoc, "NHAN_VIEN", idNv, s, anh);
        jdbc.update("UPDATE cuoc_tro_chuyen SET nv_da_doc_den = ? WHERE id_cuoc_tro_chuyen = ?", id, idCuoc);
        return tin(idCuoc, id - 1).get(0);
    }

    /** Trả cuộc chat lại cho AI. */
    @Transactional
    public CuocChat traAi(int idCuoc, int idNv) {
        nvCoMat(idNv);
        CuocChat c = cuoc(idCuoc);
        if (!NHAN_VIEN.equals(c.trangThai())) return c;
        doiTrangThai(idCuoc, AI, null);
        jdbc.update("UPDATE cuoc_tro_chuyen SET can_nhan_vien = 0 WHERE id_cuoc_tro_chuyen = ?", idCuoc);
        ghiTin(idCuoc, "HE_THONG", null, "Nhân viên đã rời cuộc trò chuyện. Trợ lý AI sẽ tiếp tục hỗ trợ bạn.");
        return cuoc(idCuoc);
    }

    @Transactional
    public CuocChat dong(int idCuoc, int idNv) {
        nvCoMat(idNv);
        CuocChat c = cuoc(idCuoc);
        if (DONG.equals(c.trangThai())) return c;
        doiTrangThai(idCuoc, DONG, null);
        jdbc.update("UPDATE cuoc_tro_chuyen SET can_nhan_vien = 0 WHERE id_cuoc_tro_chuyen = ?", idCuoc);
        ghiTin(idCuoc, "HE_THONG", null, "Cuộc trò chuyện đã kết thúc. Bạn có thể nhắn tiếp bất cứ lúc nào.");
        return cuoc(idCuoc);
    }

    /** Cuộc chat của nhân viên đã rời màn Chat quá hạn → trả về AI. Chạy định kỳ. */
    @Scheduled(fixedDelayString = "${bshoes.chat.quet-nv-roi-ms:30000}", initialDelayString = "${bshoes.chat.quet-nv-roi-ms:30000}")
    @Transactional
    public int traVeAiKhiNvRoi() {
        if (clock.instant().isBefore(batDau.plus(nvRoiSau))) return 0;
        int n = 0;
        for (CuocChat c : jdbc.query(SELECT_CUOC + "WHERE c.trang_thai = 'NHAN_VIEN'", CUOC)) {
            if (nvOnline(c.idNhanVien())) continue;
            doiTrangThai(c.id(), AI, null);
            ghiTin(c.id(), "HE_THONG", null, "Nhân viên tạm vắng. Trợ lý AI sẽ tiếp tục hỗ trợ bạn.");
            n++;
        }
        return n;
    }
}
