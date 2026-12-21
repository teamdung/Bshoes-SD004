package com.vn.test.bshoes.service;

import com.vn.test.bshoes.entity.HoaDon;
import com.vn.test.bshoes.entity.ThanhToanHoaDon;
import com.vn.test.bshoes.repository.ThanhToanHoaDonRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * UC-AD-49: thanh toán online qua VNPay (sandbox). Khóa bí mật đọc từ biến môi trường
 * {@code VNPAY_TMN_CODE} / {@code VNPAY_HASH_SECRET}, không nằm trong repo.
 *
 * <ul>
 *   <li>{@link #taoUrlThanhToan}: link sang cổng VNPay cho một dòng thanh_toan_hoa_don đang Chờ.</li>
 *   <li>{@link #xuLyKetQua}: IPN (VNPay gọi server) và trang quay về đều đi qua đây — kiểm chữ ký,
 *       khớp số tiền, rồi dùng lại {@code HoaDonService.xacNhanThanhToan}. Gọi lại nhiều lần không
 *       cộng tiền lần nữa (dòng đã Thành công thì trả "đã xác nhận").</li>
 *   <li>#282: máy chưa có khóa VNPay thì không báo lỗi mà chạy <b>cổng giả lập</b>: link sang trang
 *       /thanh-toan/vnpay-gia-lap của chính web, ký bằng khóa tạm sinh lúc khởi động; khách bấm Thanh toán / Hủy
 *       thì {@link #giaLapKetThuc} ký kết quả như VNPay rồi quay về trang kết quả — xác nhận đơn đi đúng đường thật.</li>
 * </ul>
 */
@Service
public class VnPayService {

    private static final Logger log = LoggerFactory.getLogger(VnPayService.class);
    public static final String MA_PHUONG_THUC = "VNPAY";
    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final ThanhToanHoaDonRepository thanhToanRepo;
    private final HoaDonService hoaDonService;
    private final Clock clock;
    private final String tmnCode;
    private final String hashSecret;
    private final String payUrl;
    private final String returnUrl;
    /** #282: cổng giả lập khi chưa có khóa thật — mã cửa hàng, khóa ký tạm (mỗi lần khởi động), trang cổng. */
    static final String MA_GIA_LAP = "BSHOESGL";
    private String khoaGiaLap = HexFormat.of().formatHex(ngauNhien(32));

    /** Chỉ cho test: 2 service dùng chung khóa giả lập (VD: kiểm link quá hạn bằng đồng hồ khác). */
    void dungKhoaGiaLapCua(VnPayService khac) {
        this.khoaGiaLap = khac.khoaGiaLap;
    }
    private String giaLapUrl = "http://localhost:5173/thanh-toan/vnpay-gia-lap";

    public VnPayService(ThanhToanHoaDonRepository thanhToanRepo, HoaDonService hoaDonService, Clock clock,
                        @Value("${bshoes.vnpay.tmn-code:${VNPAY_TMN_CODE:}}") String tmnCode,
                        @Value("${bshoes.vnpay.hash-secret:${VNPAY_HASH_SECRET:}}") String hashSecret,
                        @Value("${bshoes.vnpay.pay-url:https://sandbox.vnpaytest.vn/paymentv2/vpcpay.html}") String payUrl,
                        @Value("${bshoes.vnpay.return-url:http://localhost:5173/thanh-toan/vnpay}") String returnUrl) {
        this(thanhToanRepo, hoaDonService, clock, tmnCode, hashSecret, payUrl, returnUrl, 10);
    }

    /** #175: link VNPay hết hạn cùng lúc với hạn thanh toán của đơn (bshoes.don.han-chuyen-khoan-phut). */
    private long hanPhut = 10;

    @org.springframework.beans.factory.annotation.Autowired
    public VnPayService(ThanhToanHoaDonRepository thanhToanRepo, HoaDonService hoaDonService, Clock clock,
                        @Value("${bshoes.vnpay.tmn-code:${VNPAY_TMN_CODE:}}") String tmnCode,
                        @Value("${bshoes.vnpay.hash-secret:${VNPAY_HASH_SECRET:}}") String hashSecret,
                        @Value("${bshoes.vnpay.pay-url:https://sandbox.vnpaytest.vn/paymentv2/vpcpay.html}") String payUrl,
                        @Value("${bshoes.vnpay.return-url:http://localhost:5173/thanh-toan/vnpay}") String returnUrl,
                        @Value("${bshoes.don.han-chuyen-khoan-phut:10}") long hanPhut,
                        @Value("${bshoes.vnpay.gia-lap-url:http://localhost:5173/thanh-toan/vnpay-gia-lap}") String giaLapUrl) {
        this(thanhToanRepo, hoaDonService, clock, tmnCode, hashSecret, payUrl, returnUrl, hanPhut);
        this.giaLapUrl = giaLapUrl;
    }

    VnPayService(ThanhToanHoaDonRepository thanhToanRepo, HoaDonService hoaDonService, Clock clock,
                 String tmnCode, String hashSecret, String payUrl, String returnUrl, long hanPhut) {
        this.hanPhut = hanPhut;
        this.thanhToanRepo = thanhToanRepo;
        this.hoaDonService = hoaDonService;
        this.clock = clock;
        this.tmnCode = tmnCode;
        this.hashSecret = hashSecret;
        this.payUrl = payUrl;
        this.returnUrl = returnUrl;
    }

    public boolean daCauHinh() {
        return !tmnCode.isBlank() && !hashSecret.isBlank();
    }

    /** #282: chưa có khóa thật → chạy cổng giả lập. */
    public boolean dangGiaLap() {
        return !daCauHinh();
    }

    private String khoa() {
        return daCauHinh() ? hashSecret : khoaGiaLap;
    }

    private String maCuaHang() {
        return daCauHinh() ? tmnCode : MA_GIA_LAP;
    }

    private static byte[] ngauNhien(int n) {
        byte[] b = new byte[n];
        new SecureRandom().nextBytes(b);
        return b;
    }

    // ------------------------------------------------------------------ ký / kiểm chữ ký

    /** Chuỗi ký theo tài liệu VNPay: tham số vnp_* sắp theo tên, giá trị URL-encode, nối bằng &. */
    static String chuoiKy(Map<String, String> params) {
        return new TreeMap<>(params).entrySet().stream()
                .filter(e -> e.getValue() != null && !e.getValue().isEmpty())
                .filter(e -> !e.getKey().equals("vnp_SecureHash") && !e.getKey().equals("vnp_SecureHashType"))
                .map(e -> e.getKey() + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.US_ASCII))
                .collect(Collectors.joining("&"));
    }

    static String hmacSha512(String key, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(raw.length * 2);
            for (byte b : raw) sb.append(String.format("%02x", b & 0xff));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Không ký được dữ liệu VNPay", e);
        }
    }

    public boolean dungChuKy(Map<String, String> params) {
        String ky = params.get("vnp_SecureHash");
        return ky != null && hmacSha512(khoa(), chuoiKy(params)).equalsIgnoreCase(ky);
    }

    // ------------------------------------------------------------------ tạo link

    /** Link sang cổng VNPay cho dòng thanh toán VNPay đang Chờ của đơn. */
    @Transactional(readOnly = true)
    public String taoUrlThanhToan(int idHoaDon, String ipKhach) {
        ThanhToanHoaDon t = thanhToanRepo.findByHoaDon(idHoaDon).stream()
                .filter(x -> Integer.valueOf(ThanhToanHoaDon.CHO_THANH_TOAN).equals(x.getTrangThai())
                        && x.getIdPhuongThucThanhToan() != null && MA_PHUONG_THUC.equals(x.getIdPhuongThucThanhToan().getMaPhuongThuc()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Đơn không có khoản VNPay nào đang chờ thanh toán."));
        HoaDon h = t.getIdHoaDon();
        // #212: chưa trừ kho lúc đặt — kho vừa hết thì không mở VNPay
        String het = hoaDonService.thieuHangDeThanhToan(h.getId());
        if (het != null) throw new IllegalStateException(het);
        ZonedDateTime bayGio = ZonedDateTime.now(clock.withZone(VN));
        Map<String, String> p = new LinkedHashMap<>();
        p.put("vnp_Version", "2.1.0");
        p.put("vnp_Command", "pay");
        p.put("vnp_TmnCode", maCuaHang());
        p.put("vnp_Amount", t.getSoTien().multiply(BigDecimal.valueOf(100)).toBigInteger().toString());
        p.put("vnp_CurrCode", "VND");
        // Mỗi lần thanh toán (kể cả thanh toán lại) một mã giao dịch riêng: <idThanhToan>-<giây>.
        p.put("vnp_TxnRef", t.getId() + "-" + bayGio.toEpochSecond());
        p.put("vnp_OrderInfo", "Thanh toan don " + h.getMaHoaDon());
        p.put("vnp_OrderType", "other");
        p.put("vnp_Locale", "vn");
        p.put("vnp_ReturnUrl", returnUrl);
        p.put("vnp_IpAddr", ipKhach == null || ipKhach.isBlank() ? "127.0.0.1" : ipKhach);
        p.put("vnp_CreateDate", bayGio.format(NGAY));
        p.put("vnp_ExpireDate", bayGio.plusMinutes(hanPhut).format(NGAY));
        return (daCauHinh() ? payUrl : giaLapUrl) + "?" + kyThamSo(p);
    }

    private String kyThamSo(Map<String, String> p) {
        String chuoi = chuoiKy(p);
        return chuoi + "&vnp_SecureHash=" + hmacSha512(khoa(), chuoi);
    }

    // ------------------------------------------------------------------ #282 cổng giả lập

    private static final Set<String> THAM_SO_TRA_VE = Set.of("vnp_TmnCode", "vnp_TxnRef", "vnp_Amount", "vnp_OrderInfo");

    /**
     * Khách bấm Thanh toán ({@code thanhToan = true}) hoặc Hủy trên trang cổng giả lập: kiểm chữ ký và hạn của link
     * cửa hàng đã tạo, rồi trả link quay về /thanh-toan/vnpay kèm kết quả đã ký — giống VNPay thật chuyển khách về.
     */
    public String giaLapKetThuc(Map<String, String> thamSoCong, boolean thanhToan) {
        if (!dangGiaLap()) throw new IllegalStateException("Cửa hàng đang dùng cổng VNPay thật, không dùng trang giả lập.");
        if (!dungChuKy(thamSoCong)) throw new IllegalStateException("Link thanh toán không hợp lệ hoặc đã cũ, vui lòng quay lại đơn hàng và thanh toán lại.");
        ZonedDateTime bayGio = ZonedDateTime.now(clock.withZone(VN));
        String het = thamSoCong.get("vnp_ExpireDate");
        if (thanhToan && het != null && bayGio.format(NGAY).compareTo(het) > 0) {
            throw new IllegalStateException("Giao dịch đã quá thời gian chờ thanh toán.");
        }
        Map<String, String> p = new LinkedHashMap<>();
        THAM_SO_TRA_VE.forEach(k -> p.put(k, thamSoCong.get(k)));
        p.put("vnp_BankCode", "NCB");
        p.put("vnp_CardType", "ATM");
        p.put("vnp_PayDate", bayGio.format(NGAY));
        p.put("vnp_ResponseCode", thanhToan ? "00" : "24");          // 24 = khách hủy giao dịch
        p.put("vnp_TransactionStatus", thanhToan ? "00" : "02");
        p.put("vnp_TransactionNo", thanhToan ? String.valueOf(10_000_000 + new SecureRandom().nextInt(90_000_000)) : "0");
        return returnUrl + "?" + kyThamSo(p);
    }

    // ------------------------------------------------------------------ kết quả (IPN / quay về)

    /** Kết quả xử lý: RspCode / Message theo chuẩn VNPay + thông tin đơn cho trang quay về. */
    public record KetQua(String rspCode, String message, boolean daThanhToan, String maDon, Integer idHoaDon) {
        public Map<String, String> choVnPay() {
            return Map.of("RspCode", rspCode, "Message", message);
        }
    }

    @Transactional
    public KetQua xuLyKetQua(Map<String, String> params) {
        if (!dungChuKy(params)) {
            log.warn("VNPay: sai chữ ký, bỏ qua (TxnRef {})", params.get("vnp_TxnRef"));
            return new KetQua("97", "Invalid Checksum", false, null, null);
        }
        Integer idTT = idThanhToan(params.get("vnp_TxnRef"));
        ThanhToanHoaDon t = idTT == null ? null : thanhToanRepo.findById(idTT).orElse(null);
        if (t == null || t.getIdPhuongThucThanhToan() == null || !MA_PHUONG_THUC.equals(t.getIdPhuongThucThanhToan().getMaPhuongThuc())) {
            return new KetQua("01", "Order not found", false, null, null);
        }
        HoaDon h = t.getIdHoaDon();
        BigDecimal soTien = soTien(params.get("vnp_Amount"));
        if (soTien == null || soTien.compareTo(t.getSoTien()) != 0) {
            return new KetQua("04", "Invalid amount", false, h.getMaHoaDon(), h.getId());
        }
        if (Integer.valueOf(ThanhToanHoaDon.THANH_CONG).equals(t.getTrangThai())) {
            // IPN gọi lại / người dùng tải lại trang quay về: không cộng tiền lần nữa.
            return new KetQua("02", "Order already confirmed", true, h.getMaHoaDon(), h.getId());
        }
        if (!Integer.valueOf(ThanhToanHoaDon.CHO_THANH_TOAN).equals(t.getTrangThai())) {
            return new KetQua("02", "Order already confirmed", false, h.getMaHoaDon(), h.getId());
        }
        boolean thanhCong = "00".equals(params.get("vnp_ResponseCode")) && "00".equals(params.get("vnp_TransactionStatus"));
        if (!thanhCong) {
            // Thất bại / khách hủy: đơn vẫn Chờ, khách thanh toán lại hoặc đổi sang COD.
            log.info("VNPay: đơn {} thanh toán không thành công (mã {})", h.getMaHoaDon(), params.get("vnp_ResponseCode"));
            return new KetQua("00", "Confirm Success", false, h.getMaHoaDon(), h.getId());
        }
        hoaDonService.xacNhanThanhToan(t.getId(), "VNPAY-" + params.get("vnp_TransactionNo"), null);
        log.info("VNPay: đơn {} đã thanh toán {} (GD {})", h.getMaHoaDon(), soTien, params.get("vnp_TransactionNo"));
        return new KetQua("00", "Confirm Success", true, h.getMaHoaDon(), h.getId());
    }

    private static Integer idThanhToan(String txnRef) {
        if (txnRef == null) return null;
        try {
            return Integer.valueOf(txnRef.split("-", 2)[0]);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static BigDecimal soTien(String vnpAmount) {
        try {
            return new BigDecimal(vnpAmount).movePointLeft(2);
        } catch (Exception e) {
            return null;
        }
    }
}
