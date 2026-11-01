package com.vn.test.bshoes.service;

import com.vn.test.bshoes.entity.CauHinh;
import com.vn.test.bshoes.repository.CauHinhRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Kênh hỗ trợ khách (UC-AD-61): hotline, Zalo OA, Messenger — lưu ở bảng cau_hinh, sửa ở màn
 * Hệ thống, storefront đọc để hiện nút hỗ trợ nổi. Kênh để trống thì không hiện.
 */
@Service
public class HoTroService {

    static final String HIEN = "ho_tro.hien";
    static final String HOTLINE = "ho_tro.hotline";
    static final String ZALO = "ho_tro.zalo";
    static final String MESSENGER = "ho_tro.messenger";

    static final Pattern SO_DIEN_THOAI = Pattern.compile("^(0|\\+84)\\d{8,10}$");
    static final Pattern LINK_ZALO = Pattern.compile("^https://(zalo\\.me|oa\\.zalo\\.me)/[\\w./?=&-]+$");
    static final Pattern LINK_MESSENGER = Pattern.compile("^https://(m\\.me|www\\.messenger\\.com|messenger\\.com)/[\\w./?=&-]+$");

    /** hotline lưu dạng chữ số liền (vd 0901000000); hotlineTel dùng cho liên kết tel:. */
    public record HoTro(boolean hien, String hotline, String hotlineTel, String zalo, String messenger) {
    }

    public record HoTroRequest(Boolean hien, String hotline, String zalo, String messenger) {
    }

    private final CauHinhRepository repo;
    private final Clock clock;

    public HoTroService(CauHinhRepository repo, Clock clock) {
        this.repo = repo;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public HoTro lay() {
        Map<String, String> m = new HashMap<>();
        repo.findByKhoaStartingWith("ho_tro.").forEach(c -> m.put(c.getKhoa(), c.getGiaTri()));
        String hotline = trong(m.get(HOTLINE));
        return new HoTro(!"0".equals(m.get(HIEN)), hotline, tel(hotline), trong(m.get(ZALO)), trong(m.get(MESSENGER)));
    }

    @Transactional
    public HoTro luu(HoTroRequest req, String nhanVien) {
        if (req == null) throw new IllegalArgumentException("Thiếu dữ liệu cấu hình.");
        String hotline = chuanHotline(req.hotline());
        String zalo = trong(req.zalo());
        String messenger = trong(req.messenger());
        if (zalo != null && !LINK_ZALO.matcher(zalo).matches()) {
            throw new IllegalArgumentException("Link Zalo phải dạng https://zalo.me/<số hoặc mã OA>.");
        }
        if (messenger != null && !LINK_MESSENGER.matcher(messenger).matches()) {
            throw new IllegalArgumentException("Link Messenger phải dạng https://m.me/<tên trang>.");
        }
        ghi(HIEN, Boolean.FALSE.equals(req.hien()) ? "0" : "1", nhanVien);
        ghi(HOTLINE, hotline, nhanVien);
        ghi(ZALO, zalo, nhanVien);
        ghi(MESSENGER, messenger, nhanVien);
        return lay();
    }

    /** "0901 000 000" / "0901.000.000" → "0901000000"; rỗng → null; sai định dạng → lỗi. */
    static String chuanHotline(String s) {
        String t = trong(s);
        if (t == null) return null;
        String so = t.replaceAll("[\\s.\\-()]", "");
        if (!SO_DIEN_THOAI.matcher(so).matches()) throw new IllegalArgumentException("Hotline không hợp lệ (vd 0901 000 000).");
        return so;
    }

    /** 0901000000 → +84901000000 (liên kết tel: quốc tế); null giữ null. */
    static String tel(String hotline) {
        if (hotline == null) return null;
        return hotline.startsWith("0") ? "+84" + hotline.substring(1) : hotline;
    }

    private static String trong(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private void ghi(String khoa, String giaTri, String nhanVien) {
        CauHinh c = repo.findById(khoa).orElseGet(() -> {
            CauHinh moi = new CauHinh();
            moi.setKhoa(khoa);
            return moi;
        });
        c.setGiaTri(giaTri);
        c.setNguoiCapNhat(nhanVien);
        c.setNgayCapNhat(Instant.now(clock));
        repo.save(c);
    }
}
