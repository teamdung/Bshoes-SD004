package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.BaoCaoKinhDoanhDto;
import com.vn.test.bshoes.dto.BaoCaoKinhDoanhDto.BanCham;
import com.vn.test.bshoes.dto.BaoCaoKinhDoanhDto.Ky;
import com.vn.test.bshoes.dto.BaoCaoKinhDoanhDto.TiLeHuy;
import com.vn.test.bshoes.dto.BaoCaoKinhDoanhDto.TonKho;
import com.vn.test.bshoes.dto.BaoCaoKinhDoanhDto.TraLyDo;
import com.vn.test.bshoes.dto.BaoCaoKinhDoanhDto.TraSanPham;
import com.vn.test.bshoes.repository.BaoCaoKinhDoanhReader;
import com.vn.test.bshoes.repository.BaoCaoKinhDoanhReader.DongHuy;
import com.vn.test.bshoes.repository.BaoCaoKinhDoanhReader.DongLyDo;
import com.vn.test.bshoes.repository.BaoCaoKinhDoanhReader.DongTien;
import com.vn.test.bshoes.repository.BaoCaoKinhDoanhReader.DongTon;
import com.vn.test.bshoes.repository.BaoCaoKinhDoanhReader.DongTra;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Báo cáo kinh doanh UC-AD-65. Phần ghép số liệu là hàm tĩnh để test không cần CSDL. */
@Service
public class BaoCaoKinhDoanhService {

    public static final String KHONG_LY_DO = "Không ghi lý do";
    public static final int SO_BAN_CHAM = 20;

    private final BaoCaoKinhDoanhReader reader;

    public BaoCaoKinhDoanhService(BaoCaoKinhDoanhReader reader) {
        this.reader = reader;
    }

    public BaoCaoKinhDoanhDto baoCao(LocalDate tuNgay, LocalDate denNgay, String nhom, LocalDate homNay) {
        if (tuNgay.isAfter(denNgay)) throw new IllegalArgumentException("Từ ngày phải trước hoặc bằng đến ngày.");
        boolean theoThang = "thang".equals(nhom);
        // #181: ngày theo giờ VN; CSDL lưu UTC nên mốc nửa đêm VN đổi sang UTC
        Timestamp tu = com.vn.test.bshoes.repository.GioVN.dauNgay(tuNgay);
        Timestamp den = com.vn.test.bshoes.repository.GioVN.dauNgay(denNgay.plusDays(1));
        List<Ky> theoKy = gopKy(reader.doanhThu(tu, den, theoThang), reader.hoanTra(tu, den, theoThang));
        List<DongTon> ton = reader.tonKho(tu, den);
        return new BaoCaoKinhDoanhDto(tuNgay, denNgay, theoThang ? "thang" : "ngay", theoKy, tong(theoKy),
                tiLeHuy(reader.huy(tu, den)), traTheoSanPham(reader.traTheoSanPham(tu, den)),
                traTheoLyDo(reader.traTheoLyDo(tu, den)), banCham(ton, homNay, SO_BAN_CHAM), tonKho(ton),
                reader.giaoThatBai(tu, den));
    }

    /** Ghép doanh thu và tiền hoàn theo kỳ; mỗi kênh trừ tiền hoàn của chính kênh đó. */
    public static List<Ky> gopKy(List<DongTien> doanhThu, List<DongTien> hoanTra) {
        Map<String, BigDecimal[]> tien = new TreeMap<>();      // [tqGop, onGop, tqHoan, onHoan]
        Map<String, int[]> soDon = new TreeMap<>();
        for (DongTien d : doanhThu) {
            tien.computeIfAbsent(d.ky(), k -> zeros())[d.online() ? 1 : 0] = nz(d.tien());
            soDon.computeIfAbsent(d.ky(), k -> new int[2])[d.online() ? 1 : 0] = d.soDon();
        }
        for (DongTien d : hoanTra) {
            tien.computeIfAbsent(d.ky(), k -> zeros())[d.online() ? 3 : 2] = nz(d.tien());
        }
        List<Ky> out = new ArrayList<>();
        tien.forEach((ky, t) -> {
            int[] n = soDon.getOrDefault(ky, new int[2]);
            BigDecimal tq = t[0].subtract(t[2]), on = t[1].subtract(t[3]);
            out.add(new Ky(ky, tq, on, t[0].add(t[1]), t[2].add(t[3]), tq.add(on), n[0], n[1]));
        });
        return out;
    }

    public static Ky tong(List<Ky> ds) {
        BigDecimal tq = BigDecimal.ZERO, on = BigDecimal.ZERO, gop = BigDecimal.ZERO, hoan = BigDecimal.ZERO;
        int nTq = 0, nOn = 0;
        for (Ky k : ds) {
            tq = tq.add(k.taiQuay()); on = on.add(k.online()); gop = gop.add(k.doanhThu()); hoan = hoan.add(k.hoanTra());
            nTq += k.soDonTaiQuay(); nOn += k.soDonOnline();
        }
        return new Ky("Tổng", tq, on, gop, hoan, tq.add(on), nTq, nOn);
    }

    /** Tỉ lệ hủy từng kênh rồi dòng "Tất cả"; kênh không có đơn vẫn hiện với tỉ lệ 0. */
    public static List<TiLeHuy> tiLeHuy(List<DongHuy> rows) {
        int[] tq = new int[2], on = new int[2];
        for (DongHuy r : rows) {
            int[] a = r.online() ? on : tq;
            a[0] += r.soDon(); a[1] += r.soHuy();
        }
        return List.of(huy("Tại quầy", tq[0], tq[1]), huy("Online", on[0], on[1]),
                huy("Tất cả", tq[0] + on[0], tq[1] + on[1]));
    }

    public static List<TraSanPham> traTheoSanPham(List<DongTra> rows) {
        return rows.stream()
                .map(r -> new TraSanPham(r.tenSanPham(), r.daBan(), r.daTra(), tiLe(r.daTra(), r.daBan())))
                .sorted(Comparator.comparingDouble(TraSanPham::tiLe).reversed()
                        .thenComparing(Comparator.comparingInt(TraSanPham::daTra).reversed())
                        .thenComparing(TraSanPham::tenSanPham))
                .toList();
    }

    /** Gộp lý do rỗng vào "Không ghi lý do", nhiều trả nhất lên đầu. */
    public static List<TraLyDo> traTheoLyDo(List<DongLyDo> rows) {
        Map<String, int[]> m = new TreeMap<>();
        for (DongLyDo r : rows) {
            int[] a = m.computeIfAbsent(r.lyDo() == null || r.lyDo().isBlank() ? KHONG_LY_DO : r.lyDo().trim(), k -> new int[2]);
            a[0] += r.soLuong(); a[1] += r.soPhieu();
        }
        return m.entrySet().stream().map(e -> new TraLyDo(e.getKey(), e.getValue()[0], e.getValue()[1]))
                .sorted(Comparator.comparingInt(TraLyDo::soLuong).reversed().thenComparing(TraLyDo::lyDo))
                .toList();
    }

    /**
     * Bán chậm: còn tồn, bán ít trong kỳ. Xếp theo số bán tăng dần, rồi số ngày chưa bán giảm
     * dần (chưa bán bao giờ thì tính từ ngày tạo biến thể).
     */
    public static List<BanCham> banCham(List<DongTon> rows, LocalDate homNay, int gioiHan) {
        return rows.stream().filter(r -> r.ton() > 0).map(r -> {
                    LocalDate moc = r.ngayBanCuoi() != null ? r.ngayBanCuoi() : r.ngayTao();
                    long ngay = moc == null ? 0 : Math.max(0, ChronoUnit.DAYS.between(moc, homNay));
                    return new BanCham(r.id(), r.sku(), r.ten(), r.mau(), r.size(), r.ton(), r.daBan(), r.ngayBanCuoi(),
                            ngay, nz(r.donGia()).multiply(BigDecimal.valueOf(r.ton())));
                })
                .sorted(Comparator.comparingInt(BanCham::daBan)
                        .thenComparing(Comparator.comparingLong(BanCham::soNgayChuaBan).reversed())
                        .thenComparing(Comparator.comparing(BanCham::giaTriTon).reversed()))
                .limit(gioiHan).toList();
    }

    public static TonKho tonKho(List<DongTon> rows) {
        int sl = 0, thieu = 0;
        BigDecimal ban = BigDecimal.ZERO, nhap = BigDecimal.ZERO;
        for (DongTon r : rows) {
            if (r.ton() <= 0) continue;
            BigDecimal n = BigDecimal.valueOf(r.ton());
            sl += r.ton();
            ban = ban.add(nz(r.donGia()).multiply(n));
            if (r.giaNhap() == null) thieu++; else nhap = nhap.add(r.giaNhap().multiply(n));
        }
        return new TonKho(sl, ban, nhap, thieu);
    }

    private static TiLeHuy huy(String kenh, int soDon, int soHuy) {
        return new TiLeHuy(kenh, soDon, soHuy, tiLe(soHuy, soDon));
    }

    /** Phần trăm làm tròn 1 chữ số; mẫu 0 thì 0. */
    static double tiLe(int tu, int mau) {
        return mau == 0 ? 0 : Math.round(tu * 1000.0 / mau) / 10.0;
    }

    private static BigDecimal[] zeros() {
        return new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO};
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
