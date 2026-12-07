package com.vn.test.bshoes.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;

/**
 * Truy vấn báo cáo kinh doanh (UC-AD-65). #181: tu / den là mốc UTC của nửa đêm giờ VN ({@link GioVN#dauNgay}); kỳ
 * ngày / tháng gom theo giờ VN. Khoảng thời gian luôn nửa mở [tu, den) trên
 * {@code hoa_don.ngay_tao}, cùng mốc với dashboard. Tiền cộng trên bảng hoa_don, số lượng
 * cộng trên bảng chi tiết, không JOIN rồi SUM tiền hóa đơn.
 */
@Repository
public class BaoCaoKinhDoanhReader {

    /** Một dòng tiền theo kỳ và kênh (taiQuay = loai_hoa_don 0). */
    public record DongTien(String ky, boolean online, BigDecimal tien, int soDon) {}

    public record DongHuy(boolean online, int soDon, int soHuy) {}

    public record DongTra(String tenSanPham, int daBan, int daTra) {}

    public record DongLyDo(String lyDo, int soLuong, int soPhieu) {}

    public record DongTon(Integer id, String sku, String ten, String mau, String size, int ton, BigDecimal donGia,
                          BigDecimal giaNhap, int daBan, LocalDate ngayBanCuoi, LocalDate ngayTao) {}

    private static final String HUY = "4";
    private final JdbcTemplate jdbc;

    public BaoCaoKinhDoanhReader(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Biểu thức kỳ: 10 ký tự yyyy-MM-dd theo ngày, 7 ký tự yyyy-MM theo tháng. */
    private static String ky(boolean theoThang) {
        return "CONVERT(char(" + (theoThang ? 7 : 10) + "), " + GioVN.vn("hd.ngay_tao") + ", 23)";   // #181: theo giờ VN
    }

    public List<DongTien> doanhThu(Timestamp tu, Timestamp den, boolean theoThang) {
        String k = ky(theoThang);
        return jdbc.query("SELECT " + k + " AS ky, hd.loai_hoa_don, SUM(hd.tong_tien_phai_tra), COUNT(*) "
                        + "FROM hoa_don hd WHERE hd.trang_thai = 3 AND hd.ngay_tao >= ? AND hd.ngay_tao < ? "
                        + "GROUP BY " + k + ", hd.loai_hoa_don",
                (rs, i) -> new DongTien(rs.getString(1).trim(), rs.getBoolean(2), rs.getBigDecimal(3), rs.getInt(4)),
                tu, den);
    }

    /** Tiền hoàn của phiếu trả hàng hoàn tất, gắn vào kỳ / kênh của hóa đơn gốc còn Hoàn thành. */
    public List<DongTien> hoanTra(Timestamp tu, Timestamp den, boolean theoThang) {
        String k = ky(theoThang);
        return jdbc.query("SELECT " + k + " AS ky, hd.loai_hoa_don, SUM(pt.so_tien_hoan), COUNT(DISTINCT hd.id_hoa_don) "
                        + "FROM phieu_tra_hang pt JOIN hoa_don hd ON hd.id_hoa_don = pt.id_hoa_don "
                        + "WHERE pt.trang_thai = 4 AND pt.trang_thai_xoa = 0 AND pt.so_tien_hoan > 0 "
                        + "AND hd.trang_thai = 3 AND hd.ngay_tao >= ? AND hd.ngay_tao < ? "
                        + "GROUP BY " + k + ", hd.loai_hoa_don",
                (rs, i) -> new DongTien(rs.getString(1).trim(), rs.getBoolean(2), rs.getBigDecimal(3), rs.getInt(4)),
                tu, den);
    }

    /** UC-AD-99: đơn có chi phí giao thất bại (COD hoàn về), tính theo ngày nhận lại hàng (ngay_cap_nhat của đơn Đã hoàn hàng). */
    public com.vn.test.bshoes.dto.BaoCaoKinhDoanhDto.GiaoThatBai giaoThatBai(Timestamp tu, Timestamp den) {
        return jdbc.queryForObject("SELECT COUNT(*), ISNULL(SUM(hd.chi_phi_hoan_hang), 0) FROM hoa_don hd "
                        + "WHERE hd.chi_phi_hoan_hang IS NOT NULL AND hd.ngay_cap_nhat >= ? AND hd.ngay_cap_nhat < ?",
                (rs, i) -> new com.vn.test.bshoes.dto.BaoCaoKinhDoanhDto.GiaoThatBai(rs.getInt(1), rs.getBigDecimal(2)), tu, den);
    }

    /** Số đơn và số đơn Đã hủy theo kênh, bỏ giỏ chờ ở quầy (trang_thai 0 tại quầy). */
    public List<DongHuy> huy(Timestamp tu, Timestamp den) {
        return jdbc.query("SELECT hd.loai_hoa_don, COUNT(*), SUM(CASE WHEN hd.trang_thai = " + HUY + " THEN 1 ELSE 0 END) "
                        + "FROM hoa_don hd WHERE NOT (hd.trang_thai = 0 AND hd.loai_hoa_don = 0) "
                        + "AND hd.ngay_tao >= ? AND hd.ngay_tao < ? GROUP BY hd.loai_hoa_don",
                (rs, i) -> new DongHuy(rs.getBoolean(1), rs.getInt(2), rs.getInt(3)), tu, den);
    }

    /** Theo sản phẩm: đã bán trên đơn Hoàn thành và đã trả (phiếu trả hàng Hợp lệ / Hoàn tất) của chính các đơn đó. */
    public List<DongTra> traTheoSanPham(Timestamp tu, Timestamp den) {
        return jdbc.query("SELECT sp.ten_san_pham, SUM(b.daBan), SUM(ISNULL(t.daTra, 0)) "
                        + "FROM (SELECT hdct.id_hoa_don_chi_tiet, hdct.id_san_pham_chi_tiet, hdct.so_luong AS daBan "
                        + "      FROM hoa_don_chi_tiet hdct JOIN hoa_don hd ON hd.id_hoa_don = hdct.id_hoa_don "
                        + "      WHERE hd.trang_thai = 3 AND hd.ngay_tao >= ? AND hd.ngay_tao < ?) b "
                        + "LEFT JOIN (SELECT ct.id_hoa_don_chi_tiet, SUM(ct.so_luong) AS daTra "
                        + "      FROM phieu_tra_hang_chi_tiet ct JOIN phieu_tra_hang pt ON pt.id_phieu_tra_hang = ct.id_phieu_tra_hang "
                        + "      WHERE pt.loai_phieu = 0 AND pt.trang_thai IN (2, 4) AND pt.trang_thai_xoa = 0 "
                        + "      GROUP BY ct.id_hoa_don_chi_tiet) t ON t.id_hoa_don_chi_tiet = b.id_hoa_don_chi_tiet "
                        + "JOIN san_pham_chi_tiet spct ON spct.id_san_pham_chi_tiet = b.id_san_pham_chi_tiet "
                        + "JOIN san_pham sp ON sp.id_san_pham = spct.id_san_pham "
                        + "GROUP BY sp.ten_san_pham",
                (rs, i) -> new DongTra(rs.getString(1), rs.getInt(2), rs.getInt(3)), tu, den);
    }

    /** Lý do trả hàng (phiếu trả hàng không bị từ chối / xóa) của đơn mua trong kỳ. */
    public List<DongLyDo> traTheoLyDo(Timestamp tu, Timestamp den) {
        return jdbc.query("SELECT NULLIF(LTRIM(RTRIM(ct.ly_do)), '') AS lyDo, SUM(ct.so_luong), COUNT(DISTINCT pt.id_phieu_tra_hang) "
                        + "FROM phieu_tra_hang_chi_tiet ct JOIN phieu_tra_hang pt ON pt.id_phieu_tra_hang = ct.id_phieu_tra_hang "
                        + "JOIN hoa_don hd ON hd.id_hoa_don = pt.id_hoa_don "
                        + "WHERE pt.loai_phieu = 0 AND pt.trang_thai NOT IN (3, 5) AND pt.trang_thai_xoa = 0 "
                        + "AND hd.ngay_tao >= ? AND hd.ngay_tao < ? "
                        + "GROUP BY NULLIF(LTRIM(RTRIM(ct.ly_do)), '')",
                (rs, i) -> new DongLyDo(rs.getString(1), rs.getInt(2), rs.getInt(3)), tu, den);
    }

    /** Mọi biến thể chưa xóa: tồn, giá, số bán trong kỳ, ngày bán cuối (mọi thời điểm, đơn Hoàn thành). */
    public List<DongTon> tonKho(Timestamp tu, Timestamp den) {
        return jdbc.query("SELECT spct.id_san_pham_chi_tiet, spct.sku, sp.ten_san_pham, ms.ten_mau_sac, kc.ten_kich_co, "
                        + "spct.so_luong_ton, spct.don_gia, spct.gia_nhap, ISNULL(b.daBan, 0), " + GioVN.vn("b2.cuoi") + ", " + GioVN.vn("spct.ngay_tao") + " "
                        + "FROM san_pham_chi_tiet spct "
                        + "JOIN san_pham sp ON sp.id_san_pham = spct.id_san_pham "
                        + "JOIN mau_sac ms ON ms.id_mau_sac = spct.id_mau_sac "
                        + "JOIN kich_co kc ON kc.id_kich_co = spct.id_kich_co "
                        + "LEFT JOIN (SELECT hdct.id_san_pham_chi_tiet AS id, SUM(hdct.so_luong) AS daBan "
                        + "           FROM hoa_don_chi_tiet hdct JOIN hoa_don hd ON hd.id_hoa_don = hdct.id_hoa_don "
                        + "           WHERE hd.trang_thai = 3 AND hd.ngay_tao >= ? AND hd.ngay_tao < ? "
                        + "           GROUP BY hdct.id_san_pham_chi_tiet) b ON b.id = spct.id_san_pham_chi_tiet "
                        + "LEFT JOIN (SELECT hdct.id_san_pham_chi_tiet AS id, MAX(hd.ngay_tao) AS cuoi "
                        + "           FROM hoa_don_chi_tiet hdct JOIN hoa_don hd ON hd.id_hoa_don = hdct.id_hoa_don "
                        + "           WHERE hd.trang_thai = 3 GROUP BY hdct.id_san_pham_chi_tiet) b2 ON b2.id = spct.id_san_pham_chi_tiet "
                        + "WHERE spct.trang_thai_xoa = 0",
                (rs, i) -> {
                    Timestamp cuoi = rs.getTimestamp(10), tao = rs.getTimestamp(11);
                    return new DongTon(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5),
                            rs.getInt(6), rs.getBigDecimal(7), rs.getBigDecimal(8), rs.getInt(9),
                            cuoi == null ? null : cuoi.toLocalDateTime().toLocalDate(),
                            tao == null ? null : tao.toLocalDateTime().toLocalDate());
                }, tu, den);
    }
}
