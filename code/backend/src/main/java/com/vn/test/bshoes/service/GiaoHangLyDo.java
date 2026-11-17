package com.vn.test.bshoes.service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** UC-AD-96: lý do giao thất bại cố định (khớp CK_lgh_ly_do trong sqlBshoes.sql) và luật số lần giao. */
public final class GiaoHangLyDo {
    public static final String KHONG_LIEN_LAC_DUOC = "KHONG_LIEN_LAC_DUOC";
    public static final String KHONG_NGHE_MAY = "KHONG_NGHE_MAY";
    public static final String HEN_NGAY_KHAC = "HEN_NGAY_KHAC";
    public static final String SAI_DIA_CHI = "SAI_DIA_CHI";
    public static final String TU_CHOI_NHAN = "TU_CHOI_NHAN";
    public static final String KHAC = "KHAC";

    /** Tối đa số lần giao; lần thất bại thứ 3 thì chuyển hoàn hàng. */
    public static final int TOI_DA_LAN_GIAO = 3;

    public static final Map<String, String> TEN = new LinkedHashMap<>();
    static {
        TEN.put(KHONG_LIEN_LAC_DUOC, "Không liên lạc được");
        TEN.put(KHONG_NGHE_MAY, "Không nghe máy");
        TEN.put(HEN_NGAY_KHAC, "Khách hẹn ngày khác");
        TEN.put(SAI_DIA_CHI, "Sai địa chỉ");
        TEN.put(TU_CHOI_NHAN, "Khách từ chối nhận");
        TEN.put(KHAC, "Khác");
    }

    /** UC-AD-99 / UC-MH-04: giao thất bại do lỗi khách (trừ phí ship khi hoàn tiền nếu bật chính sách; đếm boom hàng). */
    public static final Set<String> LOI_KHACH = Set.of(KHONG_LIEN_LAC_DUOC, KHONG_NGHE_MAY, TU_CHOI_NHAN);

    private GiaoHangLyDo() {}

    public static String ten(String ma) {
        return ma == null ? null : TEN.getOrDefault(ma, ma);
    }
}
