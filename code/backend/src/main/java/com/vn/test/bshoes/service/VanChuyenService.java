package com.vn.test.bshoes.service;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Báo giá vận chuyển từ hãng bên thứ ba cho đơn giao tạo tại quầy (UC-AD-91) — MÔ PHỎNG.
 *
 * <p>Đồ án chưa có tài khoản / token của hãng (Grab Express, Ahamove còn cần hợp đồng doanh nghiệp),
 * nên giá được tính theo bảng giá công khai gần đúng của từng hãng: tuyến (nội tỉnh / nội miền /
 * liên miền, kho đặt ở Hà Nội), khối lượng (≈ 1 kg / đôi kèm hộp), phí bảo hiểm theo giá trị đơn,
 * phụ phí vùng xa. Grab Express và Ahamove là giao nhanh nội thành: chỉ nhận phường của Hà Nội.
 * Nối API thật thì thay {@link #tinh} bằng lời gọi của từng hãng, giữ nguyên dạng {@link BaoGia}.
 *
 * <p>Server luôn tự tính lại phí khi chốt đơn — không nhận số tiền ship từ trình duyệt.
 */
@Service
public class VanChuyenService {

    /** Mã tỉnh của kho / cửa hàng (Thành phố Hà Nội). */
    public static final int TINH_KHO = 1;
    static final BigDecimal KG_MOI_DOI = new BigDecimal("1.0");
    /** Giá trị đơn từ mức này thì tính phí bảo hiểm 0,5% (GHTK / GHN). */
    static final BigDecimal NGUONG_BAO_HIEM = new BigDecimal("1000000");
    /** Tỉnh miền núi xa (phụ phí vùng xa của hãng chuyển phát). */
    static final Set<Integer> VUNG_XA = Set.of(4, 8, 11, 12, 14, 15, 20);

    public enum Tuyen {
        NOI_TINH("Nội tỉnh"), NOI_MIEN("Nội miền"), LIEN_MIEN("Liên miền");
        public final String ten;
        Tuyen(String ten) { this.ten = ten; }
    }

    /**
     * Một dòng báo giá. {@code phucVu} = false thì {@code lyDo} nói vì sao (vd. ngoài vùng giao nhanh).
     * {@code thoiGian}: mô tả cho thu ngân; {@code ngayGiaoDuKien}: ngày dự kiến giao tới khách.
     */
    public record BaoGia(String ma, String ten, boolean phucVu, String lyDo, BigDecimal phi,
                         String thoiGian, LocalDate ngayGiaoDuKien, String tuyen) {
    }

    private final DonViHanhChinhService dvhc;
    private final Clock clock;

    public VanChuyenService(DonViHanhChinhService dvhc, Clock clock) {
        this.dvhc = dvhc;
        this.clock = clock;
    }

    /** Báo giá mọi hãng cho địa chỉ nhận; hãng phục vụ được đứng trước, rẻ trước. */
    public List<BaoGia> baoGia(Integer maTinh, Integer maPhuong, BigDecimal giaTri, int soDoi) {
        DonViHanhChinhService.Tinh tinh = dvhc.tinh(maTinh);
        if (tinh == null) throw new IllegalArgumentException("Chọn tỉnh / thành phố nhận hàng.");
        DonViHanhChinhService.PhuongXa phuong = dvhc.phuong(maTinh, maPhuong);
        if (phuong == null) throw new IllegalArgumentException("Chọn phường / xã nhận hàng.");
        return tinh(maTinh, phuong.ma(), phuong.ten(), giaTri, Math.max(1, soDoi), LocalDate.now(clock.withZone(PhiShipService.VN)));
    }

    /** Báo giá của đúng hãng đã chọn; hãng không phục vụ / không có → lỗi. */
    public BaoGia chon(String maHang, Integer maTinh, Integer maPhuong, BigDecimal giaTri, int soDoi) {
        BaoGia bg = baoGia(maTinh, maPhuong, giaTri, soDoi).stream()
                .filter(b -> b.ma().equalsIgnoreCase(maHang == null ? "" : maHang.trim()))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Hãng vận chuyển không hợp lệ: " + maHang));
        if (!bg.phucVu()) throw new IllegalStateException(bg.ten() + " không giao được tới địa chỉ này — " + bg.lyDo());
        return bg;
    }

    // ------------------------------------------------------------------ công thức (hàm thuần, test được)

    static Tuyen tuyen(int maTinh) {
        if (maTinh == TINH_KHO) return Tuyen.NOI_TINH;
        return mien(maTinh) == mien(TINH_KHO) ? Tuyen.NOI_MIEN : Tuyen.LIEN_MIEN;
    }

    /** 0 = Bắc, 1 = Trung, 2 = Nam — theo mã tỉnh 2025 (Bắc đến Ninh Bình, Trung từ Thanh Hóa đến Lâm Đồng). */
    static int mien(int maTinh) {
        return maTinh <= 37 ? 0 : maTinh <= 68 ? 1 : 2;
    }

    static List<BaoGia> tinh(int maTinh, int maPhuong, String tenPhuong, BigDecimal giaTri, int soDoi, LocalDate homNay) {
        Tuyen t = tuyen(maTinh);
        BigDecimal kg = KG_MOI_DOI.multiply(BigDecimal.valueOf(soDoi));
        BigDecimal baoHiem = giaTri != null && giaTri.compareTo(NGUONG_BAO_HIEM) >= 0
                ? giaTri.multiply(new BigDecimal("0.005")) : BigDecimal.ZERO;
        int vungXa = VUNG_XA.contains(maTinh) ? 5000 : 0;
        // kg vượt 1 kg đầu, làm tròn lên từng 0,5 kg
        BigDecimal vuot = kg.subtract(BigDecimal.ONE).max(BigDecimal.ZERO).multiply(BigDecimal.valueOf(2)).setScale(0, RoundingMode.CEILING);

        List<BaoGia> ds = new ArrayList<>();
        // GHTK: rẻ, liên miền 3–5 ngày
        int[] ghtk = switch (t) { case NOI_TINH -> new int[]{22000, 2500, 1}; case NOI_MIEN -> new int[]{30000, 5000, 2}; default -> new int[]{35000, 5000, 4}; };
        ds.add(chuyenPhat("GHTK", "Giao Hàng Tiết Kiệm", t, ghtk, vuot, baoHiem, vungXa, homNay));
        // GHN: nhỉnh hơn, liên miền nhanh hơn
        int[] ghn = switch (t) { case NOI_TINH -> new int[]{25000, 3000, 1}; case NOI_MIEN -> new int[]{32000, 5000, 2}; default -> new int[]{38000, 5000, 3}; };
        ds.add(chuyenPhat("GHN", "Giao Hàng Nhanh", t, ghn, vuot, baoHiem, vungXa, homNay));
        // Giao nhanh nội thành: chỉ phường (không phải xã) của Hà Nội; quãng đường mô phỏng theo mã phường
        boolean noiThanh = maTinh == TINH_KHO && tenPhuong != null && tenPhuong.startsWith("Phường");
        int km = 2 + Math.floorMod(maPhuong, 14);
        String lyDoNgoai = maTinh != TINH_KHO ? "chỉ giao nội thành Hà Nội" : "chỉ giao các phường nội thành, không giao tới xã";
        ds.add(noiThanh
                ? new BaoGia("GRAB", "Grab Express", true, null, lamTron(16000 + 5000L * Math.max(0, km - 2)),
                        "Trong 1–2 giờ (≈ " + km + " km)", homNay, "Giao nhanh nội thành")
                : new BaoGia("GRAB", "Grab Express", false, lyDoNgoai, null, null, null, "Giao nhanh nội thành"));
        ds.add(noiThanh
                ? new BaoGia("AHAMOVE", "Ahamove", true, null, lamTron(23000 + 5500L * Math.max(0, km - 4)),
                        "Trong 2 giờ (≈ " + km + " km)", homNay, "Giao nhanh nội thành")
                : new BaoGia("AHAMOVE", "Ahamove", false, lyDoNgoai, null, null, null, "Giao nhanh nội thành"));
        ds.sort(Comparator.comparing((BaoGia b) -> !b.phucVu())
                .thenComparing(BaoGia::phi, Comparator.nullsLast(Comparator.naturalOrder())));
        return ds;
    }

    /** gia = {phí 1 kg đầu, phí mỗi 0,5 kg tiếp, số ngày giao}. */
    private static BaoGia chuyenPhat(String ma, String ten, Tuyen t, int[] gia, BigDecimal vuot, BigDecimal baoHiem,
                                     int vungXa, LocalDate homNay) {
        BigDecimal phi = BigDecimal.valueOf(gia[0]).add(vuot.multiply(BigDecimal.valueOf(gia[1])))
                .add(baoHiem).add(BigDecimal.valueOf(vungXa));
        int ngay = gia[2] + (vungXa > 0 ? 1 : 0);
        String thoiGian = ngay == 1 ? "Giao trong 1 ngày" : "Giao trong " + ngay + " ngày";
        return new BaoGia(ma, ten, true, null, lamTron(phi), thoiGian, homNay.plusDays(ngay), t.ten);
    }

    /** Làm tròn lên bội 500 ₫ như hãng. */
    static BigDecimal lamTron(long v) {
        return lamTron(BigDecimal.valueOf(v));
    }

    static BigDecimal lamTron(BigDecimal v) {
        return v.divide(BigDecimal.valueOf(500), 0, RoundingMode.CEILING).multiply(BigDecimal.valueOf(500));
    }
}
