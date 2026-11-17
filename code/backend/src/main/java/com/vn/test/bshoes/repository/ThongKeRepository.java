package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.HoaDon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.util.List;

/**
 * Truy vấn dashboard theo CSDL mới.
 *
 * <p>#181: hoa_don.ngay_tao lưu UTC — mọi phép theo ngày / tháng / năm dùng {@code DATEADD(HOUR, 7, ngay_tao)} (giờ VN),
 * "bây giờ" dùng {@link GioVN#BAY_GIO} thay cho GETDATE (theo múi giờ máy chủ CSDL). Xem {@link GioVN}.
 *
 * <p>Quy ước chung (xem {@link com.vn.test.bshoes.service.HoaDonTrangThai}):
 * <ul>
 *   <li>Doanh thu, số sản phẩm bán, giá vốn: chỉ hóa đơn Hoàn thành ({@code trang_thai = 3}).</li>
 *   <li>Đếm số đơn: bỏ hóa đơn chờ ở quầy ({@code trang_thai = 0 AND loai_hoa_don = 0}) vì đó
 *       chỉ là giỏ tạm.</li>
 *   <li>Tiền của hóa đơn cộng trên bảng hoa_don, số lượng cộng trên hoa_don_chi_tiet, KHÔNG
 *       JOIN hai bảng rồi SUM tiền hóa đơn (hóa đơn N dòng sẽ bị cộng N lần).</li>
 * </ul>
 */
@Repository
public interface ThongKeRepository extends JpaRepository<HoaDon, Integer> {

    String DON = "NOT (hd.trang_thai = 0 AND hd.loai_hoa_don = 0)";
    String SO_DON = "COUNT(*) AS soDon, "
            + "SUM(CASE WHEN hd.trang_thai = 3 THEN 1 ELSE 0 END) AS donThanhCong, "
            + "SUM(CASE WHEN hd.trang_thai = 4 THEN 1 ELSE 0 END) AS donHuy, ";
    String DOANH_THU = "ISNULL(SUM(CASE WHEN hd.trang_thai = 3 THEN hd.tong_tien_phai_tra ELSE 0 END), 0)";

    @Query(value = "SELECT DAY(" + GioVN.BAY_GIO + ") AS ngay, " + SO_DON + DOANH_THU + " AS tongDoanhThu "
            + "FROM hoa_don hd WHERE " + DON + " AND CAST(DATEADD(HOUR, 7, hd.ngay_tao) AS DATE) = CAST(" + GioVN.BAY_GIO + " AS DATE) "
            + "HAVING COUNT(*) > 0", nativeQuery = true)
    List<Object[]> homNay();

    @Query(value = "SELECT " + SO_DON + DOANH_THU + " AS tongDoanhThu "
            + "FROM hoa_don hd WHERE " + DON + " AND CAST(DATEADD(HOUR, 7, hd.ngay_tao) AS DATE) BETWEEN ?1 AND ?2", nativeQuery = true)
    List<Object[]> theoNgay(Date from, Date to);

    @Query(value = "SELECT MONTH(DATEADD(HOUR, 7, hd.ngay_tao)) AS thang, "
            + "ISNULL(SUM(CASE WHEN hd.trang_thai = 3 THEN sl.soLuong END), 0) AS soSanPhamBan, "
            + "ISNULL(SUM(CASE WHEN hd.trang_thai = 3 THEN hd.tong_tien_ban_dau END), 0) AS tongGiaBan, "
            + "ISNULL(SUM(CASE WHEN hd.trang_thai = 3 THEN hd.tien_giam_gia END), 0) AS tongGiamGia, "
            + DOANH_THU + " AS tongDoanhThu, "
            + "COUNT(*) AS soDon, "
            + "SUM(CASE WHEN hd.trang_thai = 3 THEN 1 ELSE 0 END) AS donThanhCong, "
            + "SUM(CASE WHEN hd.trang_thai = 4 THEN 1 ELSE 0 END) AS donHuy "
            + "FROM hoa_don hd "
            + "LEFT JOIN (SELECT id_hoa_don, SUM(so_luong) AS soLuong FROM hoa_don_chi_tiet GROUP BY id_hoa_don) sl "
            + "  ON sl.id_hoa_don = hd.id_hoa_don "
            + "WHERE " + DON + " AND MONTH(DATEADD(HOUR, 7, hd.ngay_tao)) = ?1 AND YEAR(DATEADD(HOUR, 7, hd.ngay_tao)) = ?2 "
            + "GROUP BY MONTH(DATEADD(HOUR, 7, hd.ngay_tao)) ORDER BY MONTH(DATEADD(HOUR, 7, hd.ngay_tao))", nativeQuery = true)
    List<Object[]> theoThang(int thang, int nam);

    @Query(value = "SELECT MONTH(DATEADD(HOUR, 7, hd.ngay_tao)) AS thang, "
            + "ISNULL(SUM(sl.soLuong), 0) AS soSanPhamBan, SUM(hd.tong_tien_ban_dau) AS tongGiaBan, "
            + "SUM(hd.tien_giam_gia) AS tongGiamGia, SUM(hd.tong_tien_phai_tra) AS tongDoanhThu "
            + "FROM hoa_don hd "
            + "LEFT JOIN (SELECT id_hoa_don, SUM(so_luong) AS soLuong FROM hoa_don_chi_tiet GROUP BY id_hoa_don) sl "
            + "  ON sl.id_hoa_don = hd.id_hoa_don "
            + "WHERE YEAR(DATEADD(HOUR, 7, hd.ngay_tao)) = ?1 AND hd.trang_thai = 3 "
            + "GROUP BY MONTH(DATEADD(HOUR, 7, hd.ngay_tao)) ORDER BY MONTH(DATEADD(HOUR, 7, hd.ngay_tao))", nativeQuery = true)
    List<Object[]> theoNam(int nam);

    @Query(value = "SELECT sp.ma_san_pham as maSP, lsp.ten_loai_san_pham as loaiSP, sp.ten_san_pham as tenSP, cl.ten_chat_lieu as chatLieu, ms.ten_mau_sac as mauSac, kc.ten_kich_co as kichThuoc, spct.so_luong_ton as soLuongTon, "
            + "ISNULL(sales.soLuongBan, 0) as soLuongBan, ISNULL(sales.doanhThu, 0) as doanhThu "
            + "FROM san_pham_chi_tiet spct "
            + "JOIN san_pham sp ON sp.id_san_pham = spct.id_san_pham "
            + "JOIN loai_san_pham lsp ON lsp.id_loai_san_pham = sp.id_loai_san_pham "
            + "JOIN chat_lieu cl ON cl.id_chat_lieu = sp.id_chat_lieu "
            + "JOIN mau_sac ms ON ms.id_mau_sac = spct.id_mau_sac "
            + "JOIN kich_co kc ON kc.id_kich_co = spct.id_kich_co "
            + "LEFT JOIN (SELECT hdct.id_san_pham_chi_tiet AS spctId, SUM(hdct.so_luong) AS soLuongBan, SUM(hdct.thanh_tien) AS doanhThu "
            + "           FROM hoa_don_chi_tiet hdct JOIN hoa_don hd ON hd.id_hoa_don = hdct.id_hoa_don "
            + "           WHERE hd.trang_thai = 3 GROUP BY hdct.id_san_pham_chi_tiet) sales "
            + "  ON sales.spctId = spct.id_san_pham_chi_tiet "
            + "ORDER BY soLuongBan DESC, spct.so_luong_ton ASC", nativeQuery = true)
    List<Object[]> tatCaSanPham();

    @Query(value = "SELECT DISTINCT YEAR(DATEADD(HOUR, 7, ngay_tao)) AS nam FROM hoa_don ORDER BY nam DESC", nativeQuery = true)
    List<Integer> loatNam();

    /** Single-row dashboard summary across all invoices (+ current-month revenue). */
    @Query(value = "SELECT "
            + DOANH_THU + " AS doanhThu, "
            + "ISNULL(SUM(CASE WHEN hd.trang_thai = 3 AND MONTH(DATEADD(HOUR, 7, hd.ngay_tao)) = MONTH(" + GioVN.BAY_GIO + ") AND YEAR(DATEADD(HOUR, 7, hd.ngay_tao)) = YEAR(" + GioVN.BAY_GIO + ") THEN hd.tong_tien_phai_tra ELSE 0 END), 0) AS doanhThuThang, "
            + "COUNT(*) AS soDon, "
            + "SUM(CASE WHEN hd.trang_thai = 3 THEN 1 ELSE 0 END) AS donThanhCong, "
            + "SUM(CASE WHEN hd.trang_thai = 0 THEN 1 ELSE 0 END) AS donCho, "
            + "SUM(CASE WHEN hd.trang_thai = 4 THEN 1 ELSE 0 END) AS donHuy "
            + "FROM hoa_don hd WHERE " + DON, nativeQuery = true)
    List<Object[]> tongQuanRaw();

    /**
     * UC-AD-65: tiền đã hoàn qua phiếu trả hàng Hoàn tất của hóa đơn còn Hoàn thành — [tổng, tháng
     * này theo ngày tạo hóa đơn]. Trả cả đơn đã chuyển Đã hủy nên không bị trừ hai lần.
     */
    @Query(value = "SELECT ISNULL(SUM(pt.so_tien_hoan), 0), "
            + "ISNULL(SUM(CASE WHEN MONTH(DATEADD(HOUR, 7, hd.ngay_tao)) = MONTH(" + GioVN.BAY_GIO + ") AND YEAR(DATEADD(HOUR, 7, hd.ngay_tao)) = YEAR(" + GioVN.BAY_GIO + ") THEN pt.so_tien_hoan ELSE 0 END), 0) "
            + "FROM phieu_tra_hang pt JOIN hoa_don hd ON hd.id_hoa_don = pt.id_hoa_don "
            + "WHERE pt.trang_thai = 4 AND pt.trang_thai_xoa = 0 AND hd.trang_thai = 3", nativeQuery = true)
    List<Object[]> tienHoanTra();

    /** Total units sold across completed invoices. */
    @Query(value = "SELECT ISNULL(SUM(hdct.so_luong), 0) FROM hoa_don_chi_tiet hdct "
            + "JOIN hoa_don hd ON hd.id_hoa_don = hdct.id_hoa_don WHERE hd.trang_thai = 3", nativeQuery = true)
    Long soSanPhamBan();

    /**
     * Giá vốn hàng đã bán (hóa đơn Hoàn thành). san_pham_chi_tiet.gia_nhap là NULL được
     * (CSDL mới, UC-AD-22): SUM bỏ qua dòng chưa có giá nhập, nên đây là giá vốn ĐÃ BIẾT —
     * xem {@link #soDongThieuGiaNhap()}.
     */
    @Query(value = "SELECT ISNULL(SUM(hdct.so_luong * spct.gia_nhap), 0) "
            + "FROM hoa_don_chi_tiet hdct "
            + "JOIN hoa_don hd ON hd.id_hoa_don = hdct.id_hoa_don "
            + "JOIN san_pham_chi_tiet spct ON spct.id_san_pham_chi_tiet = hdct.id_san_pham_chi_tiet "
            + "WHERE hd.trang_thai = 3", nativeQuery = true)
    java.math.BigDecimal giaVonTong();

    /** Số dòng hàng đã bán (Hoàn thành) mà biến thể chưa có giá nhập. > 0 thì lợi nhuận chỉ là ước tính. */
    @Query(value = "SELECT COUNT(*) FROM hoa_don_chi_tiet hdct "
            + "JOIN hoa_don hd ON hd.id_hoa_don = hdct.id_hoa_don "
            + "JOIN san_pham_chi_tiet spct ON spct.id_san_pham_chi_tiet = hdct.id_san_pham_chi_tiet "
            + "WHERE hd.trang_thai = 3 AND spct.gia_nhap IS NULL", nativeQuery = true)
    Long soDongThieuGiaNhap();

    /** Monthly cash flow for a year: revenue, cost of goods (giá vốn), profit. */
    @Query(value = "SELECT m.thang, m.doanhThu, ISNULL(c.giaVon,0) AS giaVon, (m.doanhThu - ISNULL(c.giaVon,0)) AS loiNhuan FROM "
            + "(SELECT MONTH(DATEADD(HOUR, 7, ngay_tao)) AS thang, SUM(tong_tien_phai_tra) AS doanhThu FROM hoa_don "
            + "  WHERE YEAR(DATEADD(HOUR, 7, ngay_tao)) = ?1 AND trang_thai = 3 GROUP BY MONTH(DATEADD(HOUR, 7, ngay_tao))) m "
            + "LEFT JOIN (SELECT MONTH(DATEADD(HOUR, 7, hd.ngay_tao)) AS thang, SUM(hdct.so_luong * spct.gia_nhap) AS giaVon "
            + "  FROM hoa_don hd JOIN hoa_don_chi_tiet hdct ON hd.id_hoa_don = hdct.id_hoa_don "
            + "  JOIN san_pham_chi_tiet spct ON spct.id_san_pham_chi_tiet = hdct.id_san_pham_chi_tiet "
            + "  WHERE YEAR(DATEADD(HOUR, 7, hd.ngay_tao)) = ?1 AND hd.trang_thai = 3 GROUP BY MONTH(DATEADD(HOUR, 7, hd.ngay_tao))) c ON c.thang = m.thang "
            + "ORDER BY m.thang", nativeQuery = true)
    List<Object[]> dongTien(int nam);

    /**
     * ROI theo sản phẩm. Chỉ lấy sản phẩm mà MỌI dòng đã bán đều có giá nhập
     * (COUNT(gia_nhap) = COUNT(*)): thiếu một phần giá vốn thì ROI bị thổi phồng.
     */
    @Query(value = "SELECT TOP 8 sp.ten_san_pham AS ten, SUM(hdct.thanh_tien) AS doanhThu, "
            + "SUM(hdct.so_luong * spct.gia_nhap) AS giaVon "
            + "FROM hoa_don_chi_tiet hdct "
            + "JOIN hoa_don hd ON hd.id_hoa_don = hdct.id_hoa_don "
            + "JOIN san_pham_chi_tiet spct ON spct.id_san_pham_chi_tiet = hdct.id_san_pham_chi_tiet "
            + "JOIN san_pham sp ON sp.id_san_pham = spct.id_san_pham "
            + "WHERE hd.trang_thai = 3 "
            + "GROUP BY sp.ten_san_pham "
            + "HAVING COUNT(spct.gia_nhap) = COUNT(*) AND SUM(hdct.so_luong * spct.gia_nhap) > 0 "
            + "ORDER BY (SUM(hdct.thanh_tien) - SUM(hdct.so_luong * spct.gia_nhap)) / SUM(hdct.so_luong * spct.gia_nhap) DESC",
            nativeQuery = true)
    List<Object[]> roiSanPham();

    /** Customer retention: returning (>1 completed invoice) vs new (exactly 1). */
    @Query(value = "SELECT "
            + "ISNULL(SUM(CASE WHEN t.cnt > 1 THEN 1 ELSE 0 END), 0) AS quayLai, "
            + "ISNULL(SUM(CASE WHEN t.cnt = 1 THEN 1 ELSE 0 END), 0) AS moi "
            + "FROM (SELECT id_khach_hang, COUNT(*) AS cnt FROM hoa_don "
            + "      WHERE trang_thai = 3 AND id_khach_hang IS NOT NULL GROUP BY id_khach_hang) t",
            nativeQuery = true)
    List<Object[]> retention();

    /** Trending products: units sold in @nam vs @nam-1, ordered by growth %. */
    @Query(value = "SELECT TOP 6 t.ten, t.latest AS soLuong, "
            + "CASE WHEN t.prior = 0 THEN 100 ELSE (t.latest - t.prior) * 100 / t.prior END AS growth "
            + "FROM (SELECT sp.ten_san_pham AS ten, "
            + "        SUM(CASE WHEN YEAR(DATEADD(HOUR, 7, hd.ngay_tao)) = ?1 THEN hdct.so_luong ELSE 0 END) AS latest, "
            + "        SUM(CASE WHEN YEAR(DATEADD(HOUR, 7, hd.ngay_tao)) = ?1 - 1 THEN hdct.so_luong ELSE 0 END) AS prior "
            + "      FROM hoa_don_chi_tiet hdct "
            + "      JOIN hoa_don hd ON hd.id_hoa_don = hdct.id_hoa_don "
            + "      JOIN san_pham_chi_tiet spct ON spct.id_san_pham_chi_tiet = hdct.id_san_pham_chi_tiet "
            + "      JOIN san_pham sp ON sp.id_san_pham = spct.id_san_pham "
            + "      WHERE hd.trang_thai = 3 AND YEAR(DATEADD(HOUR, 7, hd.ngay_tao)) IN (?1, ?1 - 1) "
            + "      GROUP BY sp.ten_san_pham) t "
            + "WHERE t.latest > 0 ORDER BY growth DESC",
            nativeQuery = true)
    List<Object[]> trending(int nam);

    /**
     * Tồn kho theo biến thể (UC-AD-23), ít tồn nhất lên đầu. daBan30Ngay chỉ cộng hóa đơn
     * Hoàn thành trong 30 ngày gần nhất. Bỏ biến thể đã xóa mềm.
     */
    @Query(value = "SELECT spct.id_san_pham_chi_tiet, spct.sku, sp.ten_san_pham, ms.ten_mau_sac, kc.ten_kich_co, "
            + "spct.so_luong_ton, ISNULL(b.daBan, 0) AS daBan30Ngay, spct.don_gia "
            + "FROM san_pham_chi_tiet spct "
            + "JOIN san_pham sp ON sp.id_san_pham = spct.id_san_pham "
            + "JOIN mau_sac ms ON ms.id_mau_sac = spct.id_mau_sac "
            + "JOIN kich_co kc ON kc.id_kich_co = spct.id_kich_co "
            + "LEFT JOIN (SELECT hdct.id_san_pham_chi_tiet AS id, SUM(hdct.so_luong) AS daBan "
            + "           FROM hoa_don_chi_tiet hdct JOIN hoa_don hd ON hd.id_hoa_don = hdct.id_hoa_don "
            + "           WHERE hd.trang_thai = 3 AND hd.ngay_tao >= DATEADD(DAY, -30, SYSUTCDATETIME()) "
            + "           GROUP BY hdct.id_san_pham_chi_tiet) b ON b.id = spct.id_san_pham_chi_tiet "
            + "WHERE spct.trang_thai_xoa = 0 "
            + "ORDER BY spct.so_luong_ton ASC, sp.ten_san_pham, kc.ten_kich_co", nativeQuery = true)
    List<Object[]> tonKho();
}
