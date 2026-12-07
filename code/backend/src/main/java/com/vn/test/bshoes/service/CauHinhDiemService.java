package com.vn.test.bshoes.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * #221: cấu hình chương trình điểm thưởng (bảng cau_hinh_diem, 1 dòng). Trước đây nằm trong application.properties
 * (app.diem.*) và enum hạng; nay quản lý sửa ở màn Điểm thưởng. Bảng chưa có (DB cũ chưa chạy script) thì dùng mặc
 * định từ properties. Lưu xong áp ngay mốc + hệ số hạng ({@link DiemThuongService.Hang#apDung}).
 */
@Service
public class CauHinhDiemService {

    private static final Logger log = LoggerFactory.getLogger(CauHinhDiemService.class);

    public record CauHinhDiem(int phanTramTich, int giaTriDiem, int toiDaPhanTramDon, long nguongBac, long nguongVang,
                              BigDecimal heSoDong, BigDecimal heSoBac, BigDecimal heSoVang, int thangHetHan, int ngayBaoTruoc,
                              int diemSnDong, int diemSnBac, int diemSnVang, boolean guiEmail, String nguoiCapNhat, Instant ngayCapNhat) {
    }

    private final JdbcTemplate jdbc;
    private final CauHinhDiem macDinh;
    private volatile CauHinhDiem cache;
    private NhatKyThaoTacService nhatKy;

    public CauHinhDiemService(JdbcTemplate jdbc,
                              @Value("${app.diem.phan-tram-tich:1}") int phanTramTich,
                              @Value("${app.diem.gia-tri-diem:1000}") int giaTriDiem,
                              @Value("${app.diem.toi-da-phan-tram-don:50}") int toiDaPhanTram) {
        this.jdbc = jdbc;
        this.macDinh = new CauHinhDiem(phanTramTich, giaTriDiem, toiDaPhanTram, 5_000_000, 15_000_000,
                new BigDecimal("1.0"), new BigDecimal("1.5"), new BigDecimal("2.0"), 12, 30, 50, 100, 200, false, null, null);
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setNhatKy(NhatKyThaoTacService nhatKy) {
        this.nhatKy = nhatKy;
    }

    public CauHinhDiem lay() {
        CauHinhDiem c = cache;
        if (c == null) {
            c = docTuDb();
            cache = c;
            apDungHang(c);
        }
        return c;
    }

    /** Bỏ bộ nhớ đệm (test / sau khi sửa trực tiếp trong CSDL). */
    public void lamMoi() {
        cache = null;
    }

    private CauHinhDiem docTuDb() {
        try {
            List<CauHinhDiem> l = jdbc.query("SELECT * FROM cau_hinh_diem WHERE id = 1", (rs, i) -> new CauHinhDiem(
                    rs.getInt("phan_tram_tich"), rs.getInt("gia_tri_diem"), rs.getInt("toi_da_phan_tram_don"),
                    rs.getLong("nguong_bac"), rs.getLong("nguong_vang"),
                    rs.getBigDecimal("he_so_dong"), rs.getBigDecimal("he_so_bac"), rs.getBigDecimal("he_so_vang"),
                    rs.getInt("thang_het_han"), rs.getInt("ngay_bao_truoc"),
                    rs.getInt("diem_sn_dong"), rs.getInt("diem_sn_bac"), rs.getInt("diem_sn_vang"), rs.getBoolean("gui_email"),
                    rs.getString("nguoi_cap_nhat"), rs.getTimestamp("ngay_cap_nhat") == null ? null : rs.getTimestamp("ngay_cap_nhat").toInstant()));
            return l.isEmpty() ? macDinh : l.get(0);
        } catch (RuntimeException e) {
            log.warn("Chưa có bảng cau_hinh_diem — dùng cấu hình điểm mặc định ({})", e.getMessage());
            return macDinh;
        }
    }

    private static void apDungHang(CauHinhDiem c) {
        DiemThuongService.Hang.apDung(c.nguongBac(), c.nguongVang(), c.heSoDong().doubleValue(), c.heSoBac().doubleValue(),
                c.heSoVang().doubleValue());
    }

    static void kiemTra(CauHinhDiem c) {
        if (c.phanTramTich() < 0 || c.phanTramTich() > 20) throw new IllegalArgumentException("Tỉ lệ tích điểm từ 0 đến 20%.");
        if (c.giaTriDiem() < 100 || c.giaTriDiem() > 100_000) throw new IllegalArgumentException("Giá trị 1 điểm từ 100 đến 100.000 ₫.");
        if (c.toiDaPhanTramDon() < 0 || c.toiDaPhanTramDon() > 100) throw new IllegalArgumentException("Dùng điểm tối đa từ 0 đến 100% đơn.");
        if (c.nguongBac() <= 0 || c.nguongVang() <= c.nguongBac()) throw new IllegalArgumentException("Mốc hạng Vàng phải lớn hơn mốc hạng Bạc (và lớn hơn 0).");
        for (BigDecimal h : List.of(c.heSoDong(), c.heSoBac(), c.heSoVang())) {
            if (h == null || h.compareTo(BigDecimal.ZERO) < 0 || h.compareTo(BigDecimal.TEN) > 0) throw new IllegalArgumentException("Hệ số tích điểm từ 0 đến 10.");
        }
        if (c.heSoBac().compareTo(c.heSoDong()) < 0 || c.heSoVang().compareTo(c.heSoBac()) < 0) {
            throw new IllegalArgumentException("Hệ số hạng cao phải lớn hơn hoặc bằng hạng thấp.");
        }
        if (c.thangHetHan() < 1 || c.thangHetHan() > 60) throw new IllegalArgumentException("Thời hạn điểm từ 1 đến 60 tháng.");
        if (c.ngayBaoTruoc() < 0 || c.ngayBaoTruoc() > 90) throw new IllegalArgumentException("Báo trước từ 0 đến 90 ngày.");
        for (int d : new int[]{c.diemSnDong(), c.diemSnBac(), c.diemSnVang()}) {
            if (d < 0 || d > 100_000) throw new IllegalArgumentException("Điểm sinh nhật từ 0 đến 100.000.");
        }
    }

    @Transactional
    public CauHinhDiem luu(CauHinhDiem c, String nguoi) {
        kiemTra(c);
        CauHinhDiem cu = lay();
        jdbc.update("UPDATE cau_hinh_diem SET phan_tram_tich = ?, gia_tri_diem = ?, toi_da_phan_tram_don = ?, nguong_bac = ?, nguong_vang = ?, "
                        + "he_so_dong = ?, he_so_bac = ?, he_so_vang = ?, thang_het_han = ?, ngay_bao_truoc = ?, diem_sn_dong = ?, diem_sn_bac = ?, "
                        + "diem_sn_vang = ?, gui_email = ?, nguoi_cap_nhat = ?, ngay_cap_nhat = GETDATE() WHERE id = 1",
                c.phanTramTich(), c.giaTriDiem(), c.toiDaPhanTramDon(), c.nguongBac(), c.nguongVang(), c.heSoDong(), c.heSoBac(), c.heSoVang(),
                c.thangHetHan(), c.ngayBaoTruoc(), c.diemSnDong(), c.diemSnBac(), c.diemSnVang(), c.guiEmail(), nguoi);
        cache = null;
        CauHinhDiem moi = lay();
        if (nhatKy != null) {
            nhatKy.ghiLog(nguoi, "CAU_HINH_DIEM", "CAU_HINH", "DIEM_THUONG", tomTat(cu), tomTat(moi), "Sửa cấu hình điểm thưởng");
        }
        return moi;
    }

    private static String tomTat(CauHinhDiem c) {
        return "tích " + c.phanTramTich() + "%, 1 điểm = " + c.giaTriDiem() + "đ, tối đa " + c.toiDaPhanTramDon() + "%, Bạc " + c.nguongBac()
                + ", Vàng " + c.nguongVang() + ", hệ số " + c.heSoDong() + "/" + c.heSoBac() + "/" + c.heSoVang() + ", hết hạn "
                + c.thangHetHan() + " tháng, báo trước " + c.ngayBaoTruoc() + " ngày, sinh nhật " + c.diemSnDong() + "/" + c.diemSnBac()
                + "/" + c.diemSnVang() + ", email " + (c.guiEmail() ? "bật" : "tắt");
    }
}
