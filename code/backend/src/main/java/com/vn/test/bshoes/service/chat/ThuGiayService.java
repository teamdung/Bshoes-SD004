package com.vn.test.bshoes.service.chat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * #245: "Thử giày cùng BShoes" — chat AI tư vấn phối giày cho khách ĐÃ ĐĂNG NHẬP. Mỗi khách một cuộc trò chuyện
 * (bảng thu_giay_tin, giờ VN). Giới hạn mỗi ngày (giờ VN): số tin và số ảnh khách gửi — cau_hinh thu_giay.tin_ngay /
 * thu_giay.anh_ngay, sửa ở màn Hệ thống. Ảnh lưu ở {app.upload.dir}/thu-giay, tự xóa sau 30 ngày; khách xóa được cả
 * cuộc trò chuyện (kèm ảnh).
 */
@Service
public class ThuGiayService {

    private static final Logger log = LoggerFactory.getLogger(ThuGiayService.class);
    static final String THU_MUC = "thu-giay";
    static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    static final String TIN_NGAY = "thu_giay.tin_ngay";
    static final String ANH_NGAY = "thu_giay.anh_ngay";
    static final int NGAY_GIU_ANH = 30;
    static final int TOI_DA_KY_TU = 1000;
    static final String CAU_CHUA_BAT = "Tính năng Thử giày AI đang tạm dừng. Bạn chat với cửa hàng ở tab bên cạnh nhé.";
    static final String CAU_ANH_HET_HAN = "[Ảnh đã tự xóa sau 30 ngày]";

    public record Tin(int id, String nguoiGui, String noiDung, String anh, List<ThuGiayAi.TheSanPham> sanPham,
                      LocalDateTime thoiGian) {
    }

    /** Lượt còn lại hôm nay. */
    public record Luot(int toiDaTin, int conTin, int toiDaAnh, int conAnh) {
    }

    public record CuocThuGiay(boolean dangBat, List<Tin> tin, Luot luot) {
    }

    public record KetQuaGui(Tin khach, Tin ai, Luot luot) {
    }

    public record CauHinh(int tinNgay, int anhNgay) {
    }

    private final JdbcTemplate jdbc;
    private final ThuGiayAi ai;
    private final JsonMapper json;
    private final Clock clock;
    private final Path thuMuc;

    public ThuGiayService(JdbcTemplate jdbc, ThuGiayAi ai, JsonMapper json, Clock clock,
                          @Value("${app.upload.dir:uploads}") String uploadDir) {
        this.jdbc = jdbc;
        this.ai = ai;
        this.json = json;
        this.clock = clock;
        this.thuMuc = Path.of(uploadDir, THU_MUC);
    }

    private LocalDateTime bayGio() {
        return LocalDateTime.ofInstant(clock.instant(), VN).withNano(0);
    }

    private final RowMapper<Tin> tinMapper = (rs, i) -> new Tin(rs.getInt("id_tin"), rs.getString("nguoi_gui"),
            rs.getString("noi_dung"), rs.getString("anh"), docThe(rs.getString("san_pham")),
            rs.getTimestamp("thoi_gian").toLocalDateTime());

    private List<ThuGiayAi.TheSanPham> docThe(String s) {
        if (s == null || s.isBlank()) return List.of();
        try { return json.readValue(s, new TypeReference<List<ThuGiayAi.TheSanPham>>() { }); } catch (RuntimeException e) { return List.of(); }
    }

    // ------------------------------------------------------------------ cấu hình

    public CauHinh cauHinh() {
        Map<String, String> m = new java.util.HashMap<>();
        jdbc.query("SELECT khoa, gia_tri FROM cau_hinh WHERE khoa IN (?, ?)", rs -> { m.put(rs.getString(1), rs.getString(2)); },
                TIN_NGAY, ANH_NGAY);
        return new CauHinh(so(m.get(TIN_NGAY), 20), so(m.get(ANH_NGAY), 5));
    }

    private static int so(String s, int macDinh) {
        try { return s == null ? macDinh : Integer.parseInt(s.trim()); } catch (NumberFormatException e) { return macDinh; }
    }

    public CauHinh luuCauHinh(CauHinh c, String nguoi) {
        if (c == null) throw new IllegalArgumentException("Thiếu dữ liệu cấu hình.");
        if (c.tinNgay() < 1 || c.tinNgay() > 500) throw new IllegalArgumentException("Số tin mỗi ngày từ 1 đến 500.");
        if (c.anhNgay() < 0 || c.anhNgay() > 100) throw new IllegalArgumentException("Số ảnh mỗi ngày từ 0 đến 100.");
        if (c.anhNgay() > c.tinNgay()) throw new IllegalArgumentException("Số ảnh không được nhiều hơn số tin mỗi ngày.");
        ghi(TIN_NGAY, String.valueOf(c.tinNgay()), nguoi);
        ghi(ANH_NGAY, String.valueOf(c.anhNgay()), nguoi);
        return cauHinh();
    }

    private void ghi(String khoa, String giaTri, String nguoi) {
        if (jdbc.update("UPDATE cau_hinh SET gia_tri = ?, nguoi_cap_nhat = ?, ngay_cap_nhat = ? WHERE khoa = ?",
                giaTri, nguoi, bayGio(), khoa) == 0) {
            jdbc.update("INSERT INTO cau_hinh (khoa, gia_tri, nguoi_cap_nhat, ngay_cap_nhat) VALUES (?, ?, ?, ?)", khoa, giaTri, nguoi, bayGio());
        }
    }

    // ------------------------------------------------------------------ khách

    public Luot luot(int idKhach) {
        CauHinh c = cauHinh();
        LocalDateTime dauNgay = LocalDate.ofInstant(clock.instant(), VN).atStartOfDay();
        // tính cả tin đã bị khách xóa (da_xoa = 1) — xóa cuộc trò chuyện không trả lại lượt
        Map<String, Object> d = jdbc.queryForMap("SELECT COUNT(*) AS tin, COUNT(anh) AS anh FROM thu_giay_tin "
                + "WHERE id_khach_hang = ? AND nguoi_gui = 'KHACH' AND thoi_gian >= ?", idKhach, dauNgay);
        int tin = ((Number) d.get("tin")).intValue();
        int anh = ((Number) d.get("anh")).intValue();
        return new Luot(c.tinNgay(), Math.max(0, c.tinNgay() - tin), c.anhNgay(), Math.max(0, c.anhNgay() - anh));
    }

    public CuocThuGiay cuoc(int idKhach) {
        List<Tin> tin = jdbc.query("SELECT * FROM (SELECT TOP 100 * FROM thu_giay_tin WHERE id_khach_hang = ? AND da_xoa = 0 ORDER BY id_tin DESC) x ORDER BY id_tin",
                tinMapper, idKhach);
        return new CuocThuGiay(ai.dangBat(), tin, luot(idKhach));
    }

    /**
     * Khách gửi chữ và / hoặc 1 ảnh → lưu, gọi AI (đồng bộ), lưu câu trả lời. Hết lượt trong ngày → IllegalStateException.
     */
    public KetQuaGui gui(int idKhach, String noiDung, byte[] anh) {
        String nd = noiDung == null ? "" : noiDung.strip();
        boolean coAnh = anh != null && anh.length > 0;
        if (nd.isEmpty() && !coAnh) throw new IllegalArgumentException("Nhập tin nhắn hoặc chọn ảnh.");
        if (nd.length() > TOI_DA_KY_TU) throw new IllegalArgumentException("Tin nhắn tối đa " + TOI_DA_KY_TU + " ký tự.");
        Luot l = luot(idKhach);
        if (l.conTin() <= 0) {
            throw new IllegalStateException("Hôm nay bạn đã dùng hết " + l.toiDaTin() + " tin nhắn Thử giày AI. Mời bạn quay lại vào ngày mai nhé!");
        }
        if (coAnh && l.conAnh() <= 0) {
            throw new IllegalStateException("Hôm nay bạn đã gửi đủ " + l.toiDaAnh() + " ảnh. Bạn vẫn có thể nhắn chữ, hoặc gửi ảnh vào ngày mai nhé!");
        }
        String url = coAnh ? luuAnh(anh) : null;
        Tin khach = them(idKhach, "KHACH", nd, url, null);
        ThuGiayAi.TraLoi tl;
        if (!ai.dangBat()) {
            tl = new ThuGiayAi.TraLoi(CAU_CHUA_BAT, List.of());
        } else {
            List<ThuGiayAi.Tin> lichSu = jdbc.query("SELECT * FROM (SELECT TOP 40 * FROM thu_giay_tin WHERE id_khach_hang = ? AND da_xoa = 0 ORDER BY id_tin DESC) x ORDER BY id_tin",
                    tinMapper, idKhach).stream().map(t -> new ThuGiayAi.Tin(t.nguoiGui(), t.noiDung(), t.anh())).toList();
            try {
                tl = ai.traLoi(lichSu);
            } catch (RuntimeException e) {
                log.warn("AI thử giày lỗi: {}", e.toString());
                tl = new ThuGiayAi.TraLoi(ClaudeThuGiayAi.CAU_LOI, List.of());
            }
        }
        Tin traLoi = them(idKhach, "AI", tl.noiDung(), null, tl.sanPham());
        return new KetQuaGui(khach, traLoi, luot(idKhach));
    }

    private Tin them(int idKhach, String nguoi, String noiDung, String anh, List<ThuGiayAi.TheSanPham> sp) {
        String nd = noiDung.length() > 4000 ? noiDung.substring(0, 4000) : noiDung;
        String the = sp == null || sp.isEmpty() ? null : json.writeValueAsString(sp);
        LocalDateTime luc = bayGio();
        Integer id = jdbc.queryForObject("INSERT INTO thu_giay_tin (id_khach_hang, nguoi_gui, noi_dung, anh, san_pham, thoi_gian) "
                + "OUTPUT INSERTED.id_tin VALUES (?, ?, ?, ?, ?, ?)", Integer.class, idKhach, nguoi, nd, anh, the, luc);
        return new Tin(id, nguoi, nd, anh, sp == null ? List.of() : sp, luc);
    }

    /** Kiểm tra (JPG / PNG / WEBP ≤ 5 MB theo chữ ký file) rồi lưu; trả đường dẫn hiển thị. */
    String luuAnh(byte[] b) {
        if (b.length > ChatAnhService.TOI_DA_BYTE) throw new IllegalArgumentException("Ảnh tối đa 5 MB.");
        String duoi = ChatAnhService.duoi(b);
        if (duoi == null) throw new IllegalArgumentException("Chỉ gửi được ảnh JPG, PNG hoặc WEBP.");
        String ten = UUID.randomUUID() + duoi;
        try {
            Files.createDirectories(thuMuc);
            Files.write(thuMuc.resolve(ten), b);
        } catch (IOException e) {
            throw new UncheckedIOException("Không lưu được ảnh", e);
        }
        return "/api/uploads/" + THU_MUC + "/" + ten;
    }

    private void xoaFile(String url) {
        if (url == null) return;
        Path p = thuMuc.resolve(url.substring(url.lastIndexOf('/') + 1)).normalize();
        if (!p.startsWith(thuMuc.normalize())) return;
        try { Files.deleteIfExists(p); } catch (IOException e) { log.warn("Không xóa được ảnh {}: {}", p, e.toString()); }
    }

    /**
     * Khách xóa cả cuộc trò chuyện (kèm ảnh). Tin khách gửi HÔM NAY chỉ ẩn (da_xoa = 1, bỏ nội dung) để vẫn tính lượt
     * trong ngày; còn lại xóa hẳn.
     */
    public int xoa(int idKhach) {
        List<String> anh = jdbc.queryForList("SELECT anh FROM thu_giay_tin WHERE id_khach_hang = ? AND anh IS NOT NULL AND da_xoa = 0",
                String.class, idKhach);
        LocalDateTime dauNgay = LocalDate.ofInstant(clock.instant(), VN).atStartOfDay();
        int n = jdbc.update("DELETE FROM thu_giay_tin WHERE id_khach_hang = ? AND NOT (nguoi_gui = 'KHACH' AND thoi_gian >= ?)", idKhach, dauNgay);
        n += jdbc.update("UPDATE thu_giay_tin SET da_xoa = 1, noi_dung = N'', san_pham = NULL "
                + "WHERE id_khach_hang = ? AND nguoi_gui = 'KHACH' AND thoi_gian >= ? AND da_xoa = 0", idKhach, dauNgay);
        anh.forEach(this::xoaFile);
        return n;
    }

    /** Ảnh quá 30 ngày: xóa file, để anh = NULL và ghi chú trên tin. Chạy mỗi ngày lúc 3 giờ. */
    @Scheduled(cron = "${bshoes.thu-giay.don-anh-cron:0 15 3 * * *}", zone = "Asia/Ho_Chi_Minh")
    public int donAnhCu() {
        LocalDateTime moc = bayGio().minusDays(NGAY_GIU_ANH);
        List<Map<String, Object>> cu = jdbc.queryForList("SELECT id_tin, anh FROM thu_giay_tin WHERE anh IS NOT NULL AND thoi_gian < ?", moc);
        for (Map<String, Object> r : cu) {
            xoaFile((String) r.get("anh"));
            jdbc.update("UPDATE thu_giay_tin SET anh = NULL, noi_dung = CASE WHEN noi_dung = N'' THEN ? ELSE noi_dung END WHERE id_tin = ?",
                    CAU_ANH_HET_HAN, r.get("id_tin"));
        }
        // tin đã ẩn từ những ngày trước không còn cần để tính lượt
        jdbc.update("DELETE FROM thu_giay_tin WHERE da_xoa = 1 AND thoi_gian < ?", LocalDate.ofInstant(clock.instant(), VN).atStartOfDay());
        return cu.size();
    }
}
