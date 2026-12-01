package com.vn.test.bshoes.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

/**
 * #230: sự kiện Vòng quay may mắn. Lượt quay tính theo SỐ ĐIỆN THOẠI, mỗi {@code nguong} = 1 lượt (cộng dồn), trên các đơn
 * tạo trong thời gian chương trình. #239: số tiền tính của 1 đơn =
 * <ul>
 *   <li>Hoàn thành (kể cả tại quầy): đủ tổng tiền đơn;</li>
 *   <li>chưa hoàn thành: tiền đã thanh toán ONLINE thành công (chuyển khoản / QR, VNPay, ngân hàng / thẻ, cọc) — trả đủ online
 *       quay được ngay, COD có cọc tính phần cọc, COD không cọc chưa tính;</li>
 *   <li>hủy / đang hoàn / đã hoàn hàng: 0 — nếu vì vậy số lượt được quay &lt; số đã quay thì thu hồi lượt mới nhất
 *       ({@link #thuHoi}).</li>
 * </ul>
 * <ul>
 *   <li>Mỗi SĐT gắn với 1 hồ sơ khách (có sẵn hoặc tạo hồ sơ không mật khẩu như khách mua tại quầy) — quà thuộc về hồ sơ
 *       đó: voucher là phiếu cá nhân (đăng nhập SĐT + OTP hoặc nhân viên chọn khách ở quầy mới dùng được), hiện vật có
 *       mã nhận quà, trao tại quầy phải đúng SĐT + mã.</li>
 *   <li>Kết quả quay do server chọn theo tỉ lệ (trọng số); ô có số lượng giới hạn hết thì không ra nữa.</li>
 *   <li>Nhận hiện vật: 1 tại cửa hàng · 2 gửi kèm đơn online tiếp theo · 3 shop gửi ship, khách trả phí ship.</li>
 * </ul>
 */
@Service
public class VongQuayService {

    public static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    public static final String VOUCHER_TIEN = "VOUCHER_TIEN", VOUCHER_PHAN_TRAM = "VOUCHER_PHAN_TRAM",
            HIEN_VAT = "HIEN_VAT", KHONG_TRUNG = "KHONG_TRUNG";
    /** trang_thai_nhan */
    public static final int CHUA_CHON = 0, TAI_QUAY = 1, KEM_DON = 2, GUI_SHIP = 3, DA_GUI = 4, DA_NHAN = 5;
    private static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String CHU = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";   // bỏ 0/O, 1/I dễ nhầm
    private static final SecureRandom RND = new SecureRandom();

    public record ChuongTrinh(int id, String ten, String moTa, LocalDate tuNgay, LocalDate denNgay, BigDecimal nguong,
                              LocalDate hanQua, boolean trangThai, boolean dangDienRa) {
    }

    public record Qua(int id, String ten, String loai, BigDecimal giaTri, BigDecimal giamToiDa, BigDecimal donToiThieu,
                      int tiLe, Integer soLuong, int daTrung, String mau, int thuTu, boolean trangThai) {
    }

    /** Ô trên vòng quay cho khách (không lộ tỉ lệ / số lượng). */
    public record O(int id, String ten, String loai, String mau) {
    }

    public record Luot(int id, int idKhachHang, String tenKhach, String soDienThoai, int idQua, String tenQua, String loai,
                       String maNhan, String maPhieu, boolean phieuDaDung, String kenh, String nguoiQuay, int trangThaiNhan,
                       String maHoaDonKem, String tenNguoiNhan, String sdtNguoiNhan, String diaChi, BigDecimal phiShip,
                       String maVanDon, String nguoiTrao, Instant ngayTrao, Instant ngayTao, LocalDate hanQua,
                       boolean daThuHoi, String ghiChuThuHoi, boolean canXuLy) {
    }

    public record TrangThai(ChuongTrinh chuongTrinh, String soDienThoai, BigDecimal daMua, int soLuotDuoc, int daQuay,
                            int conLai, BigDecimal conThieu, List<O> o) {
    }

    public record KetQua(Luot luot, int viTriO, TrangThai trangThai) {
    }

    private final JdbcTemplate jdbc;
    private final KhachHangService khachHang;
    private final ThongBaoService thongBao;
    private final PhiShipService phiShip;
    private IntUnaryOperator ngauNhien = RND::nextInt;

    /** Test thay nguồn ngẫu nhiên (gọi qua proxy Spring nên phải là hàm, không gán trường). */
    public void datNgauNhien(IntUnaryOperator f) {
        this.ngauNhien = f == null ? RND::nextInt : f;
    }

    public VongQuayService(JdbcTemplate jdbc, KhachHangService khachHang, ThongBaoService thongBao, PhiShipService phiShip) {
        this.jdbc = jdbc;
        this.khachHang = khachHang;
        this.thongBao = thongBao;
        this.phiShip = phiShip;
    }

    // ============================================================ tiện ích

    public static LocalDate homNay() {
        return LocalDate.now(VN);
    }

    /** 0912 345 678 / +84912345678 / 84912345678 → 0912345678; sai định dạng → lỗi. */
    public static String chuanHoaSdt(String s) {
        String d = s == null ? "" : s.replaceAll("\\D", "");
        if (d.startsWith("84") && d.length() == 11) d = "0" + d.substring(2);
        if (!d.matches("0\\d{9}")) throw new IllegalArgumentException("Số điện thoại không hợp lệ (10 số, bắt đầu bằng 0).");
        return d;
    }

    static String anSdt(String sdt) {
        return sdt.substring(0, 4) + "***" + sdt.substring(7);
    }

    private static String ma(String dau, int n) {
        StringBuilder b = new StringBuilder(dau);
        for (int i = 0; i < n; i++) b.append(CHU.charAt(RND.nextInt(CHU.length())));
        return b.toString();
    }

    private static Instant utc(ResultSet rs, String cot) throws SQLException {
        LocalDateTime t = rs.getObject(cot, LocalDateTime.class);
        return t == null ? null : t.toInstant(ZoneOffset.UTC);
    }

    private static LocalDateTime utcCuaNgayVN(LocalDate d, boolean cuoiNgay) {
        LocalDateTime vn = cuoiNgay ? d.atTime(23, 59, 59) : d.atStartOfDay();
        return LocalDateTime.ofInstant(vn.atZone(VN).toInstant(), ZoneOffset.UTC);
    }

    // ============================================================ chương trình + quà

    private ChuongTrinh docCt(ResultSet rs, LocalDate homNay) throws SQLException {
        LocalDate tu = rs.getObject("tu_ngay", LocalDate.class), den = rs.getObject("den_ngay", LocalDate.class);
        boolean tt = rs.getBoolean("trang_thai");
        return new ChuongTrinh(rs.getInt("id_vong_quay"), rs.getString("ten"), rs.getString("mo_ta"), tu, den, rs.getBigDecimal("nguong"),
                rs.getObject("han_qua", LocalDate.class), tt, tt && !homNay.isBefore(tu) && !homNay.isAfter(den));
    }

    /** Chương trình mới nhất (mỗi lúc 1 chương trình). */
    public ChuongTrinh chuongTrinh(LocalDate homNay) {
        List<ChuongTrinh> ds = jdbc.query("SELECT TOP 1 * FROM vong_quay ORDER BY id_vong_quay DESC", (rs, i) -> docCt(rs, homNay));
        if (ds.isEmpty()) throw new IllegalStateException("Chưa có chương trình vòng quay.");
        return ds.get(0);
    }

    @Transactional
    public ChuongTrinh luuChuongTrinh(String ten, String moTa, LocalDate tuNgay, LocalDate denNgay, BigDecimal nguong, LocalDate hanQua,
                                      Boolean trangThai, String nguoi) {
        ChuongTrinh ct = chuongTrinh(homNay());
        String t = ten == null ? "" : ten.trim();
        if (t.isEmpty() || t.length() > 150) throw new IllegalArgumentException("Tên chương trình 1–150 ký tự.");
        if (tuNgay == null || denNgay == null || denNgay.isBefore(tuNgay)) throw new IllegalArgumentException("Ngày kết thúc phải sau ngày bắt đầu.");
        if (nguong == null || nguong.compareTo(BigDecimal.valueOf(10_000)) < 0) throw new IllegalArgumentException("Ngưỡng mỗi lượt tối thiểu 10.000đ.");
        if (hanQua == null || hanQua.isBefore(denNgay)) throw new IllegalArgumentException("Hạn dùng / nhận quà phải từ ngày kết thúc trở đi.");
        jdbc.update("UPDATE vong_quay SET ten = ?, mo_ta = ?, tu_ngay = ?, den_ngay = ?, nguong = ?, han_qua = ?, trang_thai = ?, "
                        + "nguoi_cap_nhat = ?, ngay_cap_nhat = SYSUTCDATETIME() WHERE id_vong_quay = ?",
                t, moTa == null || moTa.isBlank() ? null : moTa.trim(), tuNgay, denNgay, nguong, hanQua, trangThai == null || trangThai, nguoi, ct.id());
        return chuongTrinh(homNay());
    }

    public List<Qua> danhSachQua(int idVongQuay) {
        return jdbc.query("SELECT * FROM vong_quay_qua WHERE id_vong_quay = ? ORDER BY thu_tu, id_qua", (rs, i) -> new Qua(rs.getInt("id_qua"),
                rs.getString("ten"), rs.getString("loai"), rs.getBigDecimal("gia_tri"), rs.getBigDecimal("giam_toi_da"), rs.getBigDecimal("don_toi_thieu"),
                rs.getInt("ti_le"), (Integer) rs.getObject("so_luong"), rs.getInt("da_trung"), rs.getString("mau"), rs.getInt("thu_tu"),
                rs.getBoolean("trang_thai")), idVongQuay);
    }

    @Transactional
    public Qua luuQua(Integer id, String ten, String loai, BigDecimal giaTri, BigDecimal giamToiDa, BigDecimal donToiThieu, Integer tiLe,
                      Integer soLuong, String mau, Integer thuTu, Boolean trangThai) {
        ChuongTrinh ct = chuongTrinh(homNay());
        String t = ten == null ? "" : ten.trim();
        if (t.isEmpty() || t.length() > 100) throw new IllegalArgumentException("Tên quà 1–100 ký tự.");
        if (!List.of(VOUCHER_TIEN, VOUCHER_PHAN_TRAM, HIEN_VAT, KHONG_TRUNG).contains(loai)) throw new IllegalArgumentException("Loại quà không hợp lệ.");
        // #233: tiLe = xác suất theo phần vạn (30% = 3000). Sửa quà không gửi tiLe → giữ nguyên; quà mới mặc định 0%
        // (đặt xác suất cả bảng bằng luuTiLe, tổng phải đúng 100%).
        if (tiLe != null && (tiLe < 0 || tiLe > 10000)) throw new IllegalArgumentException("Xác suất từ 0% đến 100%.");
        if (VOUCHER_TIEN.equals(loai) && (giaTri == null || giaTri.compareTo(BigDecimal.valueOf(1000)) < 0)) throw new IllegalArgumentException("Voucher tiền: nhập số tiền giảm (≥ 1.000đ).");
        if (VOUCHER_PHAN_TRAM.equals(loai) && (giaTri == null || giaTri.signum() <= 0 || giaTri.compareTo(BigDecimal.valueOf(100)) > 0)) throw new IllegalArgumentException("Voucher %: nhập % giảm từ 1 đến 100.");
        if (soLuong != null && soLuong < 0) throw new IllegalArgumentException("Số lượng không âm.");
        if (mau != null && !mau.isBlank() && !mau.matches("#[0-9A-Fa-f]{6}")) throw new IllegalArgumentException("Màu dạng #RRGGBB.");
        boolean laVoucher = loai.startsWith("VOUCHER");
        Object[] ts = {t, loai, laVoucher ? giaTri : null, VOUCHER_PHAN_TRAM.equals(loai) ? giamToiDa : null, laVoucher ? donToiThieu : null,
                tiLe == null ? 0 : tiLe, soLuong, mau == null || mau.isBlank() ? null : mau, thuTu == null ? 0 : thuTu, trangThai == null || trangThai};
        if (id == null) {
            jdbc.update("INSERT INTO vong_quay_qua (ten, loai, gia_tri, giam_toi_da, don_toi_thieu, ti_le, so_luong, mau, thu_tu, trang_thai, id_vong_quay) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", append(ts, ct.id()));
            id = jdbc.queryForObject("SELECT MAX(id_qua) FROM vong_quay_qua WHERE id_vong_quay = ?", Integer.class, ct.id());
        } else {
            Integer daTrung = jdbc.queryForObject("SELECT da_trung FROM vong_quay_qua WHERE id_qua = ?", Integer.class, id);
            if (soLuong != null && daTrung != null && soLuong < daTrung) throw new IllegalArgumentException("Số lượng không nhỏ hơn số đã trúng (" + daTrung + ").");
            if (tiLe == null) ts[5] = jdbc.queryForObject("SELECT ti_le FROM vong_quay_qua WHERE id_qua = ?", Integer.class, id);
            if (jdbc.update("UPDATE vong_quay_qua SET ten = ?, loai = ?, gia_tri = ?, giam_toi_da = ?, don_toi_thieu = ?, ti_le = ?, so_luong = ?, mau = ?, "
                    + "thu_tu = ?, trang_thai = ? WHERE id_qua = ?", append(ts, id)) == 0) throw new IllegalArgumentException("Quà không tồn tại.");
        }
        int idQua = id;
        return danhSachQua(ct.id()).stream().filter(q -> q.id() == idQua).findFirst().orElseThrow();
    }

    /** #233: lưu xác suất (phần vạn) cho nhiều ô cùng lúc; tổng các ô đang bật sau khi lưu phải đúng 10000 (100%). */
    @Transactional
    public List<Qua> luuTiLe(Map<Integer, Integer> tiLe) {
        ChuongTrinh ct = chuongTrinh(homNay());
        if (tiLe == null || tiLe.isEmpty()) throw new IllegalArgumentException("Chưa có xác suất nào.");
        Map<Integer, Qua> theoId = new LinkedHashMap<>();
        for (Qua q : danhSachQua(ct.id())) theoId.put(q.id(), q);
        int tong = 0;
        for (Qua q : theoId.values()) {
            Integer moi = tiLe.get(q.id());
            int v = moi == null ? q.tiLe() : moi;
            if (v < 0 || v > 10000) throw new IllegalArgumentException("Xác suất " + q.ten() + " phải từ 0% đến 100%.");
            if (q.trangThai()) tong += v;
        }
        for (Integer id : tiLe.keySet()) if (!theoId.containsKey(id)) throw new IllegalArgumentException("Quà " + id + " không thuộc chương trình.");
        if (tong != 10000) {
            BigDecimal pt = BigDecimal.valueOf(tong).divide(BigDecimal.valueOf(100));
            throw new IllegalArgumentException("Tổng xác suất các ô đang bật là " + pt.stripTrailingZeros().toPlainString().replace('.', ',')
                    + "% — phải đúng 100%.");
        }
        tiLe.forEach((id, v) -> jdbc.update("UPDATE vong_quay_qua SET ti_le = ? WHERE id_qua = ?", v, id));
        return danhSachQua(ct.id());
    }

    private static Object[] append(Object[] a, Object x) {
        Object[] b = java.util.Arrays.copyOf(a, a.length + 1);
        b[a.length] = x;
        return b;
    }

    // ============================================================ lượt quay theo SĐT

    /** Hồ sơ khách của SĐT (tạo hồ sơ không mật khẩu nếu chưa có). */
    int khachCuaSdt(String sdt) {
        return khachHang.dangNhapOtp(sdt).getId();
    }

    private Integer khachCoSan(String sdt) {
        List<Integer> ds = jdbc.queryForList("SELECT id_khach_hang FROM khach_hang WHERE so_dien_thoai = ? AND trang_thai_xoa = 0", Integer.class, sdt);
        return ds.isEmpty() ? null : ds.get(0);
    }

    /** #239: Hoàn thành → đủ tiền; chưa xong → tiền đã trả online thành công (không tính tiền mặt / COD), tối đa tổng đơn; hủy / hoàn → 0. */
    public BigDecimal daMua(Integer idKhach, String sdt, ChuongTrinh ct) {
        return jdbc.queryForObject("""
                SELECT ISNULL(SUM(CASE WHEN hd.trang_thai = 3 THEN hd.tong_tien_phai_tra
                                       WHEN hd.trang_thai IN (4, 5, 6) THEN 0
                                       WHEN ISNULL(tt.da_tra, 0) > hd.tong_tien_phai_tra THEN hd.tong_tien_phai_tra
                                       ELSE ISNULL(tt.da_tra, 0) END), 0)
                FROM hoa_don hd
                OUTER APPLY (SELECT SUM(t.so_tien) AS da_tra FROM thanh_toan_hoa_don t
                             JOIN phuong_thuc_thanh_toan pt ON pt.id_phuong_thuc_thanh_toan = t.id_phuong_thuc_thanh_toan
                             WHERE t.id_hoa_don = hd.id_hoa_don AND t.trang_thai = 1 AND pt.ma_phuong_thuc <> 'CASH') tt
                WHERE NOT (hd.trang_thai = 0 AND hd.loai_hoa_don = 0)
                  AND (hd.id_khach_hang = ? OR (hd.id_khach_hang IS NULL AND hd.so_dien_thoai = ?))
                  AND CAST(DATEADD(HOUR, 7, hd.ngay_tao) AS DATE) BETWEEN ? AND ?""",
                BigDecimal.class, idKhach == null ? -1 : idKhach, sdt, ct.tuNgay(), ct.denNgay());
    }

    private int daQuay(int idVongQuay, Integer idKhach) {
        if (idKhach == null) return 0;
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM luot_quay WHERE id_vong_quay = ? AND id_khach_hang = ? AND da_thu_hoi = 0", Integer.class, idVongQuay, idKhach);
        return n == null ? 0 : n;
    }

    public List<O> cacO(int idVongQuay) {
        return danhSachQua(idVongQuay).stream().filter(Qua::trangThai).map(q -> new O(q.id(), q.ten(), q.loai(), q.mau())).toList();
    }

    public TrangThai trangThai(String soDienThoai, LocalDate homNay) {
        ChuongTrinh ct = chuongTrinh(homNay);
        String sdt = chuanHoaSdt(soDienThoai);
        Integer idKhach = khachCoSan(sdt);
        BigDecimal mua = daMua(idKhach, sdt, ct);
        int duoc = mua.divide(ct.nguong(), 0, RoundingMode.FLOOR).intValue();
        int quay = daQuay(ct.id(), idKhach);
        BigDecimal thieu = ct.nguong().multiply(BigDecimal.valueOf(duoc + 1)).subtract(mua);
        return new TrangThai(ct, anSdt(sdt), mua, duoc, quay, Math.max(0, duoc - quay), thieu, cacO(ct.id()));
    }

    /**
     * Quay 1 lượt cho SĐT. kenh = WEB / QUAY; nguoiQuay = nhân viên (ở quầy).
     * #239: lỗi nghiệp vụ (hết lượt, chương trình dừng…) KHÔNG hoàn tác giao dịch — để phần thu hồi lượt vừa làm vẫn được lưu
     * (các lỗi đó đều xảy ra trước khi ghi lượt mới / trừ quà).
     */
    @Transactional(noRollbackFor = IllegalStateException.class)
    public KetQua quay(String soDienThoai, String kenh, String nguoiQuay, LocalDate homNay) {
        ChuongTrinh ct = chuongTrinh(homNay);
        if (!ct.trangThai()) throw new IllegalStateException("Chương trình đang tạm dừng.");
        if (homNay.isBefore(ct.tuNgay())) throw new IllegalStateException("Chương trình bắt đầu từ " + ct.tuNgay().format(NGAY) + ".");
        if (homNay.isAfter(ct.denNgay())) throw new IllegalStateException("Chương trình đã kết thúc ngày " + ct.denNgay().format(NGAY) + ".");
        String sdt = chuanHoaSdt(soDienThoai);
        int idKhach = khachCuaSdt(sdt);
        // khóa hồ sơ khách: 2 lần bấm quay cùng lúc không vượt số lượt
        jdbc.queryForObject("SELECT id_khach_hang FROM khach_hang WITH (UPDLOCK, ROWLOCK) WHERE id_khach_hang = ?", Integer.class, idKhach);
        thuHoi(idKhach, sdt, ct);   // #239: đơn đã hủy / hoàn làm thiếu tiền → thu hồi trước
        BigDecimal mua = daMua(idKhach, sdt, ct);
        int duoc = mua.divide(ct.nguong(), 0, RoundingMode.FLOOR).intValue();
        if (duoc - daQuay(ct.id(), idKhach) <= 0) {
            BigDecimal thieu = ct.nguong().multiply(BigDecimal.valueOf(duoc + 1)).subtract(mua);
            throw new IllegalStateException("Hết lượt quay — mua thêm " + String.format("%,d", thieu.toBigInteger()).replace(',', '.') + "đ để có lượt tiếp theo.");
        }
        Qua qua = chonQua(ct.id());
        String maNhan = null;
        Integer idPhieu = null;
        int tt = DA_NHAN;
        if (HIEN_VAT.equals(qua.loai())) {
            maNhan = maNhanMoi();
            tt = CHUA_CHON;
        } else if (qua.loai().startsWith("VOUCHER")) {
            idPhieu = taoVoucher(qua, idKhach, ct);
        }
        jdbc.update("INSERT INTO luot_quay (id_vong_quay, id_khach_hang, so_dien_thoai, id_qua, ten_qua, loai, ma_nhan, id_phieu_giam_gia, kenh, nguoi_quay, trang_thai_nhan) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", ct.id(), idKhach, sdt, qua.id(), qua.ten(), qua.loai(), maNhan, idPhieu,
                "QUAY".equals(kenh) ? "QUAY" : "WEB", nguoiQuay, tt);
        int idLuot = jdbc.queryForObject("SELECT MAX(id_luot) FROM luot_quay WHERE id_khach_hang = ?", Integer.class, idKhach);
        if (!KHONG_TRUNG.equals(qua.loai())) {
            thongBao.ghiKhach(idKhach, "Bạn trúng " + qua.ten() + " — Vòng quay may mắn",
                    HIEN_VAT.equals(qua.loai()) ? "Mã nhận quà " + maNhan + ". Chọn cách nhận ở mục Quà của tôi, hạn nhận đến " + ct.hanQua().format(NGAY) + "."
                            : "Voucher đã vào Ví voucher của bạn, dùng đến " + ct.hanQua().format(NGAY) + ".", false);
        }
        List<O> o = cacO(ct.id());
        int viTri = 0;
        for (int i = 0; i < o.size(); i++) if (o.get(i).id() == qua.id()) viTri = i;
        return new KetQua(luot(idLuot), viTri, trangThai(sdt, homNay));
    }

    /** Chọn ô theo trọng số trong các ô còn quà; ô hết hàng giữa chừng (2 người cùng trúng ô cuối) thì chọn lại. */
    private Qua chonQua(int idVongQuay) {
        for (int lan = 0; lan < 10; lan++) {
            List<Qua> con = danhSachQua(idVongQuay).stream()
                    .filter(q -> q.trangThai() && q.tiLe() > 0 && (q.soLuong() == null || q.daTrung() < q.soLuong())).toList();
            int tong = con.stream().mapToInt(Qua::tiLe).sum();
            if (tong <= 0) throw new IllegalStateException("Vòng quay đã hết quà — liên hệ cửa hàng.");
            int r = ngauNhien.applyAsInt(tong);
            Qua chon = con.get(con.size() - 1);
            for (Qua q : con) {
                if (r < q.tiLe()) { chon = q; break; }
                r -= q.tiLe();
            }
            if (jdbc.update("UPDATE vong_quay_qua SET da_trung = da_trung + 1 WHERE id_qua = ? AND (so_luong IS NULL OR da_trung < so_luong)", chon.id()) == 1) {
                return chon;
            }
        }
        throw new IllegalStateException("Vòng quay đang bận, thử lại.");
    }

    private String maNhanMoi() {
        for (int i = 0; i < 20; i++) {
            String m = ma("QUA-", 6);
            Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM luot_quay WHERE ma_nhan = ?", Integer.class, m);
            if (n != null && n == 0) return m;
        }
        throw new IllegalArgumentException("Không tạo được mã nhận quà, thử lại.");   // có hoàn tác (đã trừ kho quà)
    }

    /** Phiếu cá nhân 1 lượt cho khách, hiệu lực từ bây giờ đến hết hạn quà; vào ví voucher. */
    private int taoVoucher(Qua q, int idKhach, ChuongTrinh ct) {
        String ma = null;
        for (int i = 0; i < 20 && ma == null; i++) {
            String m = ma("VQ", 8);
            Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM phieu_giam_gia WHERE ma_phieu_giam = ?", Integer.class, m);
            if (n != null && n == 0) ma = m;
        }
        if (ma == null) throw new IllegalArgumentException("Không tạo được mã voucher, thử lại.");   // có hoàn tác
        boolean pt = VOUCHER_PHAN_TRAM.equals(q.loai());
        jdbc.update("INSERT INTO phieu_giam_gia (ma_phieu_giam, ten_phieu_giam, loai_giam_gia, gia_tri_giam, don_toi_thieu, giam_toi_da, so_luong, loai_phieu, "
                        + "mo_ta, thoi_gian_bat_dau, thoi_gian_ket_thuc, trang_thai, trang_thai_xoa, nguoi_tao, ngay_tao, ngay_cap_nhat) "
                        + "VALUES (?, ?, ?, ?, ?, ?, 1, 1, ?, ?, ?, 1, 0, N'Vòng quay', SYSUTCDATETIME(), SYSUTCDATETIME())",
                ma, q.ten(), pt ? 0 : 1, q.giaTri(), q.donToiThieu(), pt ? q.giamToiDa() : null, "Quà " + ct.ten(),
                LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1), utcCuaNgayVN(ct.hanQua(), true));
        int id = jdbc.queryForObject("SELECT id_phieu_giam_gia FROM phieu_giam_gia WHERE ma_phieu_giam = ?", Integer.class, ma);
        jdbc.update("INSERT INTO phieu_giam_gia_khach_hang (id_phieu_giam_gia, id_khach_hang, da_dung, ngay_tao) VALUES (?, ?, 0, SYSUTCDATETIME())", id, idKhach);
        jdbc.update("INSERT INTO vi_voucher (id_khach_hang, id_phieu_giam_gia, ngay_luu) VALUES (?, ?, SYSUTCDATETIME())", idKhach, id);
        return id;
    }

    // ============================================================ #239 thu hồi lượt khi thiếu tiền

    /**
     * Số lượt được quay &lt; số lượt đã quay (đơn hủy / hoàn) → thu hồi lượt MỚI NHẤT trước: voucher chưa dùng bị vô hiệu
     * (gỡ khỏi ví), quà hiện vật chưa gửi / chưa trao bị hủy và trả lại kho quà, ô "chúc may mắn" thu hồi luôn. Lượt có quà đã dùng /
     * đã gửi / đã trao không thu hồi được → đánh dấu can_xu_ly để quản lý xử lý, thử lượt cũ hơn. Trả về số lượt đã thu hồi.
     */
    @Transactional
    public int thuHoi(int idKhach, String sdt, ChuongTrinh ct) {
        int duoc = daMua(idKhach, sdt, ct).divide(ct.nguong(), 0, RoundingMode.FLOOR).intValue();
        List<Luot> con = jdbc.query(SQL_LUOT + " WHERE l.id_vong_quay = ? AND l.id_khach_hang = ? AND l.da_thu_hoi = 0 ORDER BY l.id_luot DESC",
                (rs, i) -> docLuot(rs), ct.id(), idKhach);
        int thua = con.size() - duoc;
        if (thua <= 0) return 0;
        String ly = "Thu hồi: đơn hủy / hoàn hàng làm tổng tiền còn dưới mức của lượt này";
        int daThuHoi = 0;
        List<String> ten = new ArrayList<>();
        for (Luot l : con) {
            if (thua <= 0) break;
            boolean duocThuHoi;
            if (l.loai().startsWith("VOUCHER")) {
                duocThuHoi = !l.phieuDaDung();
                if (duocThuHoi && l.maPhieu() != null) {
                    jdbc.update("UPDATE phieu_giam_gia SET trang_thai = 0, ngay_cap_nhat = SYSUTCDATETIME() WHERE ma_phieu_giam = ?", l.maPhieu());
                    jdbc.update("DELETE FROM vi_voucher WHERE id_khach_hang = ? AND id_phieu_giam_gia = (SELECT id_phieu_giam_gia FROM phieu_giam_gia WHERE ma_phieu_giam = ?)",
                            idKhach, l.maPhieu());
                }
            } else if (HIEN_VAT.equals(l.loai())) {
                duocThuHoi = l.trangThaiNhan() < DA_GUI;
                if (duocThuHoi) jdbc.update("UPDATE vong_quay_qua SET da_trung = da_trung - 1 WHERE id_qua = ? AND da_trung > 0", l.idQua());
            } else {
                duocThuHoi = true;   // không trúng
            }
            if (duocThuHoi) {
                jdbc.update("UPDATE luot_quay SET da_thu_hoi = 1, can_xu_ly = 0, ngay_thu_hoi = SYSUTCDATETIME(), ghi_chu_thu_hoi = ? WHERE id_luot = ?", ly, l.id());
                thua--;
                daThuHoi++;
                if (!KHONG_TRUNG.equals(l.loai())) ten.add(l.tenQua());
            } else if (!l.canXuLy()) {
                jdbc.update("UPDATE luot_quay SET can_xu_ly = 1, ghi_chu_thu_hoi = ? WHERE id_luot = ?",
                        "Cần xử lý: đơn hủy / hoàn làm thiếu tiền nhưng quà đã dùng / đã gửi / đã trao", l.id());
            }
        }
        if (daThuHoi > 0) {
            thongBao.ghiKhach(idKhach, "Vòng quay may mắn: thu hồi " + daThuHoi + " lượt quay",
                    "Đơn hàng đã hủy / hoàn nên tổng tiền mua không còn đủ cho " + daThuHoi + " lượt quay gần nhất"
                            + (ten.isEmpty() ? "." : " — quà bị thu hồi: " + String.join(", ", ten) + "."), false);
        }
        return daThuHoi;
    }

    /** Quét định kỳ các khách đã quay trong chương trình đang chạy (mặc định 10 phút / lần). */
    @org.springframework.scheduling.annotation.Scheduled(fixedDelayString = "${bshoes.vong-quay.quet-ms:600000}",
            initialDelayString = "${bshoes.vong-quay.quet-tre-ms:120000}")
    public void quetThuHoi() {
        try {
            ChuongTrinh ct = chuongTrinh(homNay());
            List<Map<String, Object>> ds = jdbc.queryForList("SELECT DISTINCT id_khach_hang, so_dien_thoai FROM luot_quay WHERE id_vong_quay = ? AND da_thu_hoi = 0", ct.id());
            for (Map<String, Object> k : ds) {
                try { thuHoi(((Number) k.get("id_khach_hang")).intValue(), (String) k.get("so_dien_thoai"), ct); }
                catch (RuntimeException e) { org.slf4j.LoggerFactory.getLogger(getClass()).warn("Thu hồi lượt quay khách {} lỗi: {}", k.get("id_khach_hang"), e.toString()); }
            }
        } catch (RuntimeException e) {
            org.slf4j.LoggerFactory.getLogger(getClass()).debug("Quét thu hồi vòng quay bỏ qua: {}", e.toString());
        }
    }

    // ============================================================ quà đã trúng

    private static final String SQL_LUOT = """
            SELECT l.*, k.ten_khach_hang, p.ma_phieu_giam,
              (SELECT TOP 1 pk.da_dung FROM phieu_giam_gia_khach_hang pk WHERE pk.id_phieu_giam_gia = l.id_phieu_giam_gia) AS phieu_da_dung,
              hd.ma_hoa_don AS ma_hd_kem, v.han_qua
            FROM luot_quay l
            JOIN khach_hang k ON k.id_khach_hang = l.id_khach_hang
            JOIN vong_quay v ON v.id_vong_quay = l.id_vong_quay
            LEFT JOIN phieu_giam_gia p ON p.id_phieu_giam_gia = l.id_phieu_giam_gia
            LEFT JOIN hoa_don hd ON hd.id_hoa_don = l.id_hoa_don_kem""";

    private Luot docLuot(ResultSet rs) throws SQLException {
        Object dd = rs.getObject("phieu_da_dung");
        return new Luot(rs.getInt("id_luot"), rs.getInt("id_khach_hang"), rs.getString("ten_khach_hang"), rs.getString("so_dien_thoai"),
                rs.getInt("id_qua"), rs.getString("ten_qua"), rs.getString("loai"), rs.getString("ma_nhan"), rs.getString("ma_phieu_giam"),
                dd != null && ((Boolean) dd), rs.getString("kenh"), rs.getString("nguoi_quay"), rs.getInt("trang_thai_nhan"),
                rs.getString("ma_hd_kem"), rs.getString("ten_nguoi_nhan"), rs.getString("sdt_nguoi_nhan"), rs.getString("dia_chi"),
                rs.getBigDecimal("phi_ship"), rs.getString("ma_van_don"), rs.getString("nguoi_trao"), utc(rs, "ngay_trao"), utc(rs, "ngay_tao"),
                rs.getObject("han_qua", LocalDate.class), rs.getBoolean("da_thu_hoi"), rs.getString("ghi_chu_thu_hoi"), rs.getBoolean("can_xu_ly"));
    }

    public Luot luot(int idLuot) {
        List<Luot> ds = jdbc.query(SQL_LUOT + " WHERE l.id_luot = ?", (rs, i) -> docLuot(rs), idLuot);
        if (ds.isEmpty()) throw new IllegalArgumentException("Lượt quay không tồn tại.");
        return ds.get(0);
    }

    /** Quà đã trúng của 1 khách (bỏ ô "chúc may mắn"). */
    public List<Luot> quaCuaKhach(int idKhach) {
        return jdbc.query(SQL_LUOT + " WHERE l.id_khach_hang = ? AND l.loai <> 'KHONG_TRUNG' ORDER BY l.id_luot DESC", (rs, i) -> docLuot(rs), idKhach);
    }

    public List<Luot> quaCuaSdt(String soDienThoai) {
        Integer id = khachCoSan(chuanHoaSdt(soDienThoai));
        return id == null ? List.of() : quaCuaKhach(id);
    }

    /** Khách chọn cách nhận quà hiện vật: 1 tại cửa hàng · 2 kèm đơn online tiếp theo · 3 shop gửi ship (khách trả phí). */
    @Transactional
    public Luot chonCachNhan(int idKhach, int idLuot, int cach, String tenNguoiNhan, String sdtNguoiNhan, String diaChi, LocalDate homNay) {
        Luot l = luot(idLuot);
        if (l.idKhachHang() != idKhach) throw new IllegalStateException("Quà này không phải của bạn.");
        if (l.daThuHoi()) throw new IllegalStateException("Quà đã bị thu hồi (đơn hàng hủy / hoàn).");
        if (!HIEN_VAT.equals(l.loai())) throw new IllegalStateException("Chỉ quà hiện vật mới chọn cách nhận.");
        if (l.trangThaiNhan() >= DA_GUI) throw new IllegalStateException("Quà đã gửi / đã nhận.");
        if (l.maHoaDonKem() != null) throw new IllegalStateException("Quà đã gắn vào đơn " + l.maHoaDonKem() + ".");
        if (homNay.isAfter(l.hanQua())) throw new IllegalStateException("Quà đã hết hạn nhận ngày " + l.hanQua().format(NGAY) + ".");
        if (cach == GUI_SHIP) {
            String ten = tenNguoiNhan == null ? "" : tenNguoiNhan.trim(), dc = diaChi == null ? "" : diaChi.trim();
            if (ten.isEmpty() || dc.isEmpty()) throw new IllegalArgumentException("Nhập tên người nhận và địa chỉ giao quà.");
            String sdt = chuanHoaSdt(sdtNguoiNhan);
            BigDecimal phi = phiShip.baoGia(dc, BigDecimal.ZERO).phiShip();
            jdbc.update("UPDATE luot_quay SET trang_thai_nhan = 3, ten_nguoi_nhan = ?, sdt_nguoi_nhan = ?, dia_chi = ?, phi_ship = ? WHERE id_luot = ?",
                    ten, sdt, dc, phi, idLuot);
        } else if (cach == TAI_QUAY || cach == KEM_DON) {
            jdbc.update("UPDATE luot_quay SET trang_thai_nhan = ?, ten_nguoi_nhan = NULL, sdt_nguoi_nhan = NULL, dia_chi = NULL, phi_ship = NULL WHERE id_luot = ?",
                    cach, idLuot);
        } else {
            throw new IllegalArgumentException("Cách nhận không hợp lệ.");
        }
        return luot(idLuot);
    }

    /** Đơn online mới của khách: quà đã chọn "gửi kèm đơn tiếp theo" được gắn vào đơn + ghi chú để nhân viên đóng kèm. */
    @Transactional
    public List<String> ganDonTiepTheo(Integer idKhach, int idHoaDon) {
        if (idKhach == null) return List.of();
        List<Luot> ds = quaCuaKhach(idKhach).stream().filter(l -> !l.daThuHoi() && l.trangThaiNhan() == KEM_DON && l.maHoaDonKem() == null).toList();
        if (ds.isEmpty()) return List.of();
        List<String> ten = new ArrayList<>();
        for (Luot l : ds) {
            jdbc.update("UPDATE luot_quay SET id_hoa_don_kem = ? WHERE id_luot = ? AND id_hoa_don_kem IS NULL", idHoaDon, l.id());
            ten.add(l.tenQua() + " (" + l.maNhan() + ")");
        }
        String note = "Gửi kèm quà vòng quay: " + String.join(", ", ten);
        jdbc.update("UPDATE hoa_don SET ghi_chu = LEFT(CASE WHEN ghi_chu IS NULL OR ghi_chu = '' THEN ? ELSE ghi_chu + N' | ' + ? END, 255) WHERE id_hoa_don = ?",
                note, note, idHoaDon);
        return ten;
    }

    // ============================================================ quản lý / quầy

    public List<Luot> danhSachLuot(String q, String loai, Integer trangThaiNhan) {
        StringBuilder sql = new StringBuilder(SQL_LUOT).append(" WHERE l.id_vong_quay = ?");
        List<Object> ts = new ArrayList<>(List.of(chuongTrinh(homNay()).id()));
        if (loai != null && !loai.isBlank()) { sql.append(" AND l.loai = ?"); ts.add(loai); }
        if (trangThaiNhan != null) { sql.append(" AND l.trang_thai_nhan = ? AND l.loai = 'HIEN_VAT'"); ts.add(trangThaiNhan); }
        if (q != null && !q.isBlank()) {
            String k = "%" + q.trim().replace("%", "[%]").replace("_", "[_]") + "%";
            sql.append(" AND (l.so_dien_thoai LIKE ? OR l.ma_nhan LIKE ? OR k.ten_khach_hang LIKE ? OR p.ma_phieu_giam LIKE ?)");
            ts.addAll(List.of(k, k, k, k));
        }
        sql.append(" ORDER BY l.id_luot DESC");
        return jdbc.query(sql.toString(), (rs, i) -> docLuot(rs), ts.toArray());
    }

    public Map<String, Object> tongKet() {
        ChuongTrinh ct = chuongTrinh(homNay());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("soLuot", jdbc.queryForObject("SELECT COUNT(*) FROM luot_quay WHERE id_vong_quay = ? AND da_thu_hoi = 0", Integer.class, ct.id()));
        m.put("soKhach", jdbc.queryForObject("SELECT COUNT(DISTINCT id_khach_hang) FROM luot_quay WHERE id_vong_quay = ?", Integer.class, ct.id()));
        m.put("choTrao", jdbc.queryForObject("SELECT COUNT(*) FROM luot_quay WHERE id_vong_quay = ? AND loai = 'HIEN_VAT' AND trang_thai_nhan < 4 AND da_thu_hoi = 0", Integer.class, ct.id()));
        m.put("choGuiShip", jdbc.queryForObject("SELECT COUNT(*) FROM luot_quay WHERE id_vong_quay = ? AND loai = 'HIEN_VAT' AND trang_thai_nhan = 3 AND da_thu_hoi = 0", Integer.class, ct.id()));
        m.put("thuHoi", jdbc.queryForObject("SELECT COUNT(*) FROM luot_quay WHERE id_vong_quay = ? AND da_thu_hoi = 1", Integer.class, ct.id()));
        m.put("canXuLy", jdbc.queryForObject("SELECT COUNT(*) FROM luot_quay WHERE id_vong_quay = ? AND can_xu_ly = 1 AND da_thu_hoi = 0", Integer.class, ct.id()));
        return m;
    }

    /** Trao quà hiện vật tại quầy: đúng mã nhận + đúng SĐT trúng thưởng. */
    @Transactional
    public Luot traoQua(String maNhan, String soDienThoai, String nguoi, LocalDate homNay) {
        String ma = maNhan == null ? "" : maNhan.trim().toUpperCase();
        String sdt = chuanHoaSdt(soDienThoai);
        List<Integer> ids = jdbc.queryForList("SELECT id_luot FROM luot_quay WHERE ma_nhan = ?", Integer.class, ma);
        if (ids.isEmpty()) throw new IllegalArgumentException("Không có mã nhận quà " + ma + ".");
        Luot l = luot(ids.get(0));
        if (!l.soDienThoai().equals(sdt)) throw new IllegalStateException("Số điện thoại không khớp với người trúng quà này.");
        if (l.daThuHoi()) throw new IllegalStateException("Quà đã bị thu hồi (đơn hàng hủy / hoàn) — không trao.");
        if (l.trangThaiNhan() == DA_NHAN) throw new IllegalStateException("Quà đã được trao" + (l.nguoiTrao() != null ? " (" + l.nguoiTrao() + ")" : "") + ".");
        if (l.trangThaiNhan() == DA_GUI) throw new IllegalStateException("Quà đã gửi ship cho khách.");
        if (homNay.isAfter(l.hanQua())) throw new IllegalStateException("Quà đã hết hạn nhận ngày " + l.hanQua().format(NGAY) + ".");
        jdbc.update("UPDATE luot_quay SET trang_thai_nhan = 5, nguoi_trao = ?, ngay_trao = SYSUTCDATETIME() WHERE id_luot = ?", nguoi, l.id());
        return luot(l.id());
    }

    /** Quà gửi ship / gửi kèm đơn: cập nhật đã gửi (mã vận đơn) hoặc đã nhận. */
    @Transactional
    public Luot capNhatGui(int idLuot, int trangThai, String maVanDon, String nguoi) {
        Luot l = luot(idLuot);
        if (!HIEN_VAT.equals(l.loai())) throw new IllegalStateException("Chỉ quà hiện vật.");
        if (l.daThuHoi()) throw new IllegalStateException("Quà đã bị thu hồi.");
        if (trangThai == DA_GUI) {
            if (l.trangThaiNhan() != GUI_SHIP && l.trangThaiNhan() != KEM_DON) throw new IllegalStateException("Quà không ở trạng thái chờ gửi.");
            jdbc.update("UPDATE luot_quay SET trang_thai_nhan = 4, ma_van_don = ?, nguoi_trao = ?, ngay_trao = SYSUTCDATETIME() WHERE id_luot = ?",
                    maVanDon == null || maVanDon.isBlank() ? null : maVanDon.trim(), nguoi, idLuot);
        } else if (trangThai == DA_NHAN) {
            if (l.trangThaiNhan() != DA_GUI) throw new IllegalStateException("Quà chưa gửi.");
            jdbc.update("UPDATE luot_quay SET trang_thai_nhan = 5 WHERE id_luot = ?", idLuot);
        } else {
            throw new IllegalArgumentException("Trạng thái không hợp lệ.");
        }
        return luot(idLuot);
    }
}
