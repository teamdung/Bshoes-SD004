package com.vn.test.bshoes.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Đọc hóa đơn / dòng hóa đơn cho module đổi trả bằng SQL thuần.
 *
 * Không dùng entity HoaDon / HoaDonChiTiet / SanPhamChiTiet: các entity đó còn
 * theo schema cũ (đang được đồng bộ ở module bán hàng và sản phẩm), đọc qua
 * chúng trên CSDL mới sẽ lỗi cột không tồn tại.
 */
@Repository
public class TraHangHoaDonReader {

    public record HoaDonInfo(Integer id, String ma, Integer idKhachHang, String soDienThoai,
                             String tenKhach, int trangThai, LocalDateTime ngayTao, LocalDateTime ngayHoanThanh) {
        public HoaDonInfo(Integer id, String ma, Integer idKhachHang, String soDienThoai,
                          String tenKhach, int trangThai, LocalDateTime ngayTao) {
            this(id, ma, idKhachHang, soDienThoai, tenKhach, trangThai, ngayTao, null);
        }

        /** UC-AD-51: hạn trả hàng tính từ ngày hoàn thành đơn; chưa có thì từ ngày mua như trước. */
        public LocalDateTime mocTraHang() {
            return ngayHoanThanh != null ? ngayHoanThanh : ngayTao;
        }
    }

    /**
     * Một dòng hóa đơn kèm số lượng đã bị giữ bởi các phiếu khác và thời hạn bảo hành
     * (tháng) của sản phẩm.
     */
    public record DongHoaDon(Integer idHoaDonChiTiet, Integer idSanPhamChiTiet, String sku,
                             String tenSanPham, BigDecimal donGia, int soLuong, int daYeuCau,
                             int thoiHanBaoHanhThang) {
        public int conLai() {
            return Math.max(0, soLuong - daYeuCau);
        }
    }

    private static final String HOA_DON_SQL = """
            SELECT hd.id_hoa_don, hd.ma_hoa_don, hd.id_khach_hang,
                   COALESCE(NULLIF(hd.so_dien_thoai, ''), kh.so_dien_thoai) AS sdt,
                   COALESCE(NULLIF(hd.ten_nguoi_nhan, ''), kh.ten_khach_hang) AS ten,
                   hd.trang_thai, hd.ngay_tao,
                   (SELECT MAX(ls.thoi_gian_thay_doi) FROM lich_su_hoa_don ls
                    WHERE ls.id_hoa_don = hd.id_hoa_don AND ls.trang_thai_moi = 3) AS ngay_hoan_thanh
            FROM hoa_don hd LEFT JOIN khach_hang kh ON kh.id_khach_hang = hd.id_khach_hang
            """;

    // Số lượng đã nằm trong phiếu khác: bỏ qua phiếu bị từ chối, phiếu đã xóa, và
    // phiếu hoàn tất theo hình thức "trả lại khách" (hàng vẫn ở phía khách nên còn
    // được yêu cầu lần sau, ví dụ bảo hành lần hai).
    private static final String DONG_SQL = """
            SELECT hdct.id_hoa_don_chi_tiet, hdct.id_san_pham_chi_tiet, hdct.sku, hdct.ten_san_pham,
                   hdct.don_gia, hdct.so_luong,
                   ISNULL((SELECT SUM(ct.so_luong)
                           FROM phieu_tra_hang_chi_tiet ct
                           JOIN phieu_tra_hang p ON p.id_phieu_tra_hang = ct.id_phieu_tra_hang
                           WHERE ct.id_hoa_don_chi_tiet = hdct.id_hoa_don_chi_tiet
                             AND p.trang_thai_xoa = 0
                             AND p.trang_thai <> 3
                             AND NOT (p.trang_thai = 4 AND p.hinh_thuc_xu_ly = 0)), 0) AS da_yeu_cau,
                   ISNULL(sp.thoi_han_bao_hanh, 0) AS bh
            FROM hoa_don_chi_tiet hdct
            JOIN san_pham_chi_tiet spct ON spct.id_san_pham_chi_tiet = hdct.id_san_pham_chi_tiet
            JOIN san_pham sp ON sp.id_san_pham = spct.id_san_pham
            WHERE hdct.id_hoa_don = ?
            ORDER BY hdct.id_hoa_don_chi_tiet
            """;

    private final JdbcTemplate jdbc;

    public TraHangHoaDonReader(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<HoaDonInfo> findHoaDonByMa(String ma) {
        return jdbc.query(HOA_DON_SQL + " WHERE hd.ma_hoa_don = ?", (rs, i) -> hoaDon(rs), ma)
                .stream().findFirst();
    }

    public Optional<HoaDonInfo> findHoaDonById(Integer id) {
        return jdbc.query(HOA_DON_SQL + " WHERE hd.id_hoa_don = ?", (rs, i) -> hoaDon(rs), id)
                .stream().findFirst();
    }

    public List<DongHoaDon> findDong(Integer idHoaDon) {
        return jdbc.query(DONG_SQL, (rs, i) -> new DongHoaDon(
                rs.getInt("id_hoa_don_chi_tiet"),
                rs.getInt("id_san_pham_chi_tiet"),
                rs.getString("sku"),
                rs.getString("ten_san_pham"),
                rs.getBigDecimal("don_gia"),
                rs.getInt("so_luong"),
                rs.getInt("da_yeu_cau"),
                rs.getInt("bh")), idHoaDon);
    }

    private static HoaDonInfo hoaDon(java.sql.ResultSet rs) throws java.sql.SQLException {
        Timestamp ngay = rs.getTimestamp("ngay_tao");
        Timestamp hoanThanh = rs.getTimestamp("ngay_hoan_thanh");
        // wasNull() phải gọi ngay sau getInt: đơn khách vãng lai không có id khách (trước đây ra 0 → lỗi khóa ngoại)
        Integer idKh = rs.getInt("id_khach_hang");
        if (rs.wasNull()) idKh = null;
        return new HoaDonInfo(
                rs.getInt("id_hoa_don"),
                rs.getString("ma_hoa_don"),
                idKh,
                rs.getString("sdt"),
                rs.getString("ten"),
                rs.getInt("trang_thai"),
                ngay != null ? ngay.toLocalDateTime() : null,
                hoanThanh != null ? hoanThanh.toLocalDateTime() : null);
    }
}
