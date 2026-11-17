package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.GoiYSanPhamDto;
import com.vn.test.bshoes.dto.SanPhamDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Gợi ý ở trang chi tiết sản phẩm (UC-AD-59).
 * <ul>
 *   <li>Tương tự: cùng danh mục (+3), cùng thương hiệu (+2), cùng kiểu dáng (+1), giá thấp nhất
 *       lệch không quá 30% (+2). Cần ít nhất cùng danh mục hoặc cùng thương hiệu.</li>
 *   <li>Thường được mua cùng: số hóa đơn (trừ đơn đã hủy) có cả hai sản phẩm.</li>
 * </ul>
 * Không bao giờ gợi ý chính sản phẩm đang xem, sản phẩm đã ẩn hoặc đang hết hàng.
 */
@Service
public class GoiYSanPhamService {

    static final int TOI_DA = 8;
    static final BigDecimal LECH_GIA = new BigDecimal("0.30");

    private final SanPhamService sanPhamService;
    private final JdbcTemplate jdbc;

    public GoiYSanPhamService(SanPhamService sanPhamService, JdbcTemplate jdbc) {
        this.sanPhamService = sanPhamService;
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public GoiYSanPhamDto goiY(int idSanPham) {
        Map<Integer, Integer> muaCung = new LinkedHashMap<>();
        jdbc.query(SQL_MUA_CUNG, rs -> { muaCung.put(rs.getInt(1), rs.getInt(2)); }, idSanPham, idSanPham);
        // Chỉ nạp ứng viên: cùng danh mục / cùng thương hiệu (sản phẩm khác đều 0 điểm) + sản phẩm mua cùng —
        // không nạp cả kho mỗi lần mở trang chi tiết (UC-AD-78).
        Set<Integer> ungVien = new LinkedHashSet<>(jdbc.queryForList(SQL_UNG_VIEN, Integer.class, idSanPham, idSanPham));
        ungVien.add(idSanPham);
        ungVien.addAll(muaCung.keySet());
        List<SanPhamDto> tatCa = sanPhamService.findActiveByIds(ungVien);
        SanPhamDto goc = tatCa.stream().filter(p -> Objects.equals(p.getId(), idSanPham)).findFirst().orElse(null);
        if (goc == null) return new GoiYSanPhamDto(List.of(), List.of());
        return new GoiYSanPhamDto(tuongTu(goc, tatCa), muaCung(goc, tatCa, muaCung));
    }

    /** Sản phẩm chưa ẩn cùng danh mục hoặc cùng thương hiệu với sản phẩm đang xem. */
    static final String SQL_UNG_VIEN =
            "SELECT p.id_san_pham FROM san_pham p JOIN san_pham g ON g.id_san_pham = ? "
            + "WHERE ISNULL(p.trang_thai_xoa, 0) = 0 AND p.id_san_pham <> ? "
            + "AND (p.id_loai_san_pham = g.id_loai_san_pham OR p.id_thuong_hieu = g.id_thuong_hieu)";

    /** Các sản phẩm khác nằm chung hóa đơn với sản phẩm này, kèm số hóa đơn; nhiều đơn trước. */
    static final String SQL_MUA_CUNG =
            "SELECT vb.id_san_pham, COUNT(DISTINCT a.id_hoa_don) AS so_don "
            + "FROM hoa_don_chi_tiet a "
            + "JOIN san_pham_chi_tiet va ON va.id_san_pham_chi_tiet = a.id_san_pham_chi_tiet "
            + "JOIN hoa_don h ON h.id_hoa_don = a.id_hoa_don AND h.trang_thai NOT IN (4, 5, 6, 7) "   // hủy / hoàn hàng không tính
            + "JOIN hoa_don_chi_tiet b ON b.id_hoa_don = a.id_hoa_don "
            + "JOIN san_pham_chi_tiet vb ON vb.id_san_pham_chi_tiet = b.id_san_pham_chi_tiet "
            + "WHERE va.id_san_pham = ? AND vb.id_san_pham <> ? "
            + "GROUP BY vb.id_san_pham ORDER BY so_don DESC, vb.id_san_pham";

    /** Còn bán được: chưa ẩn (findAllActive đã lọc), có biến thể đang bày và còn tồn. */
    static boolean conBan(SanPhamDto p) {
        return Boolean.TRUE.equals(p.getDangBan()) && p.getTongTon() != null && p.getTongTon() > 0;
    }

    static int diem(SanPhamDto goc, SanPhamDto p) {
        boolean cungLoai = goc.getLoaiSP() != null && goc.getLoaiSP().equals(p.getLoaiSP());
        boolean cungHang = goc.getThuongHieu() != null && goc.getThuongHieu().equals(p.getThuongHieu());
        if (!cungLoai && !cungHang) return 0;
        int d = (cungLoai ? 3 : 0) + (cungHang ? 2 : 0);
        if (goc.getKieuDang() != null && goc.getKieuDang().equals(p.getKieuDang())) d += 1;
        if (giaGan(goc.getGiaTu(), p.getGiaTu())) d += 2;
        return d;
    }

    static boolean giaGan(BigDecimal a, BigDecimal b) {
        if (a == null || b == null || a.signum() <= 0) return false;
        return b.subtract(a).abs().divide(a, 4, RoundingMode.HALF_UP).compareTo(LECH_GIA) <= 0;
    }

    static List<GoiYSanPhamDto.The> tuongTu(SanPhamDto goc, List<SanPhamDto> tatCa) {
        return tatCa.stream()
                .filter(p -> !Objects.equals(p.getId(), goc.getId()) && conBan(p))
                .map(p -> Map.entry(p, diem(goc, p)))
                .filter(e -> e.getValue() > 0)
                .sorted(Comparator.comparing((Map.Entry<SanPhamDto, Integer> e) -> -e.getValue())
                        .thenComparing(e -> lechGia(goc.getGiaTu(), e.getKey().getGiaTu())))
                .limit(TOI_DA)
                .map(e -> the(e.getKey(), null))
                .toList();
    }

    static List<GoiYSanPhamDto.The> muaCung(SanPhamDto goc, List<SanPhamDto> tatCa, Map<Integer, Integer> soDon) {
        Map<Integer, SanPhamDto> theoId = new HashMap<>();
        tatCa.forEach(p -> theoId.put(p.getId(), p));
        List<GoiYSanPhamDto.The> kq = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : soDon.entrySet()) {
            SanPhamDto p = theoId.get(e.getKey());
            if (p == null || Objects.equals(p.getId(), goc.getId()) || !conBan(p)) continue;
            kq.add(the(p, e.getValue()));
            if (kq.size() >= TOI_DA) break;
        }
        return kq;
    }

    private static BigDecimal lechGia(BigDecimal a, BigDecimal b) {
        if (a == null || b == null) return BigDecimal.valueOf(Long.MAX_VALUE);
        return b.subtract(a).abs();
    }

    private static GoiYSanPhamDto.The the(SanPhamDto p, Integer soDon) {
        return new GoiYSanPhamDto.The(p.getId(), p.getMa(), p.getTen(), p.getThuongHieu(), p.getImageUrl(),
                p.getGiaTu(), p.getGiaDen(), soDon);
    }
}
