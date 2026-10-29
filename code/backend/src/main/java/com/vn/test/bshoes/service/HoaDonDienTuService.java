package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.HoaDonDienTuDto;
import com.vn.test.bshoes.dto.LapHoaDonDienTuRequest;
import com.vn.test.bshoes.entity.HoaDon;
import com.vn.test.bshoes.entity.HoaDonChiTiet;
import com.vn.test.bshoes.entity.HoaDonDienTu;
import com.vn.test.bshoes.repository.HoaDonChiTietRepository;
import com.vn.test.bshoes.repository.HoaDonDienTuRepository;
import com.vn.test.bshoes.repository.HoaDonRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import static com.vn.test.bshoes.service.HoaDonTrangThai.DA_HUY;
import static com.vn.test.bshoes.service.HoaDonTrangThai.HOAN_THANH;

/**
 * Hóa đơn điện tử MÔ PHỎNG (UC-AD-67) — không gửi lên nhà cung cấp / cơ quan thuế thật.
 *
 * <p>Lập cho hóa đơn Hoàn thành, mỗi hóa đơn một lần. Giá bán đã gồm thuế GTGT nên tách ngược:
 * tiền thuế = tổng × thuế suất / (100 + thuế suất), làm tròn đồng. Gửi email chờ dịch vụ email
 * của UC-AD-45 (#72): tới lúc đó trạng thái email là "chưa gửi".
 */
@Service
public class HoaDonDienTuService {

    public static final HoaDonDienTuDto.NguoiBan NGUOI_BAN =
            new HoaDonDienTuDto.NguoiBan("Cửa hàng giày BShoes (mô phỏng)", "0109999999", "Hà Nội");
    private static final Pattern MST = Pattern.compile("^\\d{10}(-\\d{3})?$");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final String KY_TU = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RND = new SecureRandom();

    private final HoaDonDienTuRepository repo;
    private final HoaDonRepository hoaDonRepository;
    private final HoaDonChiTietRepository chiTietRepository;
    private final JdbcTemplate jdbc;
    private final Clock clock;

    @Value("${bshoes.hddt.thue-suat:10}")
    private int thueSuat = 10;

    public HoaDonDienTuService(HoaDonDienTuRepository repo, HoaDonRepository hoaDonRepository,
                               HoaDonChiTietRepository chiTietRepository, JdbcTemplate jdbc, Clock clock) {
        this.repo = repo;
        this.hoaDonRepository = hoaDonRepository;
        this.chiTietRepository = chiTietRepository;
        this.jdbc = jdbc;
        this.clock = clock;
    }

    @Transactional
    public synchronized HoaDonDienTuDto lap(int idHoaDon, LapHoaDonDienTuRequest req, String nguoiTao) {
        HoaDon h = hoaDonRepository.findById(idHoaDon)
                .orElseThrow(() -> new IllegalArgumentException("Hóa đơn không tồn tại."));
        if (!Integer.valueOf(HOAN_THANH).equals(h.getTrangThai())) {
            throw new IllegalStateException("Chỉ hóa đơn Hoàn thành mới xuất được hóa đơn điện tử.");
        }
        if (repo.findByIdHoaDon(idHoaDon).isPresent()) {
            throw new IllegalStateException("Hóa đơn " + h.getMaHoaDon() + " đã có hóa đơn điện tử.");
        }
        LapHoaDonDienTuRequest r = kiemTra(req);
        Instant now = Instant.now(clock);
        BigDecimal tong = nz(h.getTongTienPhaiTra());
        BigDecimal[] tach = tachThue(tong, thueSuat);

        HoaDonDienTu e = new HoaDonDienTu();
        e.setIdHoaDon(idHoaDon);
        e.setKyHieu(kyHieu(now));
        e.setSoHoaDon(repo.soLonNhat(e.getKyHieu()) + 1);
        e.setMaTraCuu(maTraCuuMoi());
        e.setTenDonVi(r.tenDonVi());
        e.setMaSoThue(r.maSoThue());
        e.setDiaChi(r.diaChi());
        e.setEmail(r.email());
        e.setTienTruocThue(tach[0]);
        e.setThueSuat(thueSuat);
        e.setTienThue(tach[1]);
        e.setTongThanhToan(tong);
        e.setTrangThaiEmail(HoaDonDienTu.EMAIL_CHUA_GUI);
        e.setNgayLap(now);
        e.setNguoiTao(nguoiTao == null ? null : nguoiTao.length() > 50 ? nguoiTao.substring(0, 50) : nguoiTao);
        return toDto(repo.save(e), h);
    }

    @Transactional(readOnly = true)
    public Optional<HoaDonDienTuDto> theoHoaDon(int idHoaDon) {
        return repo.findByIdHoaDon(idHoaDon).map(e -> toDto(e, hoaDonRepository.findById(idHoaDon).orElse(null)));
    }

    /** Trang tra cứu công khai: chỉ cần mã tra cứu. */
    @Transactional(readOnly = true)
    public HoaDonDienTuDto traCuu(String maTraCuu) {
        String ma = maTraCuu == null ? "" : maTraCuu.trim().toUpperCase();
        HoaDonDienTu e = repo.findByMaTraCuu(ma)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy hóa đơn điện tử với mã tra cứu " + ma + "."));
        return toDto(e, hoaDonRepository.findById(e.getIdHoaDon()).orElse(null));
    }

    private HoaDonDienTuDto toDto(HoaDonDienTu e, HoaDon h) {
        List<HoaDonDienTuDto.Dong> dong = new ArrayList<>();
        int stt = 1;
        for (HoaDonChiTiet c : chiTietRepository.findByHoaDon(e.getIdHoaDon())) {
            dong.add(new HoaDonDienTuDto.Dong(stt++, c.getTenSanPham(), c.getSku(), "Đôi",
                    c.getSoLuong() == null ? 0 : c.getSoLuong(), nz(c.getDonGia()), nz(c.getThanhTien())));
        }
        BigDecimal hoan = jdbc.queryForObject("SELECT ISNULL(SUM(so_tien_hoan), 0) FROM phieu_tra_hang "
                + "WHERE id_hoa_don = ? AND loai_phieu = 0 AND trang_thai = 4 AND trang_thai_xoa = 0", BigDecimal.class, e.getIdHoaDon());
        Integer soPhieuTra = jdbc.queryForObject("SELECT COUNT(*) FROM phieu_tra_hang "
                + "WHERE id_hoa_don = ? AND loai_phieu = 0 AND trang_thai = 4 AND trang_thai_xoa = 0", Integer.class, e.getIdHoaDon());
        int tt = h == null || h.getTrangThai() == null ? HOAN_THANH : h.getTrangThai();
        BigDecimal tongGoc = h == null ? null : h.getTongTienPhaiTra();
        return new HoaDonDienTuDto(true, e.getMaTraCuu(), e.getKyHieu(), e.getSoHoaDon(), e.getNgayLap().toString(),
                h == null ? null : h.getMaHoaDon(), NGUOI_BAN, e.getTenDonVi(), e.getMaSoThue(), e.getDiaChi(), e.getEmail(),
                trangThaiEmail(e.getTrangThaiEmail()), dong,
                h == null ? null : nz(h.getTongTienBanDau()), h == null ? null : nz(h.getTienGiamGia()),
                h == null ? null : nz(h.getPhiShip()),
                e.getTienTruocThue(), e.getThueSuat(), e.getTienThue(), e.getTongThanhToan(),
                trangThai(tt, nz(hoan), soPhieuTra == null ? 0 : soPhieuTra), nz(hoan),
                tongGoc != null && tongGoc.compareTo(e.getTongThanhToan()) == 0);
    }

    /** [tiền trước thuế, tiền thuế] từ tổng đã gồm thuế; tiền thuế làm tròn đồng. */
    public static BigDecimal[] tachThue(BigDecimal tong, int thueSuat) {
        BigDecimal t = nz(tong);
        BigDecimal thue = t.multiply(BigDecimal.valueOf(thueSuat))
                .divide(BigDecimal.valueOf(100L + thueSuat), 0, RoundingMode.HALF_UP);
        return new BigDecimal[]{t.subtract(thue), thue};
    }

    /** Trạng thái hiển thị: hóa đơn gốc bị trả cả đơn (→ Đã hủy) hoặc có phiếu trả hàng hoàn tất. */
    public static String trangThai(int trangThaiHoaDon, BigDecimal tienHoan, int soPhieuTra) {
        if (trangThaiHoaDon == DA_HUY) return "Hóa đơn gốc đã trả hàng toàn bộ — hóa đơn điện tử không còn giá trị thanh toán";
        if (soPhieuTra > 0) {
            return "Đã trả hàng một phần" + (nz(tienHoan).signum() > 0 ? " — đã hoàn " + vnd(tienHoan) : "");
        }
        return "Hợp lệ";
    }

    static LapHoaDonDienTuRequest kiemTra(LapHoaDonDienTuRequest req) {
        if (req == null) throw new IllegalArgumentException("Nhập thông tin người mua.");
        String ten = trim(req.tenDonVi()), mst = trim(req.maSoThue()), dc = trim(req.diaChi()), email = trim(req.email());
        if (ten.isEmpty() || ten.length() > 200) throw new IllegalArgumentException("Nhập tên đơn vị (tối đa 200 ký tự).");
        if (!MST.matcher(mst).matches()) throw new IllegalArgumentException("Mã số thuế gồm 10 chữ số, hoặc 10 chữ số - 3 chữ số (chi nhánh).");
        if (dc.isEmpty() || dc.length() > 255) throw new IllegalArgumentException("Nhập địa chỉ đơn vị (tối đa 255 ký tự).");
        if (email.length() > 100 || !EMAIL.matcher(email).matches()) throw new IllegalArgumentException("Email nhận hóa đơn không hợp lệ.");
        return new LapHoaDonDienTuRequest(ten, mst, dc, email);
    }

    private static String trangThaiEmail(Integer tt) {
        if (tt != null && tt == HoaDonDienTu.EMAIL_DA_GUI) return "Đã gửi";
        if (tt != null && tt == HoaDonDienTu.EMAIL_LOI) return "Gửi lỗi";
        return "Chưa gửi — chờ dịch vụ email (UC-AD-45)";
    }

    /** Ký hiệu mô phỏng theo mẫu 1C{yy}TBS: 1 = HĐ GTGT, C = có mã, yy = năm lập. */
    private static String kyHieu(Instant ngayLap) {
        return "1C" + String.valueOf(ngayLap.atZone(PhiShipService.VN).getYear()).substring(2) + "TBS";
    }

    private String maTraCuuMoi() {
        String ma;
        do {
            StringBuilder b = new StringBuilder(10);
            for (int i = 0; i < 10; i++) b.append(KY_TU.charAt(RND.nextInt(KY_TU.length())));
            ma = b.toString();
        } while (repo.existsByMaTraCuu(ma));
        return ma;
    }

    private static String vnd(BigDecimal v) {
        return String.format(java.util.Locale.ROOT, "%,d", v.setScale(0, RoundingMode.HALF_UP).longValue()).replace(',', '.') + " ₫";
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
