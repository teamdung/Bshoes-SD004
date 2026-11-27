package com.vn.test.bshoes.service;

import com.vn.test.bshoes.entity.PhieuGiamGia;
import com.vn.test.bshoes.repository.GioVN;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * #186: phiếu giảm giá CÁ NHÂN (phieu_giam_gia.loai_phieu = 1) — chỉ các khách được chọn (bảng
 * phieu_giam_gia_khach_hang) dùng được, mỗi khách 1 lần; hủy đơn thì trả lại lượt cho khách đó.
 * Lúc gán: phiếu tự vào Ví voucher của khách + thông báo (chuông) + email.
 */
@Service
public class PhieuCaNhanService {

    public static final int CONG_KHAI = 0, CA_NHAN = 1;

    private final JdbcTemplate jdbc;
    private final EmailService email;
    private final String frontendUrl;

    public PhieuCaNhanService(JdbcTemplate jdbc, EmailService email,
                              @Value("${app.frontend.url:http://localhost:5173}") String frontendUrl) {
        this.jdbc = jdbc;
        this.email = email;
        this.frontendUrl = frontendUrl;
    }

    private BoomHangService boomHang;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setBoomHang(BoomHangService boomHang) {
        this.boomHang = boomHang;
    }

    public static boolean laCaNhan(PhieuGiamGia p) {
        return p != null && Integer.valueOf(CA_NHAN).equals(p.getLoaiPhieu());
    }

    /** Khách được tặng phiếu này (kể cả đã dùng). */
    public List<Integer> khachNhan(int idPhieu) {
        return jdbc.queryForList("SELECT id_khach_hang FROM phieu_giam_gia_khach_hang WHERE id_phieu_giam_gia = ? ORDER BY id", Integer.class, idPhieu);
    }

    public int soDaDung(int idPhieu) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM phieu_giam_gia_khach_hang WHERE id_phieu_giam_gia = ? AND da_dung = 1", Integer.class, idPhieu);
        return n == null ? 0 : n;
    }

    /** Phiếu cá nhân còn dùng được của khách (đã gán, chưa dùng). */
    public Set<Integer> phieuChuaDung(Integer idKhachHang) {
        if (idKhachHang == null) return Set.of();
        return new LinkedHashSet<>(jdbc.queryForList(
                "SELECT id_phieu_giam_gia FROM phieu_giam_gia_khach_hang WHERE id_khach_hang = ? AND da_dung = 0", Integer.class, idKhachHang));
    }

    /** Lỗi nếu phiếu cá nhân không dùng được cho khách này (không kiểm tra thì phiếu công khai luôn qua). */
    public void kiemTra(PhieuGiamGia p, Integer idKhachHang) {
        if (!laCaNhan(p)) return;
        if (idKhachHang == null) {
            throw new IllegalStateException("Mã " + p.getMaPhieuGiam() + " là phiếu cá nhân — đăng nhập đúng tài khoản được tặng để dùng.");
        }
        if (!phieuChuaDung(idKhachHang).contains(p.getId())) {
            throw new IllegalStateException("Mã " + p.getMaPhieuGiam() + " không dành cho tài khoản này hoặc đã được dùng.");
        }
    }

    /** Kiểm tra + đánh dấu khách đã dùng phiếu cá nhân cho đơn này (atomic: 2 đơn cùng lúc chỉ 1 đơn qua). */
    @Transactional
    public void dung(PhieuGiamGia p, Integer idKhachHang, int idHoaDon) {
        if (!laCaNhan(p)) return;
        kiemTra(p, idKhachHang);
        int n = jdbc.update("UPDATE phieu_giam_gia_khach_hang SET da_dung = 1, id_hoa_don = ?, ngay_dung = SYSUTCDATETIME() "
                + "WHERE id_phieu_giam_gia = ? AND id_khach_hang = ? AND da_dung = 0", idHoaDon, p.getId(), idKhachHang);
        if (n == 0) throw new IllegalStateException("Mã " + p.getMaPhieuGiam() + " đã được dùng.");
    }

    /** Đơn bị hủy / hoàn: khách được dùng lại phiếu cá nhân đã dùng cho đơn đó. */
    @Transactional
    public void traLai(int idHoaDon) {
        jdbc.update("UPDATE phieu_giam_gia_khach_hang SET da_dung = 0, id_hoa_don = NULL, ngay_dung = NULL WHERE id_hoa_don = ?", idHoaDon);
    }

    /**
     * Gán phiếu cho danh sách khách (thêm mới / sửa phiếu): khách mới được thêm vào bảng gán + ví + thông báo; khách bị bỏ
     * chọn mà CHƯA dùng thì gỡ (khách đã dùng giữ nguyên). Trả về số khách còn chưa dùng = số lượng còn lại của phiếu.
     */
    @Transactional
    public int gan(PhieuGiamGia p, List<Integer> idKhach) {
        Set<Integer> moi = new LinkedHashSet<>(idKhach == null ? List.of() : idKhach);
        moi.remove(null);
        if (moi.isEmpty()) throw new IllegalArgumentException("Phiếu cá nhân phải chọn ít nhất 1 khách hàng nhận phiếu.");
        Set<Integer> cu = new LinkedHashSet<>(khachNhan(p.getId()));
        for (Integer k : cu) {
            if (!moi.contains(k)) {
                jdbc.update("DELETE FROM phieu_giam_gia_khach_hang WHERE id_phieu_giam_gia = ? AND id_khach_hang = ? AND da_dung = 0", p.getId(), k);
                jdbc.update("DELETE FROM vi_voucher WHERE id_phieu_giam_gia = ? AND id_khach_hang = ?", p.getId(), k);
            }
        }
        for (Integer k : moi) {
            if (cu.contains(k)) continue;
            Integer co = jdbc.queryForObject("SELECT COUNT(*) FROM khach_hang WHERE id_khach_hang = ? AND trang_thai_xoa = 0", Integer.class, k);
            if (co == null || co == 0) throw new IllegalArgumentException("Khách hàng " + k + " không tồn tại.");
            jdbc.update("INSERT INTO phieu_giam_gia_khach_hang (id_phieu_giam_gia, id_khach_hang, da_dung, ngay_tao) VALUES (?, ?, 0, SYSUTCDATETIME())", p.getId(), k);
            jdbc.update("IF NOT EXISTS (SELECT 1 FROM vi_voucher WHERE id_khach_hang = ? AND id_phieu_giam_gia = ?) "
                    + "INSERT INTO vi_voucher (id_khach_hang, id_phieu_giam_gia, ngay_luu) VALUES (?, ?, SYSUTCDATETIME())", k, p.getId(), k, p.getId());
            thongBao(p, k);
        }
        Integer conLai = jdbc.queryForObject("SELECT COUNT(*) FROM phieu_giam_gia_khach_hang WHERE id_phieu_giam_gia = ? AND da_dung = 0", Integer.class, p.getId());
        return conLai == null ? 0 : conLai;
    }

    private void thongBao(PhieuGiamGia p, int idKhach) {
        String tieuDe = "Bạn được tặng mã giảm giá " + p.getMaPhieuGiam();
        String noiDung = "BShoes tặng bạn mã " + p.getMaPhieuGiam() + " — " + p.getTenPhieuGiam()
                + ". Mã đã có trong Ví voucher, dùng được 1 lần đến hết " + ngay(p.getThoiGianKetThuc()) + ".";
        jdbc.update("INSERT INTO thong_bao (id_khach_hang, id_hoa_don, tieu_de, noi_dung, da_doc, ngay_tao) VALUES (?, NULL, ?, ?, 0, SYSUTCDATETIME())",
                idKhach, tieuDe, noiDung);
        List<String> mail = jdbc.queryForList("SELECT email FROM khach_hang WHERE id_khach_hang = ?", String.class, idKhach);
        String ten = jdbc.queryForObject("SELECT ten_khach_hang FROM khach_hang WHERE id_khach_hang = ?", String.class, idKhach);
        if (!mail.isEmpty() && StringUtils.hasText(mail.get(0)) && email != null) {
            String thu = "Xin chào " + (ten != null ? ten : "bạn") + ",\n\n" + noiDung + "\n\nXem ví voucher: " + frontendUrl + "/tai-khoan?tab=vi-voucher\n\nBShoes";
            String den = mail.get(0);
            ThongBaoService.sauKhiCommit(() -> email.gui(den, "[BShoes] " + tieuDe, thu));
        }
    }

    private static String ngay(Instant i) {
        return i == null ? "" : java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(GioVN.VN).format(i);
    }

    /** Một khách trong bảng chọn khách nhận phiếu. */
    /**
     * #199: thêm ngày đăng ký, hạng thành viên (cùng quy tắc DiemThuongService: chi tiêu đơn Hoàn thành 365 ngày) và
     * cờ hạn chế COD (BoomHangService) để form phiếu cá nhân chọn khách theo nhóm.
     */
    public record KhachNhanPhieu(int id, String ma, String ten, String sdt, String email, String ngaySinh,
                                 String ngayMuaGanNhat, int soDon, BigDecimal soTien,
                                 String ngayDangKy, String hang, boolean hanCheCod) { }

    /**
     * Danh sách khách (chưa xóa) kèm thống kê để chọn tặng phiếu: ngày mua gần nhất (mọi lúc), số đơn + số tiền đã tiêu
     * (đơn Hoàn thành) trong kỳ [tu, den) theo ngày giờ VN; tu / den null = mọi thời gian.
     */
    @Transactional(readOnly = true)
    public List<KhachNhanPhieu> khachChoChon(LocalDate tu, LocalDate den) {
        List<Object> ts = new ArrayList<>();
        String ky = "";
        if (tu != null && den != null) {
            ky = " AND h.ngay_tao >= ? AND h.ngay_tao < ?";
            Timestamp a = GioVN.dauNgay(tu), b = GioVN.dauNgay(den);
            ts.add(a); ts.add(b);
        }
        String sql = "SELECT k.id_khach_hang, k.ma_khach_hang, k.ten_khach_hang, k.so_dien_thoai, k.email, "
                + "CONVERT(char(10), k.ngay_sinh, 23), "
                + "(SELECT CONVERT(char(10), " + GioVN.vn("MAX(h2.ngay_tao)") + ", 23) FROM hoa_don h2 WHERE h2.id_khach_hang = k.id_khach_hang AND h2.trang_thai = 3), "
                + "(SELECT COUNT(*) FROM hoa_don h WHERE h.id_khach_hang = k.id_khach_hang AND h.trang_thai = 3" + ky + "), "
                + "(SELECT ISNULL(SUM(h.tong_tien_phai_tra), 0) FROM hoa_don h WHERE h.id_khach_hang = k.id_khach_hang AND h.trang_thai = 3" + ky + "), "
                + "CONVERT(char(10), " + GioVN.vn("k.ngay_tao_ma") + ", 23), "
                + "(SELECT ISNULL(SUM(h3.tong_tien_phai_tra), 0) FROM hoa_don h3 WHERE h3.id_khach_hang = k.id_khach_hang AND h3.trang_thai = 3 "
                + "AND h3.ngay_tao >= DATEADD(DAY, -365, SYSUTCDATETIME())) "
                + "FROM khach_hang k WHERE k.trang_thai_xoa = 0 ORDER BY k.id_khach_hang";
        List<Object> thamSo = new ArrayList<>(ts);
        thamSo.addAll(ts);
        List<KhachNhanPhieu> ds = jdbc.query(sql, (rs, i) -> new KhachNhanPhieu(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5),
                trim(rs.getString(6)), trim(rs.getString(7)), rs.getInt(8), rs.getBigDecimal(9),
                trim(rs.getString(10)), DiemThuongService.Hang.theoChiTieu(rs.getBigDecimal(11)).name(), false), thamSo.toArray());
        // hạn chế COD tính sau khi đọc xong danh sách (truy vấn riêng cho từng khách)
        if (boomHang == null) return ds;
        return ds.stream().map(k -> !boomHang.chanCod(k.id(), null) ? k : new KhachNhanPhieu(k.id(), k.ma(), k.ten(), k.sdt(), k.email(),
                k.ngaySinh(), k.ngayMuaGanNhat(), k.soDon(), k.soTien(), k.ngayDangKy(), k.hang(), true)).toList();
    }

    private static String trim(String s) {
        return s == null ? null : s.trim();
    }
}
