package com.vn.test.bshoes.service;

import com.vn.test.bshoes.entity.SanPham;
import com.vn.test.bshoes.entity.SanPhamChiTiet;
import com.vn.test.bshoes.repository.SanPhamChiTietRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * UC-AD-43: giỏ hàng nằm ở trình duyệt và chỉ chụp tồn / giá lúc thêm, nên trước khi đặt
 * giỏ hỏi lại server tình trạng hiện tại của từng biến thể. Chỉ đọc, không giữ hàng.
 */
@Service
public class GioHangKiemTraService {

    /** Mã san_pham_chi_tiet.trang_thai (xem SanPhamChiTiet): 0 Ngừng bán, 1 Đang bán, 2 Hết hàng, 3 Đặt trước. */
    private static final int TT_DANG_BAN = 1;
    private static final int TT_HET_HANG = 2;

    /**
     * Tình trạng hiện tại của một dòng giỏ. {@code conBan} = còn được bán qua giỏ (chưa bị ẩn,
     * không ngừng bán / chỉ đặt trước); hết tồn vẫn {@code conBan = true} nhưng {@code ton = 0}.
     */
    public record DongKiemTra(Integer id, Integer idSanPham, String ten, String mau, String size, int ton,
                              Integer trangThai, boolean conBan, BigDecimal donGia, BigDecimal giaBan,
                              String tenChuongTrinh) {
    }

    private final SanPhamChiTietRepository repo;
    private final GiaBanService giaBanService;

    public GioHangKiemTraService(SanPhamChiTietRepository repo, GiaBanService giaBanService) {
        this.repo = repo;
        this.giaBanService = giaBanService;
    }

    @Transactional(readOnly = true)
    public Map<Integer, DongKiemTra> kiemTra(Collection<Integer> ids) {
        Map<Integer, DongKiemTra> out = new LinkedHashMap<>();
        if (ids == null || ids.isEmpty()) return out;
        Map<Integer, GiaBanService.GiaApDung> km = giaBanService.giaKhuyenMai(ids);
        for (SanPhamChiTiet v : repo.findAllById(ids)) {
            SanPham sp = v.getIdSanPham();
            boolean an = Boolean.TRUE.equals(v.getTrangThaiXoa())
                    || (sp != null && (Boolean.TRUE.equals(sp.getTrangThaiXoa()) || Boolean.FALSE.equals(sp.getTrangThai())));
            Integer tt = v.getTrangThai();
            boolean conBan = !an && tt != null && (tt == TT_DANG_BAN || tt == TT_HET_HANG);
            GiaBanService.GiaApDung g = km.get(v.getId());
            out.put(v.getId(), new DongKiemTra(v.getId(), sp != null ? sp.getId() : null,
                    sp != null ? sp.getTenSanPham() : v.getSku(),
                    v.getIdMauSac() != null ? v.getIdMauSac().getTenMauSac() : null,
                    v.getIdKichCo() != null ? v.getIdKichCo().getTenKichCo() : null,
                    Math.max(0, v.getSoLuongTon() == null ? 0 : v.getSoLuongTon()), tt, conBan,
                    v.getDonGia(), g != null ? g.giaSauGiam() : v.getDonGia(),
                    g != null ? g.tenChuongTrinh() : null));
        }
        return out;
    }

    /** "Nike Dunk Low (Đen / 42)" — dùng trong thông báo hết hàng thay cho SKU khách không hiểu. */
    public static String moTaBienThe(SanPhamChiTiet v) {
        if (v == null) return "sản phẩm";
        String ten = v.getIdSanPham() != null && v.getIdSanPham().getTenSanPham() != null
                ? v.getIdSanPham().getTenSanPham() : v.getSku();
        String mau = v.getIdMauSac() != null ? v.getIdMauSac().getTenMauSac() : null;
        String size = v.getIdKichCo() != null ? v.getIdKichCo().getTenKichCo() : null;
        String phu = java.util.stream.Stream.of(mau, size).filter(s -> s != null && !s.isBlank())
                .collect(java.util.stream.Collectors.joining(" / "));
        return phu.isEmpty() ? ten : ten + " (" + phu + ")";
    }
}
