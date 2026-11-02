package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.CuaHangDto;
import com.vn.test.bshoes.repository.CuaHangReader;
import com.vn.test.bshoes.repository.CuaHangReader.DieuKien;
import com.vn.test.bshoes.repository.CuaHangReader.DongAnh;
import com.vn.test.bshoes.repository.CuaHangReader.DongBienThe;
import com.vn.test.bshoes.repository.CuaHangReader.DongDanhGia;
import com.vn.test.bshoes.repository.CuaHangReader.DongLuaChon;
import com.vn.test.bshoes.repository.CuaHangReader.DongMau;
import com.vn.test.bshoes.repository.CuaHangReader.PhamVi;
import com.vn.test.bshoes.repository.CuaHangReader.SapXep;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.text.Collator;
import java.text.Normalizer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Trang chủ cửa hàng (UC-AD-78): lưới thẻ mẫu, khối hàng đặt trước, gợi ý tìm kiếm — server lọc,
 * gom và cắt trang ({@link CuaHangReader}), rồi chỉ bổ sung màu / size / ảnh / đánh giá cho các
 * mẫu của trang đang xem.
 */
@Service
public class CuaHangService {

    /** Số thẻ tối đa mỗi trang — chặn yêu cầu kéo cả kho một lần. */
    public static final int MOI_TRANG_TOI_DA = 48;
    public static final int GOI_Y_TOI_DA = 6;
    /** Số thương hiệu / loại giày tối đa trong gợi ý. */
    public static final int GOI_Y_NHOM_TOI_DA = 3;
    /** Số mẫu đã xem gần đây tối đa được tra một lần. */
    public static final int THEO_ID_TOI_DA = 50;

    private static final Collator VI = Collator.getInstance(Locale.forLanguageTag("vi"));

    private final CuaHangReader reader;

    public CuaHangService(CuaHangReader reader) {
        this.reader = reader;
    }

    /** Tham số lọc thô từ query string (ô trống = không lọc). */
    public record Loc(String phamVi, Integer danhMuc, String tuKhoa, String thuongHieu, String mau, String size,
                      BigDecimal giaTu, BigDecimal giaDen, String sapXep) {
    }

    @Transactional(readOnly = true)
    public CuaHangDto.Trang<CuaHangDto.TheMau> timMau(Loc loc, int trang, int moiTrang) {
        int n = Math.max(1, Math.min(MOI_TRANG_TOI_DA, moiTrang));
        int t = Math.max(1, trang);
        DieuKien d = dieuKien(loc, null);
        Instant bayGio = Instant.now();
        List<DongMau> dong = reader.timMau(d, (t - 1) * n, n, bayGio);
        if (dong.isEmpty() && t > 1) {
            // xin trang vượt quá trang cuối (link cũ, vừa đổi bộ lọc) → trả trang cuối thay vì trang trống
            long tong = reader.demMau(d, bayGio);
            if (tong == 0) return new CuaHangDto.Trang<>(List.of(), 0, 1, n);
            t = (int) ((tong + n - 1) / n);
            dong = reader.timMau(d, (t - 1) * n, n, bayGio);
        }
        long tong = dong.isEmpty() ? 0 : dong.get(0).tong();
        return new CuaHangDto.Trang<>(boSung(dong), tong, t, n);
    }

    /**
     * Gợi ý khi gõ: tối đa 6 mẫu (cả hàng đặt trước), tên bắt đầu bằng từ khóa đứng trước; cùng tối đa 3 thương hiệu
     * và 3 loại giày có tên chứa mọi từ của từ khóa (UC-AD-81). Dưới 2 ký tự thì không gợi ý.
     */
    @Transactional(readOnly = true)
    public CuaHangDto.GoiY goiY(String q) {
        List<String> tu = tachTu(q);
        if (String.join(" ", tu).length() < 2) return new CuaHangDto.GoiY(List.of(), List.of(), List.of());
        DieuKien d = new DieuKien(PhamVi.TAT_CA, null, tu, null, null, null, null, null, null, SapXep.TEN);
        return new CuaHangDto.GoiY(boSung(reader.timMau(d, 0, GOI_Y_TOI_DA, Instant.now())),
                nhomKhop(reader.thuongHieuBay(), tu), nhomKhop(reader.danhMucBay(), tu));
    }

    /** Thương hiệu / loại giày có tên (bỏ dấu) chứa mọi từ; tên bắt đầu bằng từ khóa trước, rồi nhiều mẫu trước. */
    static List<CuaHangDto.GoiYNhom> nhomKhop(List<CuaHangReader.DongNhom> ds, List<String> tu) {
        String dau = String.join(" ", tu);
        return ds.stream()
                .filter(x -> StringUtils.hasText(x.ten()))
                .filter(x -> { String t = String.join(" ", tachTu(x.ten())); return tu.stream().allMatch(t::contains); })
                .sorted(Comparator.comparing((CuaHangReader.DongNhom x) -> String.join(" ", tachTu(x.ten())).startsWith(dau) ? 0 : 1)
                        .thenComparing(x -> -x.soMau()).thenComparing(CuaHangReader.DongNhom::ten, VI))
                .limit(GOI_Y_NHOM_TOI_DA)
                .map(x -> new CuaHangDto.GoiYNhom(x.id(), x.ten(), x.soMau()))
                .toList();
    }

    /** Thẻ của các mẫu cho trước còn mua được (khối "Đã xem gần đây") — mẫu hết hàng / đã ẩn thì vắng. */
    @Transactional(readOnly = true)
    public List<CuaHangDto.TheMau> theoId(Collection<Integer> ids) {
        List<Integer> ds = ids == null ? List.of() : ids.stream().filter(Objects::nonNull).distinct().limit(THEO_ID_TOI_DA).toList();
        if (ds.isEmpty()) return List.of();
        DieuKien d = new DieuKien(PhamVi.DANG_BAN, null, null, null, null, null, null, null, ds, SapXep.BAN_CHAY);
        return boSung(reader.timMau(d, 0, ds.size(), Instant.now()));
    }

    /** Số mẫu theo danh mục + ảnh đại diện, lựa chọn bộ lọc của lưới và của khối đặt trước. */
    @Transactional(readOnly = true)
    public CuaHangDto.TongQuan tongQuan() {
        List<CuaHangReader.DongDanhMuc> dm = reader.danhMuc();
        Map<Integer, String> anhDau = anhDaiDien(dm.stream().map(CuaHangReader.DongDanhMuc::idSanPhamDau).collect(Collectors.toSet()));
        List<CuaHangDto.DanhMuc> danhMuc = dm.stream()
                .map(x -> new CuaHangDto.DanhMuc(x.idLoai(), x.soMau(), anhDau.get(x.idSanPhamDau())))
                .sorted(Comparator.comparing(CuaHangDto.DanhMuc::id)).toList();
        List<DongLuaChon> lc = reader.luaChon();
        return new CuaHangDto.TongQuan(danhMuc, luaChon(lc, x -> true), luaChon(lc, DongLuaChon::datTruoc), reader.soMauDatTruoc());
    }

    // ------------------------------------------------------------------ chuyển đổi

    /** Điều kiện SQL từ tham số thô; {@code ids} chỉ dùng nội bộ. */
    static DieuKien dieuKien(Loc loc, Collection<Integer> ids) {
        PhamVi pv = switch (rong(loc.phamVi()) == null ? "" : loc.phamVi()) {
            case "dat-truoc" -> PhamVi.DAT_TRUOC;
            case "dang-ban" -> PhamVi.DANG_BAN;
            case "tat-ca" -> PhamVi.TAT_CA;
            default -> PhamVi.LUOI;
        };
        SapXep sx = switch (rong(loc.sapXep()) == null ? "" : loc.sapXep()) {
            case "gia-tang", "asc" -> SapXep.GIA_TANG;
            case "gia-giam", "desc" -> SapXep.GIA_GIAM;
            case "giam-sau" -> SapXep.GIAM_SAU;
            case "sap-ve" -> SapXep.SAP_VE;
            default -> SapXep.BAN_CHAY;
        };
        return new DieuKien(pv, loc.danhMuc(), tachTu(loc.tuKhoa()), rong(loc.thuongHieu()), rong(loc.mau()), rong(loc.size()),
                khongAm(loc.giaTu()), khongAm(loc.giaDen()), ids, sx);
    }

    /** Bổ sung màu / size (mọi biến thể đang bày), ảnh của biến thể đại diện và đánh giá cho các mẫu của trang. */
    private List<CuaHangDto.TheMau> boSung(List<DongMau> dong) {
        if (dong.isEmpty()) return List.of();
        Set<Integer> ids = dong.stream().map(DongMau::idSanPham).collect(Collectors.toSet());
        Map<Integer, List<DongBienThe>> bt = reader.bienThe(ids).stream().collect(Collectors.groupingBy(DongBienThe::idSanPham));
        Map<Integer, List<DongAnh>> anh = reader.anh(ids).stream().collect(Collectors.groupingBy(DongAnh::idSanPham));
        Map<Integer, DongDanhGia> dg = reader.danhGia(ids).stream().collect(Collectors.toMap(DongDanhGia::idSanPham, x -> x));
        List<CuaHangDto.TheMau> kq = new ArrayList<>();
        for (DongMau m : dong) {
            List<DongBienThe> ds = bt.getOrDefault(m.idSanPham(), List.of());
            DongBienThe daiDien = ds.stream().filter(v -> v.id() == m.idDaiDien()).findFirst().orElse(ds.isEmpty() ? null : ds.get(0));
            DongDanhGia g = dg.get(m.idSanPham());
            kq.add(new CuaHangDto.TheMau(m.idSanPham(), m.maSanPham(), m.ten(), m.thuongHieu(), m.idLoai(), m.loai(),
                    anhBienThe(daiDien, anh.getOrDefault(m.idSanPham(), List.of())),
                    m.giaTu(), m.giaDen(), m.giaGoc(), m.nhieuGia(), m.phanTram(), m.phanTramToiDa(), m.tenChuongTrinh(),
                    m.coTheMua(), !m.coTheMua(), m.ngayCoHang(), m.daBan(),
                    ds.stream().map(DongBienThe::mau).filter(StringUtils::hasText).distinct().toList(),
                    sapXepSize(ds.stream().map(DongBienThe::size).filter(StringUtils::hasText).distinct().toList()),
                    g == null ? null : DanhGiaService.trungBinh(g.tongSao(), g.soLuot()), g == null ? 0 : g.soLuot()));
        }
        return kq;
    }

    /** Ảnh đại diện (biến thể mua được đầu tiên, không có thì biến thể đầu tiên) của từng mẫu. */
    private Map<Integer, String> anhDaiDien(Set<Integer> ids) {
        Map<Integer, List<DongBienThe>> bt = reader.bienThe(ids).stream().collect(Collectors.groupingBy(DongBienThe::idSanPham));
        Map<Integer, List<DongAnh>> anh = reader.anh(ids).stream().collect(Collectors.groupingBy(DongAnh::idSanPham));
        Map<Integer, String> kq = new java.util.HashMap<>();
        bt.forEach((id, ds) -> {
            DongBienThe v = ds.stream().filter(DongBienThe::muaDuoc).findFirst().orElse(ds.get(0));
            String a = anhBienThe(v, anh.getOrDefault(id, List.of()));
            if (a != null) kq.put(id, a);
        });
        return kq;
    }

    /** Ảnh riêng của biến thể; chưa có thì ảnh đúng màu trong thư viện, không có nữa thì ảnh đầu tiên (UC-AD-47). */
    static String anhBienThe(DongBienThe v, List<DongAnh> thuVien) {
        if (v != null && StringUtils.hasText(v.anh())) return v.anh();
        return thuVien.stream().filter(a -> v != null && a.idMau() != null && a.idMau().equals(v.idMau())).findFirst()
                .or(() -> thuVien.stream().findFirst()).map(DongAnh::duongDan).orElse(null);
    }

    private static CuaHangDto.LuaChon luaChon(List<DongLuaChon> ds, Predicate<DongLuaChon> loc) {
        java.util.function.Function<String, List<String>> lay = k -> sapXepGiaTri(ds.stream()
                .filter(x -> x.k().equals(k) && loc.test(x)).map(DongLuaChon::v).filter(StringUtils::hasText).distinct().toList());
        return new CuaHangDto.LuaChon(lay.apply("loai").stream().map(Integer::valueOf).sorted().toList(),
                lay.apply("th"), lay.apply("mau"), lay.apply("size"));
    }

    /** Size số theo giá trị (39 &lt; 40 &lt; 41.5), còn lại theo chữ. */
    static List<String> sapXepSize(List<String> ds) {
        return sapXepGiaTri(ds);
    }

    /** Như utils/catalog.uniqueValues: hai giá trị đều là số thì so theo số, ngược lại theo chữ tiếng Việt. */
    static List<String> sapXepGiaTri(List<String> ds) {
        List<String> kq = new ArrayList<>(new LinkedHashSet<>(ds));
        kq.sort((a, b) -> {
            Double x = so(a), y = so(b);
            return x != null && y != null ? Double.compare(x, y) : VI.compare(a, b);
        });
        return kq;
    }

    private static Double so(String s) {
        try { return Double.valueOf(s.trim()); } catch (NumberFormatException e) { return null; }
    }

    /** Như utils/timKiem.boDau: chữ thường, bỏ dấu tiếng Việt, đ → d; tách thành các từ. */
    static List<String> tachTu(String s) {
        if (s == null) return List.of();
        String t = Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replace('đ', 'd').trim();
        return t.isEmpty() ? List.of() : Arrays.stream(t.split("\\s+")).limit(8).toList();
    }

    private static String rong(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }

    private static BigDecimal khongAm(BigDecimal x) {
        return x == null || x.signum() < 0 ? null : x;
    }
}
