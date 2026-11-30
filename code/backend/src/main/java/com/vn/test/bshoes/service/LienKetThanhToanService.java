package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.HoaDonDto;
import com.vn.test.bshoes.entity.HoaDon;
import com.vn.test.bshoes.entity.ThanhToanHoaDon;
import com.vn.test.bshoes.repository.HoaDonRepository;
import com.vn.test.bshoes.repository.ThanhToanHoaDonRepository;
import org.springframework.context.annotation.Lazy;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.text.Normalizer;
import java.time.Duration;
import java.time.Instant;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * #215: ngân hàng / thẻ khách liên kết để thanh toán đơn online — MÔ PHỎNG (đồ án), không trừ tiền thật.
 * Chỉ lưu thông tin hiển thị (ngân hàng / loại thẻ, chủ tài khoản, 4 số cuối, hạn thẻ); số đầy đủ và CVV chỉ dùng để
 * kiểm tra hợp lệ rồi bỏ. Thanh toán: đơn có khoản CARD đang chờ → gửi OTP (mô phỏng: trả mã về cho giao diện hiện)
 * → nhập đúng → ghi nhận tiền qua {@link HoaDonService#xacNhanThanhToan} (trừ kho như #212).
 */
@Service
public class LienKetThanhToanService {

    public static final String MA_PHUONG_THUC = "CARD";
    public static final int TOI_DA = 10;
    static final Duration OTP_TTL = Duration.ofMinutes(5);
    static final int OTP_SAI_TOI_DA = 5;

    /** Ngân hàng nội địa hỗ trợ liên kết (mô phỏng). */
    public static final Map<String, String> NGAN_HANG = new LinkedHashMap<>();
    static {
        NGAN_HANG.put("VCB", "Vietcombank");
        NGAN_HANG.put("TCB", "Techcombank");
        NGAN_HANG.put("MB", "MB Bank");
        NGAN_HANG.put("BIDV", "BIDV");
        NGAN_HANG.put("VTB", "VietinBank");
        NGAN_HANG.put("AGR", "Agribank");
        NGAN_HANG.put("ACB", "ACB");
        NGAN_HANG.put("VPB", "VPBank");
        NGAN_HANG.put("TPB", "TPBank");
        NGAN_HANG.put("STB", "Sacombank");
        NGAN_HANG.put("SHB", "SHB");
        NGAN_HANG.put("HDB", "HDBank");
    }
    static final Map<String, String> THE = Map.of("VISA", "Visa", "MASTERCARD", "Mastercard", "JCB", "JCB");

    public record LienKet(int id, String loai, String maNganHang, String tenNganHang, String chuTaiKhoan, String soCuoi,
                          String hetHan, boolean macDinh) {
    }

    /** Dữ liệu khách nhập khi thêm (số đầy đủ / CVV không lưu). */
    public record ThemRequest(String loai, String maNganHang, String soTaiKhoan, String chuTaiKhoan, String hetHan, String cvv,
                              Boolean macDinh) {
    }

    public record Otp(String otpMoPhong, String moTa, long soTien, String hetHan) {
    }

    record OtpCho(int idThanhToan, String ma, Instant hetHan, AtomicInteger sai) {
    }

    private static final RowMapper<LienKet> MAP = (rs, i) -> new LienKet(rs.getInt("id_lien_ket"), rs.getString("loai"),
            rs.getString("ma_ngan_hang"), rs.getString("ten_ngan_hang"), rs.getString("chu_tai_khoan"), rs.getString("so_cuoi"),
            rs.getString("het_han"), rs.getBoolean("mac_dinh"));

    private final JdbcTemplate jdbc;
    private final HoaDonService hoaDon;
    private final HoaDonRepository hoaDonRepository;
    private final ThanhToanHoaDonRepository thanhToanRepository;
    private final Map<Integer, OtpCho> otp = new ConcurrentHashMap<>();   // idHoaDon → OTP đang chờ
    private final SecureRandom random = new SecureRandom();

    public LienKetThanhToanService(JdbcTemplate jdbc, @Lazy HoaDonService hoaDon, HoaDonRepository hoaDonRepository,
                                   ThanhToanHoaDonRepository thanhToanRepository) {
        this.jdbc = jdbc;
        this.hoaDon = hoaDon;
        this.hoaDonRepository = hoaDonRepository;
        this.thanhToanRepository = thanhToanRepository;
    }

    // ------------------------------------------------------------------ quản lý

    public List<LienKet> danhSach(int idKhachHang) {
        return jdbc.query("SELECT * FROM phuong_thuc_lien_ket WHERE id_khach_hang = ? AND trang_thai_xoa = 0 "
                + "ORDER BY mac_dinh DESC, id_lien_ket DESC", MAP, idKhachHang);
    }

    public LienKet lay(int idKhachHang, int id) {
        List<LienKet> l = jdbc.query("SELECT * FROM phuong_thuc_lien_ket WHERE id_lien_ket = ? AND id_khach_hang = ? AND trang_thai_xoa = 0",
                MAP, id, idKhachHang);
        if (l.isEmpty()) throw new IllegalArgumentException("Không tìm thấy ngân hàng / thẻ đã liên kết.");
        return l.get(0);
    }

    static String chiSo(String s) {
        return s == null ? "" : s.replaceAll("[\\s-]", "");
    }

    /** Thuật toán Luhn (số thẻ hợp lệ). */
    static boolean luhn(String so) {
        int tong = 0;
        boolean gap = false;
        for (int i = so.length() - 1; i >= 0; i--) {
            int d = so.charAt(i) - '0';
            if (gap) { d *= 2; if (d > 9) d -= 9; }
            tong += d;
            gap = !gap;
        }
        return tong % 10 == 0;
    }

    /** Loại thẻ theo đầu số: 4 Visa; 51–55, 2221–2720 Mastercard; 3528–3589 JCB. */
    static String loaiThe(String so) {
        if (so.startsWith("4")) return "VISA";
        if (so.length() >= 2) {
            int d2 = Integer.parseInt(so.substring(0, 2));
            if (d2 >= 51 && d2 <= 55) return "MASTERCARD";
        }
        if (so.length() >= 4) {
            int d4 = Integer.parseInt(so.substring(0, 4));
            if (d4 >= 2221 && d4 <= 2720) return "MASTERCARD";
            if (d4 >= 3528 && d4 <= 3589) return "JCB";
        }
        return null;
    }

    /** Tên chủ tài khoản: chữ in hoa không dấu như in trên thẻ. */
    static String tenIn(String ten) {
        String t = Normalizer.normalize(ten == null ? "" : ten.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .replace('đ', 'd').replace('Đ', 'D').toUpperCase().replaceAll("\\s+", " ");
        if (t.isEmpty()) throw new IllegalArgumentException("Nhập tên chủ tài khoản / chủ thẻ.");
        if (!t.matches("[A-Z ]{2,50}")) throw new IllegalArgumentException("Tên chủ tài khoản chỉ gồm chữ cái (tối đa 50 ký tự).");
        return t;
    }

    @Transactional
    public LienKet them(int idKhachHang, ThemRequest r, YearMonth thangNay) {
        if (r == null) throw new IllegalArgumentException("Thiếu thông tin.");
        Integer dem = jdbc.queryForObject("SELECT COUNT(*) FROM phuong_thuc_lien_ket WHERE id_khach_hang = ? AND trang_thai_xoa = 0",
                Integer.class, idKhachHang);
        if (dem != null && dem >= TOI_DA) throw new IllegalStateException("Mỗi tài khoản liên kết tối đa " + TOI_DA + " ngân hàng / thẻ.");
        String so = chiSo(r.soTaiKhoan());
        String chu = tenIn(r.chuTaiKhoan());
        String loai, ma, ten, hetHan = null;
        if ("NGAN_HANG".equals(r.loai())) {
            loai = "NGAN_HANG";
            ma = r.maNganHang() == null ? "" : r.maNganHang().trim().toUpperCase();
            ten = NGAN_HANG.get(ma);
            if (ten == null) throw new IllegalArgumentException("Chọn ngân hàng.");
            if (!so.matches("\\d{8,19}")) throw new IllegalArgumentException("Số tài khoản / số thẻ ATM gồm 8–19 chữ số.");
        } else if ("THE".equals(r.loai())) {
            loai = "THE";
            if (!so.matches("\\d{13,19}") || !luhn(so)) throw new IllegalArgumentException("Số thẻ không hợp lệ.");
            ma = loaiThe(so);
            if (ma == null) throw new IllegalArgumentException("Chỉ nhận thẻ Visa, Mastercard hoặc JCB.");
            ten = THE.get(ma);
            String hh = r.hetHan() == null ? "" : r.hetHan().trim();
            if (!hh.matches("(0[1-9]|1[0-2])/\\d{2}")) throw new IllegalArgumentException("Ngày hết hạn dạng MM/YY.");
            YearMonth ym = YearMonth.of(2000 + Integer.parseInt(hh.substring(3)), Integer.parseInt(hh.substring(0, 2)));
            if (ym.isBefore(thangNay)) throw new IllegalArgumentException("Thẻ đã hết hạn.");
            hetHan = hh;
            if (r.cvv() == null || !r.cvv().trim().matches("\\d{3,4}")) throw new IllegalArgumentException("Mã CVV gồm 3–4 chữ số.");
        } else {
            throw new IllegalArgumentException("Chọn loại: ngân hàng hoặc thẻ.");
        }
        String soCuoi = so.substring(so.length() - 4);
        Integer trung = jdbc.queryForObject("SELECT COUNT(*) FROM phuong_thuc_lien_ket WHERE id_khach_hang = ? AND trang_thai_xoa = 0 "
                + "AND loai = ? AND ma_ngan_hang = ? AND so_cuoi = ?", Integer.class, idKhachHang, loai, ma, soCuoi);
        if (trung != null && trung > 0) throw new IllegalStateException(ten + " •••• " + soCuoi + " đã được liên kết.");
        boolean macDinh = Boolean.TRUE.equals(r.macDinh()) || dem == null || dem == 0;
        if (macDinh) jdbc.update("UPDATE phuong_thuc_lien_ket SET mac_dinh = 0 WHERE id_khach_hang = ?", idKhachHang);
        jdbc.update("INSERT INTO phuong_thuc_lien_ket (id_khach_hang, loai, ma_ngan_hang, ten_ngan_hang, chu_tai_khoan, so_cuoi, het_han, mac_dinh) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)", idKhachHang, loai, ma, ten, chu, soCuoi, hetHan, macDinh);
        Integer id = jdbc.queryForObject("SELECT MAX(id_lien_ket) FROM phuong_thuc_lien_ket WHERE id_khach_hang = ?", Integer.class, idKhachHang);
        return lay(idKhachHang, id);
    }

    public LienKet them(int idKhachHang, ThemRequest r) {
        return them(idKhachHang, r, YearMonth.now());
    }

    @Transactional
    public void xoa(int idKhachHang, int id) {
        LienKet lk = lay(idKhachHang, id);
        jdbc.update("UPDATE phuong_thuc_lien_ket SET trang_thai_xoa = 1, mac_dinh = 0 WHERE id_lien_ket = ?", id);
        if (lk.macDinh()) {   // còn cái khác thì cái mới nhất làm mặc định
            jdbc.update("UPDATE phuong_thuc_lien_ket SET mac_dinh = 1 WHERE id_lien_ket = (SELECT MAX(id_lien_ket) FROM phuong_thuc_lien_ket "
                    + "WHERE id_khach_hang = ? AND trang_thai_xoa = 0)", idKhachHang);
        }
    }

    @Transactional
    public LienKet datMacDinh(int idKhachHang, int id) {
        lay(idKhachHang, id);
        jdbc.update("UPDATE phuong_thuc_lien_ket SET mac_dinh = CASE WHEN id_lien_ket = ? THEN 1 ELSE 0 END WHERE id_khach_hang = ?", id, idKhachHang);
        return lay(idKhachHang, id);
    }

    public static String moTa(LienKet lk) {
        return lk.tenNganHang() + " •••• " + lk.soCuoi();
    }

    // ------------------------------------------------------------------ thanh toán (OTP mô phỏng)

    /** Khoản CARD đang chờ của đơn — đơn phải của khách này. */
    private ThanhToanHoaDon dongCho(int idKhachHang, int idHoaDon) {
        HoaDon h = hoaDonRepository.findById(idHoaDon).orElse(null);
        if (h == null || h.getIdKhachHang() == null || !h.getIdKhachHang().getId().equals(idKhachHang)) {
            throw new IllegalArgumentException("Không tìm thấy đơn hàng của bạn.");
        }
        return thanhToanRepository.findByHoaDon(idHoaDon).stream()
                .filter(t -> Integer.valueOf(ThanhToanHoaDon.CHO_THANH_TOAN).equals(t.getTrangThai()) && t.getIdPhuongThucThanhToan() != null
                        && MA_PHUONG_THUC.equals(t.getIdPhuongThucThanhToan().getMaPhuongThuc()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Đơn không có khoản thanh toán bằng ngân hàng / thẻ nào đang chờ."));
    }

    /** Gửi OTP (mô phỏng: trả luôn mã để giao diện hiện như tin nhắn ngân hàng). Kho vừa hết thì chặn như #212. */
    public Otp guiOtp(int idKhachHang, int idHoaDon) {
        ThanhToanHoaDon t = dongCho(idKhachHang, idHoaDon);
        String het = hoaDon.thieuHangDeThanhToan(idHoaDon);
        if (het != null) throw new IllegalStateException(het);
        String ma = String.format("%06d", random.nextInt(1_000_000));
        Instant hetHan = Instant.now().plus(OTP_TTL);
        otp.put(idHoaDon, new OtpCho(t.getId(), ma, hetHan, new AtomicInteger()));
        return new Otp(ma, t.getGhiChu(), t.getSoTien().longValue(), hetHan.toString());
    }

    /** Nhập OTP: đúng → ghi nhận thanh toán thành công. */
    @Transactional
    public HoaDonDto xacNhanOtp(int idKhachHang, int idHoaDon, String ma) {
        ThanhToanHoaDon t = dongCho(idKhachHang, idHoaDon);
        OtpCho o = otp.get(idHoaDon);
        if (o == null || o.idThanhToan() != t.getId() || Instant.now().isAfter(o.hetHan())) {
            otp.remove(idHoaDon);
            throw new IllegalArgumentException("Mã OTP đã hết hạn — bấm Gửi lại mã.");
        }
        if (ma == null || !o.ma().equals(ma.trim())) {
            int sai = o.sai().incrementAndGet();
            if (sai >= OTP_SAI_TOI_DA) {
                otp.remove(idHoaDon);
                throw new IllegalArgumentException("Nhập sai OTP quá " + OTP_SAI_TOI_DA + " lần — bấm Gửi lại mã.");
            }
            throw new IllegalArgumentException("Mã OTP không đúng. Còn " + (OTP_SAI_TOI_DA - sai) + " lần thử.");
        }
        otp.remove(idHoaDon);
        String het = hoaDon.thieuHangDeThanhToan(idHoaDon);
        if (het != null) throw new IllegalStateException(het);
        return hoaDon.xacNhanThanhToan(t.getId(), "LK-" + t.getId() + "-" + Instant.now().getEpochSecond(), null);
    }
}
