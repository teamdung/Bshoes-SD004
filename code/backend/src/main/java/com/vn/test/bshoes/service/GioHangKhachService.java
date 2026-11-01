package com.vn.test.bshoes.service;

import com.vn.test.bshoes.entity.GioHangKhach;
import com.vn.test.bshoes.entity.SanPhamChiTiet;
import com.vn.test.bshoes.repository.GioHangKhachRepository;
import com.vn.test.bshoes.repository.SanPhamChiTietRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

/**
 * Giỏ hàng trên server của khách đã đăng nhập (UC-AD-57). Thêm vào giỏ không trừ kho — kho chỉ
 * trừ khi đặt hàng; tồn / giá mới nhất vẫn kiểm lại ở {@link GioHangKiemTraService}.
 */
@Service
public class GioHangKhachService {

    static final int TOI_DA_DONG = 100;
    static final int TOI_DA_SO_LUONG = 999;

    public record Dong(Integer idSanPhamChiTiet, Integer soLuong) {
    }

    /** Dòng giỏ trả về cho storefront — cùng dạng với giỏ trên trình duyệt. */
    public record DongGio(Integer id, Integer idSanPham, String maSanPham, String ten, String mauSize,
                          String img, BigDecimal gia, Integer ton, Integer trangThai, Integer soLuong) {
    }

    private final GioHangKhachRepository repo;
    private final SanPhamChiTietRepository spctRepo;

    public GioHangKhachService(GioHangKhachRepository repo, SanPhamChiTietRepository spctRepo) {
        this.repo = repo;
        this.spctRepo = spctRepo;
    }

    @Transactional(readOnly = true)
    public List<DongGio> lay(int idKhachHang) {
        // Biến thể / sản phẩm đã ẩn không hiện trong giỏ (lần lưu sau sẽ xóa hẳn khỏi bảng).
        return repo.findByKhach(idKhachHang).stream()
                .filter(g -> !an(g.getIdSanPhamChiTiet()))
                .map(GioHangKhachService::toDong).toList();
    }

    static boolean an(SanPhamChiTiet v) {
        return v == null || Boolean.TRUE.equals(v.getTrangThaiXoa())
                || (v.getIdSanPham() != null && Boolean.TRUE.equals(v.getIdSanPham().getTrangThaiXoa()));
    }

    /** Thay toàn bộ giỏ bằng danh sách gửi lên (giỏ trên trình duyệt là nguồn của thao tác vừa làm). */
    @Transactional
    public List<DongGio> thay(int idKhachHang, List<Dong> dong) {
        Map<Integer, Integer> moi = chuanHoa(dong);
        repo.deleteByKhach(idKhachHang);
        repo.flush();
        luu(idKhachHang, moi, Map.of());
        return lay(idKhachHang);
    }

    /**
     * Đăng nhập: gộp giỏ trên máy vào giỏ server — cùng biến thể thì cộng số lượng nhưng không vượt
     * tồn (tồn 0 thì giữ số lượng cũ để giỏ hiện "Hết hàng" thay vì làm mất dòng).
     */
    @Transactional
    public List<DongGio> gop(int idKhachHang, List<Dong> dong) {
        Map<Integer, Integer> tuMay = chuanHoa(dong);
        Map<Integer, GioHangKhach> server = new LinkedHashMap<>();
        repo.findByKhach(idKhachHang).forEach(g -> server.put(g.getIdSanPhamChiTiet().getId(), g));
        Map<Integer, Integer> tong = new LinkedHashMap<>();
        server.forEach((id, g) -> tong.put(id, g.getSoLuong()));
        tuMay.forEach((id, sl) -> tong.merge(id, sl, Integer::sum));
        luu(idKhachHang, tong, server);
        return lay(idKhachHang);
    }

    /** Gộp dòng trùng (cộng), bỏ dòng thiếu id / số lượng ≤ 0, kẹp số lượng tối đa, tối đa 100 dòng. */
    static Map<Integer, Integer> chuanHoa(List<Dong> dong) {
        Map<Integer, Integer> kq = new LinkedHashMap<>();
        for (Dong d : dong == null ? List.<Dong>of() : dong) {
            if (d == null || d.idSanPhamChiTiet() == null || d.soLuong() == null || d.soLuong() <= 0) continue;
            kq.merge(d.idSanPhamChiTiet(), d.soLuong(), Integer::sum);
        }
        if (kq.size() > TOI_DA_DONG) throw new IllegalArgumentException("Giỏ hàng tối đa " + TOI_DA_DONG + " sản phẩm");
        kq.replaceAll((id, sl) -> Math.min(sl, TOI_DA_SO_LUONG));
        return kq;
    }

    /** Số lượng lưu: không vượt tồn khi còn hàng; hết hàng thì giữ nguyên (giỏ sẽ hiện "Hết hàng"). */
    static int kepTheoTon(int soLuong, Integer ton) {
        int t = ton == null ? 0 : ton;
        return t > 0 ? Math.max(1, Math.min(soLuong, t)) : Math.max(1, soLuong);
    }

    private void luu(int idKhachHang, Map<Integer, Integer> soLuong, Map<Integer, GioHangKhach> coSan) {
        if (soLuong.isEmpty()) return;
        Map<Integer, SanPhamChiTiet> bienThe = new HashMap<>();
        spctRepo.findAllById(soLuong.keySet()).forEach(v -> bienThe.put(v.getId(), v));
        Instant now = Instant.now();
        for (Map.Entry<Integer, Integer> e : soLuong.entrySet()) {
            SanPhamChiTiet v = bienThe.get(e.getKey());
            GioHangKhach g = coSan.get(e.getKey());
            if (an(v)) {                       // biến thể đã xóa / ẩn: bỏ khỏi giỏ
                if (g != null) repo.delete(g);
                continue;
            }
            if (g == null) {
                g = new GioHangKhach();
                g.setIdKhachHang(idKhachHang);
                g.setIdSanPhamChiTiet(v);
            }
            g.setSoLuong(Math.min(TOI_DA_SO_LUONG, kepTheoTon(e.getValue(), v.getSoLuongTon())));
            g.setNgayCapNhat(now);
            repo.save(g);
        }
    }

    static DongGio toDong(GioHangKhach g) {
        SanPhamChiTiet v = g.getIdSanPhamChiTiet();
        String mau = v.getIdMauSac() != null ? v.getIdMauSac().getTenMauSac() : null;
        String size = v.getIdKichCo() != null ? v.getIdKichCo().getTenKichCo() : null;
        String mauSize = String.join(" / ", java.util.stream.Stream.of(mau, size).filter(StringUtils::hasText).toList());
        return new DongGio(v.getId(),
                v.getIdSanPham() != null ? v.getIdSanPham().getId() : null,
                v.getIdSanPham() != null ? v.getIdSanPham().getMaSanPham() : null,
                v.getIdSanPham() != null ? v.getIdSanPham().getTenSanPham() : v.getSku(),
                mauSize, v.getImageUrl(), v.getDonGia(), v.getSoLuongTon(), v.getTrangThai(), g.getSoLuong());
    }
}
