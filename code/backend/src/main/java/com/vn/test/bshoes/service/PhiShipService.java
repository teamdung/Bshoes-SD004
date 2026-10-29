package com.vn.test.bshoes.service;

import com.vn.test.bshoes.entity.BangPhiShip;
import com.vn.test.bshoes.repository.BangPhiShipRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Phí vận chuyển và ngày giao dự kiến (UC-AD-39). Server luôn tự tính từ địa chỉ và tạm tính,
 * không nhận số client gửi lên.
 *
 * <p>Vùng xác định trên chuỗi địa chỉ (bỏ dấu, so khớp nguyên từ): dòng đầu tiên theo
 * {@code thu_tu} có tỉnh / thành khớp, và phường / quận khớp nếu dòng có liệt kê. Dòng không có
 * tỉnh / thành là vùng mặc định. Khi địa chỉ có cấu trúc tỉnh → phường / xã (UC-AD-40) thì chỉ
 * cần ghép chuỗi đó vào là dùng được nguyên cách xác định này.
 */
@Service
public class PhiShipService {

    public static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");

    /** Kết quả tính phí cho một địa chỉ. phiShipGoc là giá của vùng trước khi xét miễn phí. */
    public record BaoGia(String maVung, String tenVung, BigDecimal phiShipGoc, BigDecimal phiShip,
                         BigDecimal mienPhiTu, boolean mienPhi, int soNgayGiao, LocalDate ngayGiaoDuKien) {}

    /** Thay đổi một vùng ở màn Hệ thống. */
    public record CapNhatVung(String tenVung, String tinhThanh, String phuongXa, BigDecimal phiShip,
                              BigDecimal mienPhiTu, Integer soNgayGiao) {}

    private final BangPhiShipRepository repo;
    private final Clock clock;

    public PhiShipService(BangPhiShipRepository repo, Clock clock) {
        this.repo = repo;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public BaoGia baoGia(String diaChi, BigDecimal tamTinh) {
        return tinh(chonVung(diaChi, repo.findAllByOrderByThuTuAscIdAsc()), tamTinh, LocalDate.now(clock.withZone(VN)));
    }

    @Transactional(readOnly = true)
    public List<BangPhiShip> danhSach() {
        return repo.findAllByOrderByThuTuAscIdAsc();
    }

    @Transactional
    public BangPhiShip capNhat(int id, CapNhatVung req, String nguoiCapNhat) {
        BangPhiShip v = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Vùng giao hàng không tồn tại."));
        if (req == null || req.tenVung() == null || req.tenVung().isBlank()) {
            throw new IllegalArgumentException("Nhập tên vùng.");
        }
        if (req.phiShip() == null || req.phiShip().signum() < 0) {
            throw new IllegalArgumentException("Phí ship phải từ 0 ₫ trở lên.");
        }
        if (req.mienPhiTu() != null && req.mienPhiTu().signum() < 0) {
            throw new IllegalArgumentException("Ngưỡng miễn phí phải từ 0 ₫ trở lên (để trống nếu không miễn phí).");
        }
        if (req.soNgayGiao() == null || req.soNgayGiao() < 0 || req.soNgayGiao() > 60) {
            throw new IllegalArgumentException("Số ngày giao phải từ 0 đến 60.");
        }
        v.setTenVung(req.tenVung().trim());
        v.setTinhThanh(trongThanhNull(req.tinhThanh()));
        v.setPhuongXa(trongThanhNull(req.phuongXa()));
        v.setPhiShip(req.phiShip());
        v.setMienPhiTu(req.mienPhiTu());
        v.setSoNgayGiao(req.soNgayGiao());
        v.setNguoiCapNhat(nguoiCapNhat == null ? null : nguoiCapNhat.length() > 50 ? nguoiCapNhat.substring(0, 50) : nguoiCapNhat);
        v.setNgayCapNhat(Instant.now(clock));
        return repo.save(v);
    }

    /** Vùng của địa chỉ theo bảng (đã sắp theo thu_tu); null nếu bảng trống. */
    public static BangPhiShip chonVung(String diaChi, List<BangPhiShip> bang) {
        String dc = " " + chuanHoa(diaChi) + " ";
        BangPhiShip macDinh = null;
        for (BangPhiShip v : bang) {
            if (v.getTinhThanh() == null || v.getTinhThanh().isBlank()) {
                if (macDinh == null) macDinh = v;
                continue;
            }
            if (!coTu(dc, v.getTinhThanh())) continue;
            if (v.getPhuongXa() == null || v.getPhuongXa().isBlank()
                    || Arrays.stream(v.getPhuongXa().split(",")).anyMatch(p -> coTu(dc, p))) {
                return v;
            }
        }
        return macDinh;
    }

    /** Phí = giá vùng, về 0 khi tạm tính đạt ngưỡng miễn phí; ngày giao = hôm nay + số ngày của vùng. */
    public static BaoGia tinh(BangPhiShip vung, BigDecimal tamTinh, LocalDate homNay) {
        if (vung == null) {
            return new BaoGia(null, null, BigDecimal.ZERO, BigDecimal.ZERO, null, false, 0, homNay);
        }
        BigDecimal tt = tamTinh == null ? BigDecimal.ZERO : tamTinh;
        BigDecimal goc = Objects.requireNonNullElse(vung.getPhiShip(), BigDecimal.ZERO);
        boolean mienPhi = vung.getMienPhiTu() != null && tt.compareTo(vung.getMienPhiTu()) >= 0;
        int ngay = vung.getSoNgayGiao() == null ? 0 : vung.getSoNgayGiao();
        return new BaoGia(vung.getMaVung(), vung.getTenVung(), goc, mienPhi ? BigDecimal.ZERO : goc,
                vung.getMienPhiTu(), mienPhi, ngay, homNay.plusDays(ngay));
    }

    /** Bỏ dấu tiếng Việt, chữ thường, ký tự khác chữ / số thành khoảng trắng. */
    static String chuanHoa(String s) {
        if (s == null) return "";
        String t = Normalizer.normalize(s.replace('đ', 'd').replace('Đ', 'D'), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        return t.toLowerCase().replaceAll("[^a-z0-9]+", " ").trim();
    }

    private static boolean coTu(String diaChiDaChuanHoa, String tu) {
        String k = chuanHoa(tu);
        return !k.isEmpty() && diaChiDaChuanHoa.contains(" " + k + " ");
    }

    private static String trongThanhNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
