package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.DiemThuongDto;
import com.vn.test.bshoes.entity.HoaDon;
import com.vn.test.bshoes.entity.KhachHang;
import com.vn.test.bshoes.entity.LichSuDiem;
import com.vn.test.bshoes.repository.HoaDonRepository;
import com.vn.test.bshoes.repository.KhachHangRepository;
import com.vn.test.bshoes.repository.LichSuDiemRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;

import static com.vn.test.bshoes.entity.LichSuDiem.*;
import static com.vn.test.bshoes.service.HoaDonTrangThai.DA_HOAN_HANG;
import static com.vn.test.bshoes.service.HoaDonTrangThai.DA_HUY;
import static com.vn.test.bshoes.service.HoaDonTrangThai.HOAN_THANH;

/**
 * UC-AD-60: tích điểm và hạng thành viên.
 *
 * - Đơn Hoàn thành: cộng điểm = tiền hàng đã trả (không tính ship) × tỉ lệ tích × hệ số hạng ÷ giá trị 1 điểm.
 * - Dùng điểm: 1 điểm trừ {@code giaTriDiem} ₫, tối đa {@code toiDaPhanTram}% tiền hàng sau voucher; trừ điểm
 *   ngay lúc đặt / thanh toán (cùng giao dịch, đơn lỗi thì điểm được hoàn tác).
 * - Đơn hủy (kể cả trả hàng toàn bộ): trả lại điểm đã dùng, thu lại điểm đã cộng. Trả hàng hoàn tiền một
 *   phần: thu lại điểm theo tỉ lệ tiền hoàn.
 * - Hạng theo tổng chi tiêu 12 tháng (đơn Hoàn thành): Đồng / Bạc / Vàng, ưu đãi là hệ số tích điểm.
 *
 * Mọi thay đổi điểm đi qua {@link #ghi}: một dòng lich_su_diem + KhachHangRepository.congDiem (UPDATE có
 * điều kiện không âm), nên tổng lịch sử luôn bằng số điểm hiện có và điểm không bao giờ âm.
 */
@Service
public class DiemThuongService {

    /** Hạng thành viên: mốc chi tiêu 12 tháng (₫) và hệ số tích điểm. */
    public enum Hang {
        DONG("Đồng", 0, 1.0),
        BAC("Bạc", 5_000_000, 1.5),
        VANG("Vàng", 15_000_000, 2.0);

        public final String ten;
        /** #221: mốc / hệ số lấy từ cấu hình điểm (cau_hinh_diem), giá trị ở trên là mặc định. */
        public volatile long tuChiTieu;
        public volatile double heSo;

        Hang(String ten, long tuChiTieu, double heSo) {
            this.ten = ten;
            this.tuChiTieu = tuChiTieu;
            this.heSo = heSo;
        }

        /** #221: áp mốc chi tiêu + hệ số từ cấu hình. */
        public static void apDung(long nguongBac, long nguongVang, double heSoDong, double heSoBac, double heSoVang) {
            DONG.tuChiTieu = 0; DONG.heSo = heSoDong;
            BAC.tuChiTieu = nguongBac; BAC.heSo = heSoBac;
            VANG.tuChiTieu = nguongVang; VANG.heSo = heSoVang;
        }

        public static Hang theoChiTieu(BigDecimal chiTieu) {
            long ct = chiTieu == null ? 0 : chiTieu.longValue();
            Hang kq = DONG;
            for (Hang h : values()) if (ct >= h.tuChiTieu) kq = h;
            return kq;
        }

        public Hang ke() {
            return ordinal() + 1 < values().length ? values()[ordinal() + 1] : null;
        }
    }

    private final KhachHangRepository khachHangRepository;
    private final LichSuDiemRepository lichSuRepo;
    private final HoaDonRepository hoaDonRepository;
    private final Clock clock;
    private final int phanTramTich;
    private final int giaTriDiem;
    private final int toiDaPhanTram;
    private CauHinhDiemService cauHinh;
    private NhatKyThaoTacService nhatKy;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setCauHinh(CauHinhDiemService cauHinh) {
        this.cauHinh = cauHinh;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setNhatKy(NhatKyThaoTacService nhatKy) {
        this.nhatKy = nhatKy;
    }

    /** #221: các số của chương trình lấy từ cấu hình (CSDL); không có thì dùng giá trị khởi tạo (test). */
    private int phanTramTich() { return cauHinh != null ? cauHinh.lay().phanTramTich() : phanTramTich; }
    private int giaTriDiem() { return cauHinh != null ? cauHinh.lay().giaTriDiem() : giaTriDiem; }
    private int toiDaPhanTram() { return cauHinh != null ? cauHinh.lay().toiDaPhanTramDon() : toiDaPhanTram; }
    public int thangHetHan() { return cauHinh != null ? cauHinh.lay().thangHetHan() : 12; }

    public DiemThuongService(KhachHangRepository khachHangRepository, LichSuDiemRepository lichSuRepo,
                             HoaDonRepository hoaDonRepository, Clock clock,
                             @Value("${app.diem.phan-tram-tich:1}") int phanTramTich,
                             @Value("${app.diem.gia-tri-diem:1000}") int giaTriDiem,
                             @Value("${app.diem.toi-da-phan-tram-don:50}") int toiDaPhanTram) {
        this.khachHangRepository = khachHangRepository;
        this.lichSuRepo = lichSuRepo;
        this.hoaDonRepository = hoaDonRepository;
        this.clock = clock;
        this.phanTramTich = phanTramTich;
        this.giaTriDiem = giaTriDiem;
        this.toiDaPhanTram = toiDaPhanTram;
    }

    // ---------------------------------------------------------------- dùng điểm

    /** Số điểm tối đa được dùng cho đơn có tiền hàng (sau voucher) là {@code tienHang}. */
    public int toiDaDung(BigDecimal tienHang) {
        if (tienHang == null || tienHang.signum() <= 0) return 0;
        return tienHang.multiply(BigDecimal.valueOf(toiDaPhanTram()))
                .divide(BigDecimal.valueOf(100L * giaTriDiem()), 0, RoundingMode.FLOOR).intValue();
    }

    /**
     * Trừ {@code soDiem} của khách cho đơn {@code h} (đã lưu, có id) và ghi vào đơn.
     * @param tienHang tiền hàng sau voucher, chưa ship — để tính mức tối đa
     * @return số tiền được giảm
     */
    public BigDecimal dungDiem(HoaDon h, Integer soDiem, BigDecimal tienHang) {
        if (soDiem == null || soDiem == 0) return BigDecimal.ZERO;
        if (soDiem < 0) throw new IllegalArgumentException("Số điểm dùng không hợp lệ.");
        KhachHang k = h.getIdKhachHang();
        if (k == null) throw new IllegalArgumentException("Cần tài khoản khách hàng để dùng điểm.");
        int toiDa = toiDaDung(tienHang);
        if (soDiem > toiDa) {
            throw new IllegalArgumentException("Đơn này dùng tối đa " + toiDa + " điểm (" + toiDaPhanTram() + "% tiền hàng).");
        }
        if (khachHangRepository.congDiem(k.getId(), -soDiem) == 0) {
            Integer co = khachHangRepository.diemHienCo(k.getId());
            throw new IllegalArgumentException("Không đủ điểm: bạn đang có " + (co == null ? 0 : co) + " điểm.");
        }
        luuLichSu(k, h, -soDiem, DUNG, "Dùng điểm cho đơn " + h.getMaHoaDon());
        BigDecimal tien = BigDecimal.valueOf((long) soDiem * giaTriDiem());
        h.setDiemSuDung(soDiem);
        h.setTienGiamDiem(tien);
        return tien;
    }

    // ---------------------------------------------------------------- sự kiện của đơn

    /** Gọi mỗi lần đơn đổi trạng thái (cùng chỗ ghi lich_su_hoa_don). */
    public void doiTrangThai(HoaDon h, Integer trangThaiCu) {
        KhachHang k = h.getIdKhachHang();
        Integer moi = h.getTrangThai();
        if (k == null || h.getId() == null || moi == null || moi.equals(trangThaiCu)) return;
        if (moi == HOAN_THANH) tich(h, k);
        if (moi == DA_HUY) {
            hoanDiemDaDung(h, k, "bị hủy");
            thuLaiDiemDaTich(h, k, Integer.MAX_VALUE, "Hủy / trả hàng đơn " + h.getMaHoaDon());
        }
        // UC-AD-98: hàng hoàn về kho — trả điểm khách đã dùng; đơn chưa Hoàn thành nên chưa có điểm tích để thu
        if (moi == DA_HOAN_HANG) hoanDiemDaDung(h, k, "hoàn hàng (giao thất bại)");
    }

    /** Trả hàng hoàn tiền một phần (phiếu đổi trả): thu lại điểm đã cộng theo tỉ lệ tiền hoàn. */
    public void hoanTienMotPhan(Integer idHoaDon, BigDecimal soTienHoan) {
        if (idHoaDon == null || soTienHoan == null || soTienHoan.signum() <= 0) return;
        hoaDonRepository.findById(idHoaDon).ifPresent(h -> {
            if (h.getIdKhachHang() == null) return;
            BigDecimal goc = tienHangDaTra(h);
            if (goc.signum() <= 0) return;
            long daTich = lichSuRepo.tongTheoDon(h.getId(), TICH);
            int thu = BigDecimal.valueOf(daTich).multiply(soTienHoan.min(goc))
                    .divide(goc, 0, RoundingMode.CEILING).intValue();
            thuLaiDiemDaTich(h, h.getIdKhachHang(), thu, "Trả hàng hoàn tiền đơn " + h.getMaHoaDon());
        });
    }

    private void tich(HoaDon h, KhachHang k) {
        if (lichSuRepo.tongTheoDon(h.getId(), TICH) > 0) return;   // mỗi đơn chỉ cộng một lần
        // Hạng theo chi tiêu TRƯỚC đơn này: đơn đầu tiên lớn không tự đẩy mình lên hạng cao.
        Hang hang = Hang.theoChiTieu(chiTieu12Thang(k.getId(), h.getId()));
        int diem = BigDecimal.valueOf(phanTramTich() * hang.heSo).multiply(tienHangDaTra(h))
                .divide(BigDecimal.valueOf(100L * giaTriDiem()), 0, RoundingMode.FLOOR).intValue();
        if (diem <= 0) return;
        khachHangRepository.congDiem(k.getId(), diem);
        luuLichSu(k, h, diem, TICH, "Đơn " + h.getMaHoaDon() + " hoàn thành (hạng " + hang.ten + " ×" + hang.heSo + ")");
    }

    private void hoanDiemDaDung(HoaDon h, KhachHang k, String lyDo) {
        int conHoan = (int) (-lichSuRepo.tongTheoDon(h.getId(), DUNG) - lichSuRepo.tongTheoDon(h.getId(), HOAN_DUNG));
        if (conHoan <= 0) return;
        khachHangRepository.congDiem(k.getId(), conHoan);
        luuLichSu(k, h, conHoan, HOAN_DUNG, "Trả lại điểm đã dùng, đơn " + h.getMaHoaDon() + " " + lyDo);
    }

    /** Thu lại tối đa {@code toiDa} điểm đã cộng cho đơn; khách đã tiêu bớt thì chỉ thu phần còn (không âm). */
    private void thuLaiDiemDaTich(HoaDon h, KhachHang k, int toiDa, String ghiChu) {
        long con = lichSuRepo.tongTheoDon(h.getId(), TICH) + lichSuRepo.tongTheoDon(h.getId(), TRU_TICH);
        Integer co = khachHangRepository.diemHienCo(k.getId());
        int thu = (int) Math.min(Math.min(con, toiDa), co == null ? 0 : co);
        if (thu <= 0) return;
        if (khachHangRepository.congDiem(k.getId(), -thu) == 0) return;
        luuLichSu(k, h, -thu, TRU_TICH, ghiChu);
    }

    private void luuLichSu(KhachHang k, HoaDon h, int soDiem, String loai, String ghiChu) {
        LichSuDiem l = new LichSuDiem();
        l.setIdKhachHang(k);
        l.setIdHoaDon(h);
        l.setSoDiem(soDiem);
        l.setLoai(loai);
        l.setGhiChu(ghiChu);
        l.setNgayTao(Instant.now(clock));
        lichSuRepo.save(l);
    }

    /** Tiền hàng khách đã trả cho đơn: tổng phải trả trừ phí ship. */
    private static BigDecimal tienHangDaTra(HoaDon h) {
        BigDecimal tong = h.getTongTienPhaiTra() == null ? BigDecimal.ZERO : h.getTongTienPhaiTra();
        BigDecimal ship = h.getPhiShip() == null ? BigDecimal.ZERO : h.getPhiShip();
        return tong.subtract(ship).max(BigDecimal.ZERO);
    }

    private BigDecimal chiTieu12Thang(int idKhachHang, int boQuaDon) {
        BigDecimal ct = hoaDonRepository.tongChiTieuTu(idKhachHang, Instant.now(clock).minus(Duration.ofDays(365)), boQuaDon);
        return ct == null ? BigDecimal.ZERO : ct;
    }

    // ---------------------------------------------------------------- xem

    @Transactional(readOnly = true)
    public DiemThuongDto tongQuan(int idKhachHang) {
        Integer diem = khachHangRepository.diemHienCo(idKhachHang);
        BigDecimal ct = chiTieu12Thang(idKhachHang, -1);
        Hang hang = Hang.theoChiTieu(ct);
        Hang ke = hang.ke();
        var lichSu = lichSuRepo.moiNhat(idKhachHang, PageRequest.of(0, 50)).stream()
                .map(l -> new DiemThuongDto.Dong(l.getSoDiem(), l.getLoai(), l.getGhiChu(), l.getNgayTao(),
                        l.getIdHoaDon() != null ? l.getIdHoaDon().getMaHoaDon() : null))
                .toList();
        var cacHang = Arrays.stream(Hang.values())
                .map(x -> new DiemThuongDto.MucHang(x.name(), x.ten, x.tuChiTieu, x.heSo)).toList();
        int d = diem == null ? 0 : diem;
        return new DiemThuongDto(d, hang.name(), hang.ten, hang.heSo, ct,
                ke == null ? null : ke.ten,
                ke == null ? BigDecimal.ZERO : BigDecimal.valueOf(ke.tuChiTieu).subtract(ct).max(BigDecimal.ZERO),
                giaTriDiem(), phanTramTich(), toiDaPhanTram(), cacHang, lichSu, d > 0 ? hanDiem(idKhachHang) : null, thangHetHan());
    }

    /** Hạng hiện tại của khách (chi tiêu đơn Hoàn thành 12 tháng). */
    public Hang hangHienTai(int idKhachHang) {
        return Hang.theoChiTieu(chiTieu12Thang(idKhachHang, -1));
    }

    // ---------------------------------------------------------------- #221 hết hạn, sinh nhật, điều chỉnh

    /**
     * Mốc hoạt động của ví điểm: đơn Hoàn thành gần nhất, hoặc lần được cộng điểm đầu tiên sau lần hết hạn gần nhất
     * (khách chưa mua / vừa hết hạn) — lấy cái muộn hơn. Điểm tặng (sinh nhật / thủ công) không gia hạn ví.
     */
    public Instant mocHoatDong(int idKhachHang) {
        Instant donCuoi = hoaDonRepository.lanHoanThanhCuoi(idKhachHang);
        Instant hetHanCuoi = lichSuRepo.lanCuoiTheoLoai(idKhachHang, HET_HAN);
        Instant congDau = lichSuRepo.lanCongDauSau(idKhachHang, hetHanCuoi == null ? Instant.EPOCH : hetHanCuoi);
        if (donCuoi == null) return congDau;
        if (congDau == null) return donCuoi;
        return donCuoi.isAfter(congDau) ? donCuoi : congDau;
    }

    /** Lúc ví điểm hết hạn nếu không có đơn Hoàn thành mới. */
    public Instant hanDiem(int idKhachHang) {
        Instant moc = mocHoatDong(idKhachHang);
        return moc == null ? null : moc.atZone(VN).plusMonths(thangHetHan()).toInstant();
    }

    static final java.time.ZoneId VN = java.time.ZoneId.of("Asia/Ho_Chi_Minh");

    /** Cộng / trừ điểm không gắn đơn (điều chỉnh, sinh nhật, hết hạn). Trừ quá số đang có thì báo lỗi. */
    @Transactional
    public void ghiKhongDon(int idKhachHang, int soDiem, String loai, String ghiChu) {
        if (soDiem == 0) return;
        KhachHang k = khachHangRepository.findById(idKhachHang).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy khách hàng."));
        if (khachHangRepository.congDiem(idKhachHang, soDiem) == 0) {
            Integer co = khachHangRepository.diemHienCo(idKhachHang);
            throw new IllegalArgumentException("Khách chỉ còn " + (co == null ? 0 : co) + " điểm.");
        }
        luuLichSu(k, null, soDiem, loai, ghiChu);
    }

    /** Quản lý cộng (+) / trừ (−) điểm thủ công, bắt buộc lý do; ghi nhật ký thao tác. */
    @Transactional
    public DiemThuongDto dieuChinh(int idKhachHang, Integer soDiem, String lyDo, String nguoi) {
        if (soDiem == null || soDiem == 0) throw new IllegalArgumentException("Nhập số điểm cộng (+) hoặc trừ (−), khác 0.");
        if (Math.abs((long) soDiem) > 1_000_000) throw new IllegalArgumentException("Mỗi lần điều chỉnh tối đa 1.000.000 điểm.");
        String ld = lyDo == null ? "" : lyDo.trim();
        if (ld.isEmpty()) throw new IllegalArgumentException("Nhập lý do điều chỉnh.");
        if (ld.length() > 200) throw new IllegalArgumentException("Lý do tối đa 200 ký tự.");
        ghiKhongDon(idKhachHang, soDiem, DIEU_CHINH, (soDiem > 0 ? "Cộng " : "Trừ ") + Math.abs(soDiem) + " điểm: " + ld
                + (nguoi != null ? " (" + nguoi + ")" : ""));
        if (nhatKy != null) {
            String ma = khachHangRepository.findById(idKhachHang).map(KhachHang::getMaKhachHang).orElse(String.valueOf(idKhachHang));
            nhatKy.ghiLog(nguoi, "DIEU_CHINH_DIEM", "KHACH_HANG", ma, null, (soDiem > 0 ? "+" : "") + soDiem + " điểm",
                    "Điều chỉnh điểm khách " + ma + ": " + ld);
        }
        return tongQuan(idKhachHang);
    }
}
