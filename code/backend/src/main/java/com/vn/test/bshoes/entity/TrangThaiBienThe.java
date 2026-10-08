package com.vn.test.bshoes.entity;

/** Bộ mã san_pham_chi_tiet.trang_thai trong CSDL mới (CK_spct_trang_thai). */
public final class TrangThaiBienThe {
    public static final int NGUNG_BAN = 0;
    public static final int DANG_BAN = 1;
    public static final int HET_HANG = 2;
    public static final int DAT_TRUOC = 3;

    private TrangThaiBienThe() {
    }

    public static boolean hopLe(Integer t) {
        return t != null && t >= NGUNG_BAN && t <= DAT_TRUOC;
    }

    /** Còn bày bán (kể cả hết hàng / đặt trước), tức là không phải Ngừng bán. */
    public static boolean conBayBan(Integer t) {
        return t != null && t != NGUNG_BAN;
    }
}
