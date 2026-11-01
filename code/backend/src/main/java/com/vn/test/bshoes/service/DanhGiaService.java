package com.vn.test.bshoes.service;

import com.vn.test.bshoes.entity.DanhGia;
import com.vn.test.bshoes.repository.DanhGiaRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Đánh giá sản phẩm (UC-AD-44).
 * <ul>
 *   <li>Chỉ dòng của hóa đơn <b>Hoàn thành</b> thuộc đúng khách đang đăng nhập mới đánh giá được,
 *       mỗi dòng một lần — kiểm tra ở server, không tin giao diện.</li>
 *   <li>Đánh giá bị quản trị ẩn không hiện ở trang chi tiết và không tính vào điểm trung bình.</li>
 *   <li>Ảnh: tối đa 5, chỉ đường dẫn do {@code /api/khach/danh-gia/anh} tạo ra.</li>
 * </ul>
 */
@Service
public class DanhGiaService {

    static final int HOAN_THANH = 3;
    static final int TOI_DA_ANH = 5;
    static final int TOI_DA_NOI_DUNG = 1000;
    /** Ảnh đánh giá do UploadAnh lưu: /api/uploads/dg-&lt;uuid&gt;.(jpg|png|webp). */
    static final Pattern ANH_HOP_LE = Pattern.compile("^/api/uploads/dg-[0-9a-f\\-]{36}\\.(jpg|png|webp)$");

    public record GuiRequest(Integer idHoaDonChiTiet, Integer soSao, String noiDung, List<String> anh) {
    }

    /** Một đánh giá hiện ở trang chi tiết (tên khách đã che bớt). */
    public record DanhGiaHien(Integer id, String tenKhach, Integer soSao, String noiDung, List<String> anh,
                              String phanLoai, String ngayTao, String traLoi, String ngayTraLoi) {
    }

    public record TomTat(BigDecimal trungBinh, int soLuot, Map<Integer, Integer> phanBo, int soCoAnh,
                         List<DanhGiaHien> ds) {
    }

    public record TongHop(Integer idSanPham, BigDecimal trungBinh, int soLuot) {
    }

    public record DanhGiaCuaToi(Integer id, Integer soSao, String noiDung, List<String> anh, Boolean an,
                                String traLoi, String ngayTao) {
    }

    /** Dòng hàng của đơn Hoàn thành — tab Đơn hàng dùng để hiện nút "Đánh giá" / sao đã chấm. */
    public record DongDanhGia(Integer idHoaDonChiTiet, Integer idHoaDon, String maHoaDon, Integer idSanPham,
                              String maSanPham, String tenSanPham, String phanLoai, DanhGiaCuaToi danhGia) {
    }

    public record DanhGiaQl(Integer id, String maHoaDon, String tenKhach, String soDienThoai, Integer idSanPham,
                            String tenSanPham, String phanLoai, Integer soSao, String noiDung, List<String> anh,
                            Boolean an, String lyDoAn, String traLoi, String nguoiTraLoi, String ngayTao) {
    }

    private final DanhGiaRepository repo;
    private final JdbcTemplate jdbc;
    private final Clock clock;

    public DanhGiaService(DanhGiaRepository repo, JdbcTemplate jdbc, Clock clock) {
        this.repo = repo;
        this.jdbc = jdbc;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ khách

    @Transactional
    public DanhGiaCuaToi gui(int idKhachHang, GuiRequest req) {
        if (req == null || req.idHoaDonChiTiet() == null) throw new IllegalArgumentException("Thiếu sản phẩm cần đánh giá.");
        List<Map<String, Object>> dong = jdbc.queryForList(
                "SELECT h.id_khach_hang, h.trang_thai, v.id_san_pham FROM hoa_don_chi_tiet c "
                        + "JOIN hoa_don h ON h.id_hoa_don = c.id_hoa_don "
                        + "JOIN san_pham_chi_tiet v ON v.id_san_pham_chi_tiet = c.id_san_pham_chi_tiet "
                        + "WHERE c.id_hoa_don_chi_tiet = ?", req.idHoaDonChiTiet());
        // Dòng của khách khác trả cùng câu như không tồn tại — không lộ đơn của người khác.
        if (dong.isEmpty() || !Objects.equals(toInt(dong.get(0).get("id_khach_hang")), idKhachHang)) {
            throw new IllegalArgumentException("Bạn chưa mua sản phẩm này nên chưa thể đánh giá.");
        }
        if (!Objects.equals(toInt(dong.get(0).get("trang_thai")), HOAN_THANH)) {
            throw new IllegalStateException("Chỉ đánh giá được khi đơn hàng đã Hoàn thành.");
        }
        if (repo.existsByIdHoaDonChiTiet(req.idHoaDonChiTiet())) {
            throw new IllegalStateException("Bạn đã đánh giá sản phẩm này trong đơn hàng rồi.");
        }
        DanhGia d = new DanhGia();
        d.setIdKhachHang(idKhachHang);
        d.setIdHoaDonChiTiet(req.idHoaDonChiTiet());
        d.setIdSanPham(toInt(dong.get(0).get("id_san_pham")));
        d.setSoSao(kiemTraSao(req.soSao()));
        d.setNoiDung(chuanNoiDung(req.noiDung()));
        d.setAnh(ghepAnh(kiemTraAnh(req.anh())));
        d.setAn(false);
        d.setNgayTao(Instant.now(clock));
        repo.save(d);
        return cuaToi(d);
    }

    @Transactional(readOnly = true)
    public List<DongDanhGia> dongCuaToi(int idKhachHang) {
        return jdbc.query("SELECT c.id_hoa_don_chi_tiet, h.id_hoa_don, h.ma_hoa_don, sp.id_san_pham, sp.ma_san_pham, "
                        + "c.ten_san_pham, ms.ten_mau_sac, kc.ten_kich_co, "
                        + "dg.id_danh_gia, dg.so_sao, dg.noi_dung, dg.anh, dg.an, dg.tra_loi, dg.ngay_tao "
                        + "FROM hoa_don h JOIN hoa_don_chi_tiet c ON c.id_hoa_don = h.id_hoa_don "
                        + "JOIN san_pham_chi_tiet v ON v.id_san_pham_chi_tiet = c.id_san_pham_chi_tiet "
                        + "JOIN san_pham sp ON sp.id_san_pham = v.id_san_pham "
                        + "LEFT JOIN mau_sac ms ON ms.id_mau_sac = v.id_mau_sac "
                        + "LEFT JOIN kich_co kc ON kc.id_kich_co = v.id_kich_co "
                        + "LEFT JOIN danh_gia dg ON dg.id_hoa_don_chi_tiet = c.id_hoa_don_chi_tiet "
                        + "WHERE h.id_khach_hang = ? AND h.trang_thai = ? ORDER BY h.id_hoa_don DESC, c.id_hoa_don_chi_tiet",
                (rs, i) -> new DongDanhGia(rs.getInt("id_hoa_don_chi_tiet"), rs.getInt("id_hoa_don"), rs.getString("ma_hoa_don"),
                        rs.getInt("id_san_pham"), rs.getString("ma_san_pham"), rs.getString("ten_san_pham"),
                        phanLoai(rs.getString("ten_mau_sac"), rs.getString("ten_kich_co")),
                        rs.getObject("id_danh_gia") == null ? null : new DanhGiaCuaToi(rs.getInt("id_danh_gia"),
                                rs.getInt("so_sao"), rs.getString("noi_dung"), tachAnh(rs.getString("anh")),
                                rs.getBoolean("an"), rs.getString("tra_loi"), iso(rs.getTimestamp("ngay_tao")))),
                idKhachHang, HOAN_THANH);
    }

    // ------------------------------------------------------------------ công khai

    /**
     * Đánh giá của một sản phẩm: điểm trung bình, số lượt, phân bố sao (chỉ đánh giá đang hiện) và
     * danh sách lọc theo số sao / có ảnh (null = không lọc).
     */
    @Transactional(readOnly = true)
    public TomTat theoSanPham(int idSanPham, Integer soSao, boolean coAnh) {
        List<DanhGiaHien> tatCa = jdbc.query("SELECT dg.id_danh_gia, kh.ten_khach_hang, dg.so_sao, dg.noi_dung, dg.anh, "
                        + "ms.ten_mau_sac, kc.ten_kich_co, dg.ngay_tao, dg.tra_loi, dg.ngay_tra_loi "
                        + "FROM danh_gia dg JOIN khach_hang kh ON kh.id_khach_hang = dg.id_khach_hang "
                        + "JOIN hoa_don_chi_tiet c ON c.id_hoa_don_chi_tiet = dg.id_hoa_don_chi_tiet "
                        + "JOIN san_pham_chi_tiet v ON v.id_san_pham_chi_tiet = c.id_san_pham_chi_tiet "
                        + "LEFT JOIN mau_sac ms ON ms.id_mau_sac = v.id_mau_sac "
                        + "LEFT JOIN kich_co kc ON kc.id_kich_co = v.id_kich_co "
                        + "WHERE dg.id_san_pham = ? AND dg.an = 0 ORDER BY dg.ngay_tao DESC, dg.id_danh_gia DESC",
                (rs, i) -> new DanhGiaHien(rs.getInt("id_danh_gia"), cheTen(rs.getString("ten_khach_hang")),
                        rs.getInt("so_sao"), rs.getString("noi_dung"), tachAnh(rs.getString("anh")),
                        phanLoai(rs.getString("ten_mau_sac"), rs.getString("ten_kich_co")),
                        iso(rs.getTimestamp("ngay_tao")), rs.getString("tra_loi"), iso(rs.getTimestamp("ngay_tra_loi"))),
                idSanPham);
        return tomTat(tatCa, soSao, coAnh);
    }

    static TomTat tomTat(List<DanhGiaHien> tatCa, Integer soSao, boolean coAnh) {
        Map<Integer, Integer> phanBo = new LinkedHashMap<>();
        for (int s = 5; s >= 1; s--) phanBo.put(s, 0);
        int tong = 0, soCoAnh = 0;
        for (DanhGiaHien d : tatCa) {
            phanBo.merge(d.soSao(), 1, Integer::sum);
            tong += d.soSao();
            if (!d.anh().isEmpty()) soCoAnh++;
        }
        List<DanhGiaHien> loc = tatCa.stream()
                .filter(d -> soSao == null || d.soSao().equals(soSao))
                .filter(d -> !coAnh || !d.anh().isEmpty())
                .toList();
        return new TomTat(trungBinh(tong, tatCa.size()), tatCa.size(), phanBo, soCoAnh, loc);
    }

    /** Điểm trung bình + số lượt (đánh giá đang hiện) của mọi sản phẩm — sao trên thẻ ở trang chủ. */
    @Transactional(readOnly = true)
    public List<TongHop> tongHop() {
        return jdbc.query("SELECT id_san_pham, SUM(so_sao) AS tong, COUNT(*) AS so FROM danh_gia WHERE an = 0 GROUP BY id_san_pham",
                (rs, i) -> new TongHop(rs.getInt("id_san_pham"), trungBinh(rs.getInt("tong"), rs.getInt("so")), rs.getInt("so")));
    }

    // ------------------------------------------------------------------ quản trị

    @Transactional(readOnly = true)
    public List<DanhGiaQl> tatCa() {
        return jdbc.query("SELECT dg.*, h.ma_hoa_don, kh.ten_khach_hang, kh.so_dien_thoai, c.ten_san_pham, "
                        + "ms.ten_mau_sac, kc.ten_kich_co "
                        + "FROM danh_gia dg JOIN khach_hang kh ON kh.id_khach_hang = dg.id_khach_hang "
                        + "JOIN hoa_don_chi_tiet c ON c.id_hoa_don_chi_tiet = dg.id_hoa_don_chi_tiet "
                        + "JOIN hoa_don h ON h.id_hoa_don = c.id_hoa_don "
                        + "JOIN san_pham_chi_tiet v ON v.id_san_pham_chi_tiet = c.id_san_pham_chi_tiet "
                        + "LEFT JOIN mau_sac ms ON ms.id_mau_sac = v.id_mau_sac "
                        + "LEFT JOIN kich_co kc ON kc.id_kich_co = v.id_kich_co "
                        + "ORDER BY dg.ngay_tao DESC, dg.id_danh_gia DESC",
                (rs, i) -> toQl(rs));
    }

    /** Ẩn (vi phạm) / hiện lại một đánh giá. Ẩn cần lý do. */
    @Transactional
    public DanhGiaQl an(int id, boolean an, String lyDo) {
        DanhGia d = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đánh giá."));
        if (an && !StringUtils.hasText(lyDo)) throw new IllegalArgumentException("Nhập lý do ẩn đánh giá.");
        d.setAn(an);
        d.setLyDoAn(an ? lyDo.trim() : null);
        repo.save(d);
        return motQl(id);
    }

    /** Shop trả lời đánh giá; nội dung rỗng = xóa câu trả lời. */
    @Transactional
    public DanhGiaQl traLoi(int id, String noiDung, String nhanVien) {
        DanhGia d = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đánh giá."));
        String nd = noiDung == null ? "" : noiDung.trim();
        if (nd.length() > TOI_DA_NOI_DUNG) throw new IllegalArgumentException("Câu trả lời tối đa " + TOI_DA_NOI_DUNG + " ký tự.");
        d.setTraLoi(nd.isEmpty() ? null : nd);
        d.setNguoiTraLoi(nd.isEmpty() ? null : nhanVien);
        d.setNgayTraLoi(nd.isEmpty() ? null : Instant.now(clock));
        repo.save(d);
        return motQl(id);
    }

    private DanhGiaQl motQl(int id) {
        repo.flush();
        return tatCa().stream().filter(d -> d.id() == id).findFirst().orElseThrow();
    }

    // ------------------------------------------------------------------ hàm thuần

    static int kiemTraSao(Integer soSao) {
        if (soSao == null || soSao < 1 || soSao > 5) throw new IllegalArgumentException("Chọn số sao từ 1 đến 5.");
        return soSao;
    }

    static String chuanNoiDung(String noiDung) {
        String nd = noiDung == null ? "" : noiDung.trim();
        if (nd.length() > TOI_DA_NOI_DUNG) throw new IllegalArgumentException("Nhận xét tối đa " + TOI_DA_NOI_DUNG + " ký tự.");
        return nd.isEmpty() ? null : nd;
    }

    static List<String> kiemTraAnh(List<String> anh) {
        List<String> ds = anh == null ? List.of() : anh.stream().filter(StringUtils::hasText).map(String::trim).distinct().toList();
        if (ds.size() > TOI_DA_ANH) throw new IllegalArgumentException("Tối đa " + TOI_DA_ANH + " ảnh cho một đánh giá.");
        for (String u : ds) {
            if (!ANH_HOP_LE.matcher(u).matches()) throw new IllegalArgumentException("Ảnh đánh giá không hợp lệ.");
        }
        return ds;
    }

    static String ghepAnh(List<String> anh) {
        return anh.isEmpty() ? null : String.join("\n", anh);
    }

    static List<String> tachAnh(String anh) {
        return StringUtils.hasText(anh) ? Arrays.stream(anh.split("\n")).filter(StringUtils::hasText).toList() : List.of();
    }

    /** "Nguyễn Văn An" → "N***n"; tên một ký tự giữ nguyên + "***". */
    static String cheTen(String ten) {
        String t = ten == null ? "" : ten.trim();
        if (t.isEmpty()) return "Khách hàng";
        if (t.length() == 1) return t + "***";
        return t.charAt(0) + "***" + t.charAt(t.length() - 1);
    }

    static BigDecimal trungBinh(int tong, int so) {
        return so == 0 ? BigDecimal.ZERO : BigDecimal.valueOf(tong).divide(BigDecimal.valueOf(so), 1, RoundingMode.HALF_UP);
    }

    static String phanLoai(String mau, String size) {
        return String.join(" / ", java.util.stream.Stream.of(mau, size).filter(StringUtils::hasText).toList());
    }

    private DanhGiaCuaToi cuaToi(DanhGia d) {
        return new DanhGiaCuaToi(d.getId(), d.getSoSao(), d.getNoiDung(), tachAnh(d.getAnh()), d.getAn(), d.getTraLoi(),
                d.getNgayTao() != null ? d.getNgayTao().toString() : null);
    }

    private static DanhGiaQl toQl(ResultSet rs) throws SQLException {
        return new DanhGiaQl(rs.getInt("id_danh_gia"), rs.getString("ma_hoa_don"), rs.getString("ten_khach_hang"),
                rs.getString("so_dien_thoai"), rs.getInt("id_san_pham"), rs.getString("ten_san_pham"),
                phanLoai(rs.getString("ten_mau_sac"), rs.getString("ten_kich_co")), rs.getInt("so_sao"),
                rs.getString("noi_dung"), tachAnh(rs.getString("anh")), rs.getBoolean("an"), rs.getString("ly_do_an"),
                rs.getString("tra_loi"), rs.getString("nguoi_tra_loi"), iso(rs.getTimestamp("ngay_tao")));
    }

    // ngày lưu bằng GETUTCDATE() / Instant UTC → đọc lại như UTC
    private static String iso(Timestamp t) {
        return t == null ? null : t.toLocalDateTime().toInstant(java.time.ZoneOffset.UTC).toString();
    }

    private static Integer toInt(Object o) {
        return o == null ? null : ((Number) o).intValue();
    }
}
