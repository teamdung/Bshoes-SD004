package com.vn.test.bshoes.service;

import com.vn.test.bshoes.entity.ChuongTrinhGiamGiaSpct;
import com.vn.test.bshoes.repository.ChuongTrinhGiamGiaSpctRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Giá bán theo chương trình giảm giá (UC-AD-25), dùng chung cho POS và đơn online.
 *
 * <p>Một biến thể có thể nằm trong nhiều chương trình đang chạy: lấy giá sau giảm THẤP nhất
 * còn đủ suất. Dòng hóa đơn không lưu id chương trình (CSDL không có cột), nên suất được
 * giữ / trả theo cặp (biến thể, giá sau giảm đã chụp vào dòng).
 */
@Service
public class GiaBanService {

    /** Giá khuyến mãi áp dụng cho một biến thể. */
    public record GiaApDung(Integer idChuongTrinhSpct, String maChuongTrinh, String tenChuongTrinh,
                            BigDecimal giaGoc, BigDecimal giaSauGiam) {
    }

    private final ChuongTrinhGiamGiaSpctRepository repo;

    public GiaBanService(ChuongTrinhGiamGiaSpctRepository repo) {
        this.repo = repo;
    }

    /** Giá khuyến mãi tốt nhất còn ít nhất 1 suất của từng biến thể (biến thể không có thì vắng). */
    @Transactional(readOnly = true)
    public Map<Integer, GiaApDung> giaKhuyenMai(Collection<Integer> idSpct) {
        Map<Integer, GiaApDung> out = new LinkedHashMap<>();
        if (idSpct == null || idSpct.isEmpty()) return out;
        repo.findDangApDung(idSpct, Instant.now()).stream()
                .filter(l -> ChuongTrinhRules.conSuat(l.getGioiHanSoLuong(), l.getSoLuongDaBan(), 1))
                .sorted(Comparator.comparing(ChuongTrinhGiamGiaSpct::getGiaSauGiam))
                .forEach(l -> out.putIfAbsent(l.getIdSanPhamChiTiet().getId(), toGia(l)));
        return out;
    }

    /** Giá khuyến mãi áp được cho soLuong đơn vị của một biến thể, hoặc null (bán giá thường). */
    @Transactional(readOnly = true)
    public GiaApDung giaChoBan(int idSpct, int soLuong) {
        return repo.findDangApDung(List.of(idSpct), Instant.now()).stream()
                .filter(l -> ChuongTrinhRules.conSuat(l.getGioiHanSoLuong(), l.getSoLuongDaBan(), soLuong))
                .min(Comparator.comparing(ChuongTrinhGiamGiaSpct::getGiaSauGiam))
                .map(GiaBanService::toGia)
                .orElse(null);
    }

    /** Chốt đơn: trừ suất cho dòng đã bán theo giá khuyến mãi. Hết suất thì báo để thu ngân xử lý. */
    @Transactional
    public void giuSuat(int idSpct, BigDecimal giaSauGiam, int soLuong) {
        ChuongTrinhGiamGiaSpct l = repo.findTheoGia(idSpct, giaSauGiam).stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("Chương trình giảm giá của sản phẩm đã kết thúc — xóa và thêm lại sản phẩm để tính giá mới."));
        if (repo.giuSuat(l.getId(), soLuong) == 0) {
            throw new IllegalStateException("Chương trình giảm giá đã hết suất cho sản phẩm này — xóa và thêm lại sản phẩm để tính giá thường.");
        }
    }

    /** Hủy / trả hàng: trả lại suất đã giữ (bỏ qua nếu chương trình đã bị xóa khỏi biến thể). */
    @Transactional
    public void traSuat(int idSpct, BigDecimal giaSauGiam, int soLuong) {
        repo.findTheoGia(idSpct, giaSauGiam).stream().findFirst().ifPresent(l -> repo.traSuat(l.getId(), soLuong));
    }

    private static GiaApDung toGia(ChuongTrinhGiamGiaSpct l) {
        return new GiaApDung(l.getId(), l.getIdChuongTrinh().getMaChuongTrinh(), l.getIdChuongTrinh().getTenChuongTrinh(),
                l.getGiaGoc(), l.getGiaSauGiam());
    }
}
