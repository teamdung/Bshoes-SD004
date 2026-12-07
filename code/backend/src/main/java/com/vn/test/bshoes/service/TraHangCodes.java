package com.vn.test.bshoes.service;

import java.util.Map;

/**
 * Bộ mã của module trả hàng — đúng các CHECK constraint và comment
 * trong sqlBshoes.sql (bảng phieu_tra_hang, san_pham_tra_ve).
 */
public final class TraHangCodes {

    private TraHangCodes() {
    }

    // phieu_tra_hang.loai_phieu — chỉ còn loại Trả hàng
    public static final int LOAI_TRA_HANG = 0;

    // phieu_tra_hang.trang_thai
    public static final int TT_CHO_KIEM_TRA = 0;
    public static final int TT_CHO_DUYET = 1;
    public static final int TT_HOP_LE = 2;
    public static final int TT_TU_CHOI = 3;
    public static final int TT_HOAN_TAT = 4;
    /** #241: khách tự hủy khi còn Chờ kiểm tra / Chờ duyệt. */
    public static final int TT_KHACH_HUY = 5;

    // phieu_tra_hang.hinh_thuc_xu_ly
    public static final int XL_TRA_LAI_KHACH = 0;
    public static final int XL_DOI_MOI = 1;
    public static final int XL_HOAN_TIEN = 2;

    // san_pham_tra_ve.trang_thai
    public static final int SPTV_CHO_KIEM_TRA = 0;
    public static final int SPTV_NHAP_LAI_KHO = 1;
    public static final int SPTV_TRA_NHA_MAY = 2;

    /** hoa_don.trang_thai = Hoàn thành — chỉ đơn này mới được yêu cầu trả hàng. */
    public static final int HOA_DON_HOAN_THANH = 3;

    /** Thời hạn đổi trả (ngày) tính từ ngày mua — chính sách "Đổi trả 30 ngày" ở storefront. */
    public static final int HAN_TRA_HANG_NGAY = 30;

    public static final Map<Integer, String> TRANG_THAI = Map.of(
            TT_CHO_KIEM_TRA, "Chờ kiểm tra",
            TT_CHO_DUYET, "Chờ duyệt",
            TT_HOP_LE, "Hợp lệ",
            TT_TU_CHOI, "Từ chối",
            TT_HOAN_TAT, "Hoàn tất",
            TT_KHACH_HUY, "Khách đã hủy");

    public static final Map<Integer, String> HINH_THUC = Map.of(
            XL_TRA_LAI_KHACH, "Trả lại khách",
            XL_DOI_MOI, "Đổi mới",
            XL_HOAN_TIEN, "Hoàn tiền");

    public static final Map<Integer, String> SPTV_TRANG_THAI = Map.of(
            SPTV_CHO_KIEM_TRA, "Chờ kiểm tra",
            SPTV_NHAP_LAI_KHO, "Nhập lại kho",
            SPTV_TRA_NHA_MAY, "Trả nhà máy");

    public static String maPhieu(int id) {
        return "PT" + String.format("%05d", id);
    }
}
