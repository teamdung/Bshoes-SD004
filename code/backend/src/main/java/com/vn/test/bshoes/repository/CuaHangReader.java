package com.vn.test.bshoes.repository;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

/**
 * Truy vấn lưới cửa hàng (UC-AD-78). Lọc biến thể, gom theo sản phẩm, sắp xếp và cắt trang
 * đều làm trong SQL ({@code OFFSET … FETCH}) — server chỉ đọc và trả đúng số thẻ của trang đang xem.
 *
 * <p>Biến thể được bày: trạng thái khác 0 (Ngừng bán), biến thể và sản phẩm cha chưa xóa mềm — cùng
 * điều kiện với {@code SanPhamChiTietRepository.findForStore}. Biến thể "mua được": còn tồn và không
 * phải hàng đặt trước (trạng thái 3). Giá bán = giá sau giảm thấp nhất còn suất của chương trình đang
 * chạy, như {@code GiaBanService.giaKhuyenMai}.
 */
@Repository
public class CuaHangReader {

    /** Phạm vi biến thể được xét. */
    public enum PhamVi {
        /** Lưới sản phẩm: mọi biến thể bày; xem "Tất cả" (không chọn danh mục) thì bỏ hàng đặt trước vì đã có khối riêng. */
        LUOI,
        /** Mọi biến thể bày (gợi ý tìm kiếm). */
        TAT_CA,
        /** Chỉ biến thể mua được ngay (xu hướng, thẻ khuyến mãi, đã xem gần đây). */
        DANG_BAN,
        /** Chỉ hàng đặt trước (khối "Hàng đặt trước – sắp ra mắt"). */
        DAT_TRUOC
    }

    /**
     * #274: biến thể "sắp ra mắt" = trạng thái Đặt trước VÀ chưa tới ngày dự kiến ra mắt (ngày VN; chưa khai báo ngày vẫn tính).
     * Từ ngày dự kiến trở đi không còn ở khối "Đặt trước – sắp ra mắt", về lưới sản phẩm chính.
     */
    static final String SAP_RA_MAT = "(v.trang_thai = 3 AND (v.ngay_du_kien_ra_mat IS NULL "
            + "OR CAST(v.ngay_du_kien_ra_mat AS DATE) > CAST(DATEADD(HOUR, 7, SYSUTCDATETIME()) AS DATE)))";

    /** Cách sắp xếp; mẫu mua được luôn đứng trước mẫu chỉ đặt trước (UC-AD-77). */
    public enum SapXep { BAN_CHAY, GIA_TANG, GIA_GIAM, GIAM_SAU, SAP_VE, TEN }

    /** Điều kiện lọc. {@code tuKhoa}: các từ đã bỏ dấu, chữ thường — mỗi từ phải có trong văn bản của biến thể. */
    public record DieuKien(PhamVi phamVi, Integer idLoai, List<String> tuKhoa, String thuongHieu, String mau, String size,
                           BigDecimal giaTu, BigDecimal giaDen, Collection<Integer> ids, SapXep sapXep) {
    }

    /** Một mẫu đã gom: số liệu của biến thể đại diện + tổng hợp trên các biến thể khớp. */
    public record DongMau(int idSanPham, String maSanPham, String ten, String thuongHieu, Integer idLoai, String loai,
                          int idDaiDien, BigDecimal giaTu, BigDecimal giaDen, BigDecimal giaGoc, String tenChuongTrinh, boolean nhieuGia,
                          int phanTram, int phanTramToiDa, boolean coTheMua, LocalDate ngayCoHang, int daBan, long tong) {
    }

    /** Biến thể đang bày của một mẫu — để liệt kê màu / size và chọn ảnh. */
    public record DongBienThe(int idSanPham, int id, String anh, Integer idMau, String mau, String size, boolean muaDuoc) {
    }

    public record DongAnh(int idSanPham, Integer idMau, String duongDan) {
    }

    public record DongDanhGia(int idSanPham, int tongSao, int soLuot) {
    }

    /** Một giá trị cho bộ lọc: loại (k = loai / th / mau / size), có ở hàng đặt trước hay không. */
    public record DongLuaChon(String k, String v, boolean datTruoc) {
    }

    public record DongDanhMuc(int idLoai, int soMau, int idSanPhamDau) {
    }

    private static final String DIEU_KIEN_BAY = "v.trang_thai <> 0 AND ISNULL(v.trang_thai_xoa, 0) = 0 AND ISNULL(sp.trang_thai_xoa, 0) = 0";

    /** Văn bản tìm kiếm của biến thể, đã bỏ dấu (đ không có dạng tổ hợp nên thay riêng) — cùng trường với utils/timKiem. */
    private static final String VAN_BAN = "LOWER(REPLACE(REPLACE(CONCAT(sp.ten_san_pham, N' ', th.ten_thuong_hieu, N' ', v.sku, N' ', "
            + "sp.ma_san_pham, N' ', ms.ten_mau_sac, N' ', kc.ten_kich_co, N' ', ls.ten_loai_san_pham), N'đ', N'd'), N'Đ', N'd')) "
            + "COLLATE Latin1_General_CI_AI";

    private static final String TEN_BO_DAU = "LOWER(REPLACE(REPLACE(sp.ten_san_pham, N'đ', N'd'), N'Đ', N'd')) COLLATE Latin1_General_CI_AI";

    private static final String KM = """
            km AS (
              SELECT l.id_san_pham_chi_tiet AS id_spct, l.gia_sau_giam, c.ten_chuong_trinh,
                     ROW_NUMBER() OVER (PARTITION BY l.id_san_pham_chi_tiet ORDER BY l.gia_sau_giam, l.id_chuong_trinh_spct) AS rn
              FROM chuong_trinh_giam_gia_spct l
              JOIN chuong_trinh_giam_gia c ON c.id_chuong_trinh = l.id_chuong_trinh
              WHERE l.trang_thai = 1 AND l.trang_thai_xoa = 0 AND c.trang_thai = 1 AND c.trang_thai_xoa = 0
                AND c.thoi_gian_bat_dau <= :bayGio AND c.thoi_gian_ket_thuc >= :bayGio
                AND (l.gioi_han_so_luong IS NULL OR l.so_luong_da_ban + 1 <= l.gioi_han_so_luong))""";

    private static final String TU_BANG = """
            FROM san_pham_chi_tiet v
              JOIN san_pham sp ON sp.id_san_pham = v.id_san_pham
              JOIN thuong_hieu th ON th.id_thuong_hieu = sp.id_thuong_hieu
              JOIN loai_san_pham ls ON ls.id_loai_san_pham = sp.id_loai_san_pham
              JOIN mau_sac ms ON ms.id_mau_sac = v.id_mau_sac
              JOIN kich_co kc ON kc.id_kich_co = v.id_kich_co
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public CuaHangReader(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Một trang mẫu khớp điều kiện; {@code tong} trên mỗi dòng là số mẫu khớp trên mọi trang. */
    public List<DongMau> timMau(DieuKien d, int boQua, int lay, Instant bayGio) {
        MapSqlParameterSource p = thamSo(bayGio).addValue("boQua", boQua).addValue("lay", lay);
        String sql = cte(d, p) + """
                SELECT m.*, sp.ma_san_pham, sp.ten_san_pham, th.ten_thuong_hieu, sp.id_loai_san_pham, ls.ten_loai_san_pham,
                       ISNULL(b.da_ban, 0) AS da_ban, COUNT(*) OVER () AS tong
                FROM mau m
                  JOIN san_pham sp ON sp.id_san_pham = m.id_san_pham
                  JOIN thuong_hieu th ON th.id_thuong_hieu = sp.id_thuong_hieu
                  JOIN loai_san_pham ls ON ls.id_loai_san_pham = sp.id_loai_san_pham
                  LEFT JOIN ban b ON b.id_san_pham = m.id_san_pham
                ORDER BY CASE WHEN m.co_mua = 1 THEN 0 ELSE 1 END,""" + " " + thuTu(d, p) + """
                , m.id_san_pham
                OFFSET :boQua ROWS FETCH NEXT :lay ROWS ONLY""";
        return jdbc.query(sql, p, (rs, i) -> {
            boolean coMua = rs.getInt("co_mua") == 1;
            Timestamp ngay = rs.getTimestamp("ngay_co_hang");
            return new DongMau(rs.getInt("id_san_pham"), rs.getString("ma_san_pham"), rs.getString("ten_san_pham"),
                    rs.getString("ten_thuong_hieu"), rs.getInt("id_loai_san_pham"), rs.getString("ten_loai_san_pham"),
                    rs.getInt("id_dai_dien"), rs.getBigDecimal("gia_tu"),
                    coMua ? rs.getBigDecimal("gia_mua_max") : rs.getBigDecimal("gia_max"), rs.getBigDecimal("gia_goc"), rs.getString("ten_ct"),
                    (coMua ? rs.getInt("so_gia_mua") : rs.getInt("so_gia")) > 1,
                    rs.getInt("pt_dai_dien"), coMua ? rs.getInt("pt_mua") : rs.getInt("pt_tat_ca"), coMua,
                    ngay == null ? null : ngay.toLocalDateTime().toLocalDate(), rs.getInt("da_ban"), rs.getLong("tong"));
        });
    }

    /** Số mẫu khớp điều kiện (dùng khi trang xin vượt quá trang cuối). */
    public long demMau(DieuKien d, Instant bayGio) {
        MapSqlParameterSource p = thamSo(bayGio);
        Long n = jdbc.queryForObject(cte(d, p) + " SELECT COUNT(*) FROM mau", p, Long.class);
        return n == null ? 0 : n;
    }

    /** Mọi biến thể đang bày của các mẫu cho trước, theo id. */
    public List<DongBienThe> bienThe(Collection<Integer> idSanPham) {
        if (idSanPham.isEmpty()) return List.of();
        return jdbc.query("SELECT v.id_san_pham, v.id_san_pham_chi_tiet, v.image_url, ms.id_mau_sac, ms.ten_mau_sac, kc.ten_kich_co, "
                        + "CASE WHEN v.so_luong_ton > 0 AND v.trang_thai <> 3 THEN 1 ELSE 0 END AS mua_duoc "
                        + TU_BANG + " WHERE v.id_san_pham IN (:ids) AND " + DIEU_KIEN_BAY + " ORDER BY v.id_san_pham_chi_tiet",
                new MapSqlParameterSource("ids", idSanPham),
                (rs, i) -> new DongBienThe(rs.getInt("id_san_pham"), rs.getInt("id_san_pham_chi_tiet"), rs.getString("image_url"),
                        (Integer) rs.getObject("id_mau_sac"), rs.getString("ten_mau_sac"), rs.getString("ten_kich_co"),
                        rs.getInt("mua_duoc") == 1));
    }

    /** Thư viện ảnh của các mẫu, theo thứ tự hiển thị. */
    public List<DongAnh> anh(Collection<Integer> idSanPham) {
        if (idSanPham.isEmpty()) return List.of();
        return jdbc.query("SELECT id_san_pham, id_mau_sac, duong_dan FROM san_pham_anh WHERE id_san_pham IN (:ids) "
                        + "ORDER BY id_san_pham, thu_tu, id_san_pham_anh",
                new MapSqlParameterSource("ids", idSanPham),
                (rs, i) -> new DongAnh(rs.getInt("id_san_pham"), (Integer) rs.getObject("id_mau_sac"), rs.getString("duong_dan")));
    }

    /** Tổng sao + số lượt đánh giá đang hiện của các mẫu. */
    public List<DongDanhGia> danhGia(Collection<Integer> idSanPham) {
        if (idSanPham.isEmpty()) return List.of();
        return jdbc.query("SELECT id_san_pham, SUM(so_sao) AS tong, COUNT(*) AS so FROM danh_gia WHERE an = 0 AND id_san_pham IN (:ids) "
                        + "GROUP BY id_san_pham", new MapSqlParameterSource("ids", idSanPham),
                (rs, i) -> new DongDanhGia(rs.getInt("id_san_pham"), rs.getInt("tong"), rs.getInt("so")));
    }

    /** Giá trị khác nhau của danh mục / thương hiệu / màu / size trên hàng đang bày, tách theo hàng đặt trước. */
    public List<DongLuaChon> luaChon() {
        String bt = "WITH bt AS (SELECT CAST(sp.id_loai_san_pham AS NVARCHAR(100)) AS loai, th.ten_thuong_hieu AS th, "
                + "ms.ten_mau_sac AS mau, kc.ten_kich_co AS size, CASE WHEN " + SAP_RA_MAT + " THEN 1 ELSE 0 END AS dt "
                + TU_BANG + " WHERE " + DIEU_KIEN_BAY + ") ";
        return jdbc.query(bt
                        + "SELECT 'loai' AS k, loai AS v, dt FROM bt GROUP BY loai, dt "
                        + "UNION ALL SELECT 'th', th, dt FROM bt GROUP BY th, dt "
                        + "UNION ALL SELECT 'mau', mau, dt FROM bt GROUP BY mau, dt "
                        + "UNION ALL SELECT 'size', size, dt FROM bt GROUP BY size, dt",
                new MapSqlParameterSource(), (rs, i) -> new DongLuaChon(rs.getString("k"), rs.getString("v"), rs.getInt("dt") == 1));
    }

    /** Số mẫu đang bày theo danh mục (kể cả hàng đặt trước) và mẫu có id nhỏ nhất — lấy ảnh đại diện. */
    public List<DongDanhMuc> danhMuc() {
        return jdbc.query("SELECT sp.id_loai_san_pham, COUNT(DISTINCT v.id_san_pham) AS so, MIN(v.id_san_pham) AS dau "
                        + TU_BANG + " WHERE " + DIEU_KIEN_BAY + " GROUP BY sp.id_loai_san_pham",
                new MapSqlParameterSource(), (rs, i) -> new DongDanhMuc(rs.getInt(1), rs.getInt(2), rs.getInt(3)));
    }

    /** Một thương hiệu / danh mục đang có hàng bày: id (danh mục), tên, số mẫu. */
    public record DongNhom(Integer id, String ten, int soMau) {
    }

    /** Thương hiệu và danh mục đang có hàng bày, kèm số mẫu — cho gợi ý tìm kiếm. */
    public List<DongNhom> thuongHieuBay() {
        return jdbc.query("SELECT th.ten_thuong_hieu, COUNT(DISTINCT v.id_san_pham) AS so " + TU_BANG + " WHERE " + DIEU_KIEN_BAY
                        + " GROUP BY th.ten_thuong_hieu", new MapSqlParameterSource(),
                (rs, i) -> new DongNhom(null, rs.getString(1), rs.getInt(2)));
    }

    public List<DongNhom> danhMucBay() {
        return jdbc.query("SELECT ls.id_loai_san_pham, ls.ten_loai_san_pham, COUNT(DISTINCT v.id_san_pham) AS so " + TU_BANG + " WHERE "
                        + DIEU_KIEN_BAY + " AND ls.trang_thai = 1 GROUP BY ls.id_loai_san_pham, ls.ten_loai_san_pham",
                new MapSqlParameterSource(), (rs, i) -> new DongNhom(rs.getInt(1), rs.getString(2), rs.getInt(3)));
    }

    /** Số mẫu có hàng đặt trước. */
    public int soMauDatTruoc() {
        Integer n = jdbc.queryForObject("SELECT COUNT(DISTINCT v.id_san_pham) " + TU_BANG + " WHERE " + SAP_RA_MAT + " AND " + DIEU_KIEN_BAY,
                new MapSqlParameterSource(), Integer.class);
        return n == null ? 0 : n;
    }

    // ------------------------------------------------------------------ dựng câu truy vấn

    private static MapSqlParameterSource thamSo(Instant bayGio) {
        return new MapSqlParameterSource("bayGio", Timestamp.from(bayGio));
    }

    /** Chuỗi CTE: km → bt (biến thể khớp) → khop (đánh số biến thể đại diện) → mau (gom theo sản phẩm) → ban. */
    private static String cte(DieuKien d, MapSqlParameterSource p) {
        StringBuilder w = new StringBuilder(DIEU_KIEN_BAY);
        switch (d.phamVi()) {
            case LUOI -> { if (d.idLoai() == null) w.append(" AND NOT ").append(SAP_RA_MAT); }
            case DANG_BAN -> w.append(" AND v.so_luong_ton > 0 AND v.trang_thai <> 3");
            case DAT_TRUOC -> w.append(" AND ").append(SAP_RA_MAT);
            case TAT_CA -> { }
        }
        if (d.idLoai() != null) { w.append(" AND sp.id_loai_san_pham = :idLoai"); p.addValue("idLoai", d.idLoai()); }
        if (d.thuongHieu() != null) { w.append(" AND th.ten_thuong_hieu = :thuongHieu"); p.addValue("thuongHieu", d.thuongHieu()); }
        if (d.mau() != null) { w.append(" AND ms.ten_mau_sac = :mau"); p.addValue("mau", d.mau()); }
        if (d.size() != null) { w.append(" AND kc.ten_kich_co = :size"); p.addValue("size", d.size()); }
        if (d.ids() != null) { w.append(" AND v.id_san_pham IN (:ids)"); p.addValue("ids", d.ids()); }
        List<String> tu = d.tuKhoa() == null ? List.of() : d.tuKhoa();
        for (int i = 0; i < tu.size(); i++) {
            w.append(" AND ").append(VAN_BAN).append(" LIKE :tu").append(i).append(" ESCAPE '!'");
            p.addValue("tu" + i, "%" + thoatLike(tu.get(i)) + "%");
        }
        // giá lọc theo giá khách trả (sau giảm) — điều kiện trên cột của CTE nên đặt ở bước khop
        StringBuilder gia = new StringBuilder();
        if (d.giaTu() != null) { gia.append(" AND gia_ban >= :giaTu"); p.addValue("giaTu", d.giaTu()); }
        if (d.giaDen() != null) { gia.append(" AND gia_ban <= :giaDen"); p.addValue("giaDen", d.giaDen()); }
        return "WITH " + KM + """
                ,
                bt AS (
                  SELECT v.id_san_pham_chi_tiet AS id, v.id_san_pham, v.don_gia, v.ngay_du_kien_co_hang,
                         COALESCE(k.gia_sau_giam, v.don_gia) AS gia_ban, k.ten_chuong_trinh,
                         CASE WHEN v.so_luong_ton > 0 AND v.trang_thai <> 3 THEN 1 ELSE 0 END AS mua_duoc,
                         CASE WHEN v.don_gia > 0 AND k.gia_sau_giam < v.don_gia
                              THEN CASE WHEN ROUND((1 - k.gia_sau_giam / v.don_gia) * 100, 0) < 1 THEN 1
                                        ELSE CAST(ROUND((1 - k.gia_sau_giam / v.don_gia) * 100, 0) AS INT) END
                              ELSE 0 END AS pt
                """ + TU_BANG + """
                  LEFT JOIN km k ON k.id_spct = v.id_san_pham_chi_tiet AND k.rn = 1
                """ + "  WHERE " + w + """
                ),
                khop AS (
                  SELECT bt.*, ROW_NUMBER() OVER (PARTITION BY id_san_pham ORDER BY mua_duoc DESC, gia_ban, id) AS thu_tu
                  FROM bt WHERE 1 = 1""" + gia + """
                ),
                mau AS (
                  SELECT id_san_pham,
                         MAX(mua_duoc) AS co_mua,
                         MAX(CASE WHEN thu_tu = 1 THEN id END) AS id_dai_dien,
                         MAX(CASE WHEN thu_tu = 1 THEN gia_ban END) AS gia_tu,
                         MAX(CASE WHEN thu_tu = 1 THEN don_gia END) AS gia_goc,
                         MAX(CASE WHEN thu_tu = 1 THEN ten_chuong_trinh END) AS ten_ct,
                         MAX(CASE WHEN thu_tu = 1 THEN pt END) AS pt_dai_dien,
                         COUNT(DISTINCT CASE WHEN mua_duoc = 1 THEN gia_ban END) AS so_gia_mua,
                         COUNT(DISTINCT gia_ban) AS so_gia,
                         MAX(CASE WHEN mua_duoc = 1 THEN gia_ban END) AS gia_mua_max,
                         MAX(gia_ban) AS gia_max,
                         ISNULL(MAX(CASE WHEN mua_duoc = 1 THEN pt END), 0) AS pt_mua,
                         MAX(pt) AS pt_tat_ca,
                         MIN(ngay_du_kien_co_hang) AS ngay_co_hang
                  FROM khop GROUP BY id_san_pham
                ),
                ban AS (
                  SELECT v.id_san_pham, SUM(ct.so_luong) AS da_ban
                  FROM hoa_don_chi_tiet ct
                    JOIN hoa_don h ON h.id_hoa_don = ct.id_hoa_don AND h.trang_thai NOT IN (4, 5, 6, 7)
                    JOIN san_pham_chi_tiet v ON v.id_san_pham_chi_tiet = ct.id_san_pham_chi_tiet
                  WHERE v.id_san_pham IN (SELECT id_san_pham FROM mau)
                  GROUP BY v.id_san_pham
                )
                """;
    }

    /** Biểu thức ORDER BY trong từng nhóm (sau "mua được trước"). */
    private static String thuTu(DieuKien d, MapSqlParameterSource p) {
        return switch (d.sapXep()) {
            case GIA_TANG -> "m.gia_tu";
            case GIA_GIAM -> "m.gia_tu DESC";
            case GIAM_SAU -> "CASE WHEN m.co_mua = 1 THEN m.pt_mua ELSE m.pt_tat_ca END DESC, ISNULL(b.da_ban, 0) DESC";
            case SAP_VE -> "CASE WHEN m.ngay_co_hang IS NULL THEN 1 ELSE 0 END, m.ngay_co_hang";
            case TEN -> {
                // gợi ý: tên bắt đầu bằng từ khóa đứng trước, rồi theo tên
                String dau = d.tuKhoa() == null || d.tuKhoa().isEmpty() ? "" : String.join(" ", d.tuKhoa());
                p.addValue("dauTen", thoatLike(dau) + "%");
                yield "CASE WHEN " + TEN_BO_DAU + " LIKE :dauTen ESCAPE '!' THEN 0 ELSE 1 END, sp.ten_san_pham";
            }
            case BAN_CHAY -> "ISNULL(b.da_ban, 0) DESC";
        };
    }

    /** Thoát ký tự đặc biệt của LIKE (dùng '!' làm ký tự thoát). */
    static String thoatLike(String s) {
        return s.replace("!", "!!").replace("%", "!%").replace("_", "!_").replace("[", "![");
    }
}
