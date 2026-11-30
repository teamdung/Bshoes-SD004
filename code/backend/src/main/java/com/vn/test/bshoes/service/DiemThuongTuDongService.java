package com.vn.test.bshoes.service;

import com.vn.test.bshoes.entity.LichSuDiem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * #221: việc tự động của điểm thưởng — chạy mỗi giờ, chạy lại không cộng / trừ trùng.
 * <ul>
 *   <li>Hết hạn: ví điểm hết hạn khi {@code thangHetHan} tháng không có đơn Hoàn thành (mốc: {@link DiemThuongService#mocHoatDong}).</li>
 *   <li>Báo trước {@code ngayBaoTruoc} ngày (chuông + email nếu bật) — mỗi mốc hoạt động chỉ báo một lần.</li>
 *   <li>Sinh nhật: khách sinh tháng hiện tại (giờ VN) chưa nhận quà năm nay → cộng điểm theo hạng, báo khách.</li>
 * </ul>
 */
@Service
public class DiemThuongTuDongService {

    private static final Logger log = LoggerFactory.getLogger(DiemThuongTuDongService.class);
    private static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final JdbcTemplate jdbc;
    private final DiemThuongService diem;
    private final CauHinhDiemService cauHinh;
    private final ThongBaoService thongBao;

    public DiemThuongTuDongService(JdbcTemplate jdbc, DiemThuongService diem, CauHinhDiemService cauHinh, ThongBaoService thongBao) {
        this.jdbc = jdbc;
        this.diem = diem;
        this.cauHinh = cauHinh;
        this.thongBao = thongBao;
    }

    @Scheduled(fixedDelayString = "${bshoes.diem.quet-ms:3600000}", initialDelayString = "${bshoes.diem.quet-tre-ms:60000}")
    public void quet() {
        Instant bayGio = Instant.now();
        try {
            int h = hetHan(bayGio), b = baoSapHetHan(bayGio), s = sinhNhat(bayGio);
            if (h + b + s > 0) log.info("Điểm thưởng tự động: {} ví hết hạn, {} báo sắp hết hạn, {} quà sinh nhật", h, b, s);
        } catch (RuntimeException e) {
            log.warn("Điểm thưởng tự động lỗi: {}", e.toString());
        }
    }

    private List<Integer> khachCoDiem() {
        return jdbc.queryForList("SELECT id_khach_hang FROM khach_hang WHERE trang_thai_xoa = 0 AND diem_tich_luy > 0", Integer.class);
    }

    private static String ngayVN(Instant t) {
        return t.atZone(DiemThuongService.VN).format(NGAY);
    }

    /** Ví quá hạn → trừ hết điểm (HET_HAN), báo khách. */
    public int hetHan(Instant bayGio) {
        var c = cauHinh.lay();
        int n = 0;
        for (Integer id : khachCoDiem()) {
            Instant han = diem.hanDiem(id);
            if (han == null || bayGio.isBefore(han)) continue;
            Integer co = jdbc.queryForObject("SELECT diem_tich_luy FROM khach_hang WHERE id_khach_hang = ?", Integer.class, id);
            if (co == null || co <= 0) continue;
            diem.ghiKhongDon(id, -co, LichSuDiem.HET_HAN, "Ví điểm hết hạn: " + c.thangHetHan() + " tháng không có đơn hoàn thành");
            thongBao.ghiKhach(id, "Điểm thưởng đã hết hạn",
                    co + " điểm thưởng của bạn đã hết hạn ngày " + ngayVN(han) + " vì " + c.thangHetHan()
                            + " tháng không có đơn hàng hoàn thành.", c.guiEmail());
            n++;
        }
        return n;
    }

    /** Còn ≤ {@code ngayBaoTruoc} ngày là hết hạn → báo một lần cho mỗi mốc hoạt động. */
    public int baoSapHetHan(Instant bayGio) {
        var c = cauHinh.lay();
        int n = 0;
        for (Integer id : khachCoDiem()) {
            Instant moc = diem.mocHoatDong(id);
            Instant han = diem.hanDiem(id);
            if (moc == null || han == null || !bayGio.isBefore(han) || bayGio.isBefore(han.minus(Duration.ofDays(c.ngayBaoTruoc())))) continue;
            var mocGiay = DiemThuongQlService.thamSo(moc.truncatedTo(java.time.temporal.ChronoUnit.SECONDS));   // cột DATETIME làm tròn 3ms → so theo giây
            int capNhat = jdbc.update("UPDATE khach_hang SET bao_het_han_diem_moc = ? WHERE id_khach_hang = ? "
                    + "AND (bao_het_han_diem_moc IS NULL OR bao_het_han_diem_moc <> ?)", mocGiay, id, mocGiay);
            if (capNhat == 0) continue;   // đã báo cho mốc này
            Integer co = jdbc.queryForObject("SELECT diem_tich_luy FROM khach_hang WHERE id_khach_hang = ?", Integer.class, id);
            thongBao.ghiKhach(id, "Điểm thưởng sắp hết hạn",
                    co + " điểm thưởng của bạn sẽ hết hạn ngày " + ngayVN(han) + ". Có đơn hàng hoàn thành trước ngày này để giữ điểm, "
                            + "hoặc dùng điểm để giảm giá cho đơn tiếp theo.", c.guiEmail());
            n++;
        }
        return n;
    }

    /** Khách sinh tháng hiện tại (giờ VN) chưa nhận quà năm nay → cộng điểm theo hạng. */
    public int sinhNhat(Instant bayGio) {
        var c = cauHinh.lay();
        LocalDate homNay = bayGio.atZone(DiemThuongService.VN).toLocalDate();
        List<Integer> ds = jdbc.queryForList("SELECT k.id_khach_hang FROM khach_hang k WHERE k.trang_thai_xoa = 0 AND k.trang_thai = 1 "
                + "AND k.ngay_sinh IS NOT NULL AND MONTH(k.ngay_sinh) = ? AND NOT EXISTS (SELECT 1 FROM lich_su_diem l "
                + "WHERE l.id_khach_hang = k.id_khach_hang AND l.loai = 'SINH_NHAT' AND YEAR(DATEADD(HOUR, 7, l.ngay_tao)) = ?)",
                Integer.class, homNay.getMonthValue(), homNay.getYear());
        int n = 0;
        for (Integer id : ds) {
            DiemThuongService.Hang hang = diem.hangHienTai(id);
            int qua = switch (hang) { case VANG -> c.diemSnVang(); case BAC -> c.diemSnBac(); default -> c.diemSnDong(); };
            if (qua <= 0) continue;
            diem.ghiKhongDon(id, qua, LichSuDiem.SINH_NHAT, "Quà sinh nhật " + homNay.getYear() + " — hạng " + hang.ten);
            thongBao.ghiKhach(id, "Chúc mừng sinh nhật! Tặng bạn " + qua + " điểm",
                    "BShoes chúc mừng sinh nhật bạn! Tặng bạn " + qua + " điểm thưởng (hạng " + hang.ten + ") — mỗi điểm trừ "
                            + c.giaTriDiem() + "đ khi mua hàng.", c.guiEmail());
            n++;
        }
        return n;
    }
}
