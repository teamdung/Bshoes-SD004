package com.vn.test.bshoes.service;

import java.security.SecureRandom;
import java.text.Normalizer;
import java.util.Collection;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * #159 UC-AD-13: tài khoản + mật khẩu nhân viên mới do hệ thống sinh.
 * Tài khoản = tên + chữ cái đầu của họ và tên đệm (không dấu, chữ thường) + số thứ tự 2 chữ số
 * theo từng gốc: Nguyễn Đình Dũng → dungnd01, người sau cùng gốc → dungnd02.
 */
public final class TaiKhoanNhanVien {

    // Bỏ các ký tự dễ nhầm (0 O 1 l I) để admin đọc / gõ lại không sai.
    private static final String HOA = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String THUONG = "abcdefghijkmnpqrstuvwxyz";
    private static final String SO = "23456789";
    private static final int DO_DAI_MAT_KHAU = 10;
    private static final SecureRandom NGAU_NHIEN = new SecureRandom();

    private TaiKhoanNhanVien() {}

    /** "Nguyễn Đình Dũng" → "dungnd"; chỉ một chữ → chính chữ đó. */
    public static String goc(String hoTen) {
        String khongDau = Normalizer.normalize(hoTen == null ? "" : hoTen, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replace('đ', 'd').replace('Đ', 'D')
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 ]", " ").trim();
        if (khongDau.isEmpty()) return "nv";
        String[] chu = khongDau.split("\\s+");
        StringBuilder g = new StringBuilder(chu[chu.length - 1]);
        for (int i = 0; i < chu.length - 1; i++) g.append(chu[i].charAt(0));
        return g.toString();
    }

    /** Gốc + (số lớn nhất đang có của gốc đó + 1), tối thiểu 2 chữ số. Tài khoản khác dạng bị bỏ qua. */
    public static String tiepTheo(String goc, Collection<String> taiKhoanCoSan) {
        Pattern p = Pattern.compile("^" + Pattern.quote(goc) + "(\\d{2,})$");
        int lonNhat = 0;
        for (String tk : taiKhoanCoSan) {
            Matcher m = p.matcher(tk == null ? "" : tk.toLowerCase(Locale.ROOT));
            if (m.matches()) lonNhat = Math.max(lonNhat, Integer.parseInt(m.group(1)));
        }
        return goc + String.format("%02d", lonNhat + 1);
    }

    /** Mật khẩu ngẫu nhiên 10 ký tự, luôn có chữ hoa, chữ thường và số. */
    public static String matKhau() {
        String tatCa = HOA + THUONG + SO;
        char[] mk = new char[DO_DAI_MAT_KHAU];
        mk[0] = HOA.charAt(NGAU_NHIEN.nextInt(HOA.length()));
        mk[1] = THUONG.charAt(NGAU_NHIEN.nextInt(THUONG.length()));
        mk[2] = SO.charAt(NGAU_NHIEN.nextInt(SO.length()));
        for (int i = 3; i < mk.length; i++) mk[i] = tatCa.charAt(NGAU_NHIEN.nextInt(tatCa.length()));
        for (int i = mk.length - 1; i > 0; i--) {          // xáo để 3 ký tự bắt buộc không luôn ở đầu
            int j = NGAU_NHIEN.nextInt(i + 1);
            char t = mk[i]; mk[i] = mk[j]; mk[j] = t;
        }
        return new String(mk);
    }
}
