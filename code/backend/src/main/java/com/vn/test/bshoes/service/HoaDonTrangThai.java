package com.vn.test.bshoes.service;

/**
 * Bộ mã hoa_don.trang_thai / loai_hoa_don theo CSDL mới (code/sqlBshoes.sql).
 *
 * <p>Khác code cũ ở hai điểm dễ nhầm:
 * <ul>
 *   <li>Doanh thu chỉ cộng hóa đơn {@link #HOAN_THANH}. {@code loai_hoa_don} giờ là KÊNH
 *       bán (0 = POS, 1 = Online), không còn là cờ "đã thu tiền".</li>
 *   <li>Không còn trạng thái "Trả hàng" (5): đổi trả đi qua phieu_tra_hang.</li>
 * </ul>
 * Hóa đơn chờ ở quầy là {@link #CHO_XAC_NHAN} + {@link #POS}.
 */
public final class HoaDonTrangThai {

    public static final int CHO_XAC_NHAN = 0;
    public static final int DA_XAC_NHAN = 1;
    public static final int DANG_GIAO = 2;
    public static final int HOAN_THANH = 3;
    public static final int DA_HUY = 4;
    /** UC-AD-96 / UC-AD-98: giao thất bại, hàng đang về kho (chưa cộng tồn). */
    public static final int DANG_HOAN_HANG = 5;
    /** UC-AD-98: cửa hàng đã nhận lại hàng hoàn, đã cộng tồn — không tính doanh thu. */
    public static final int DA_HOAN_HANG = 6;
    /** UC-AD-99: đơn mua tại quầy giao thất bại, hàng giữ ở cửa hàng chờ khách đến lấy (chưa cộng tồn). */
    public static final int CHO_KHACH_LAY = 7;
    /** #188: Đã xác nhận → Đang xử lý (đóng gói) → Đang giao; vẫn hủy được. */
    public static final int DANG_XU_LY = 8;
    /** #188: shipper giao xong (đã thu COD) — chờ Hoàn thành (nhân viên / khách bấm, hoặc tự động sau N ngày). */
    public static final int DA_GIAO = 9;
    /** #196: COD không cọc, lúc nhân viên xác nhận thì tồn không đủ — chờ khách chọn Hủy đơn / Đợi hàng về (48 giờ). */
    public static final int CHO_KHACH_CHON = 10;
    /** #196: khách chọn đợi — tồn đủ lại thì đơn quay về Chờ xác nhận để nhân viên xác nhận lại. */
    public static final int DOI_HANG_VE = 11;

    public static final boolean POS = false;
    public static final boolean ONLINE = true;

    private HoaDonTrangThai() {}

    public static String label(Integer trangThai) {
        if (trangThai == null) return "Khác";
        return switch (trangThai) {
            case CHO_XAC_NHAN -> "Chờ xác nhận";
            case DA_XAC_NHAN -> "Đã xác nhận";
            case DANG_GIAO -> "Đang giao";
            case HOAN_THANH -> "Hoàn thành";
            case DA_HUY -> "Đã hủy";
            case DANG_HOAN_HANG -> "Đang hoàn hàng";
            case DA_HOAN_HANG -> "Đã hoàn hàng";
            case CHO_KHACH_LAY -> "Chờ khách lấy";
            case DANG_XU_LY -> "Đang xử lý";
            case DA_GIAO -> "Đã giao";
            case CHO_KHACH_CHON -> "Thiếu hàng - chờ khách chọn";
            case DOI_HANG_VE -> "Đợi hàng về";
            default -> "Khác";
        };
    }
}
