package com.vn.test.bshoes.service;

import java.util.List;

/** Khách tự hủy đơn (UC-AD-41): lý do chọn sẵn; "Khác" thì bắt buộc ghi rõ. */
public final class HuyDonRules {

    private HuyDonRules() {
    }

    public static final String KHAC = "Khác";
    public static final int DO_DAI_TOI_DA = 200;

    public static final List<String> LY_DO = List.of(
            "Đổi ý, không muốn mua nữa",
            "Đặt nhầm size / màu",
            "Muốn đổi địa chỉ nhận hàng",
            "Tìm được giá tốt hơn",
            KHAC);

    /**
     * Chuẩn hóa lý do gửi lên: phải là một lý do trong danh sách; "Khác" thì cần chiTiet
     * (≤ 200 ký tự) và trả về "Khác: <chi tiết>". Sai thì ném IllegalArgumentException.
     */
    public static String chuanHoa(String lyDo, String chiTiet) {
        String ld = lyDo == null ? "" : lyDo.trim();
        if (!LY_DO.contains(ld)) throw new IllegalArgumentException("Chọn lý do hủy đơn");
        String ct = chiTiet == null ? "" : chiTiet.trim();
        if (ct.length() > DO_DAI_TOI_DA) throw new IllegalArgumentException("Lý do tối đa " + DO_DAI_TOI_DA + " ký tự");
        if (KHAC.equals(ld)) {
            if (ct.isEmpty()) throw new IllegalArgumentException("Ghi rõ lý do hủy đơn");
            return KHAC + ": " + ct;
        }
        return ct.isEmpty() ? ld : ld + " — " + ct;
    }
}
