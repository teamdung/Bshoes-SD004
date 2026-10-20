package com.vn.test.bshoes.entity;

/** Bộ mã dat_truoc.trang_thai trong CSDL mới (CK_dat_truoc_trang_thai). */
public final class TrangThaiDatTruoc {
    public static final int DANG_CHO = 0;
    public static final int DA_THONG_BAO = 1;
    public static final int DA_CHUYEN_DON = 2;
    public static final int HUY = 3;

    private static final String[] TEN = {"Chờ hàng về", "Đã báo khách", "Đã tạo đơn", "Đã hủy"};

    private TrangThaiDatTruoc() {
    }

    public static boolean hopLe(Integer t) {
        return t != null && t >= DANG_CHO && t <= HUY;
    }

    public static String ten(Integer t) {
        return hopLe(t) ? TEN[t] : null;
    }
}
