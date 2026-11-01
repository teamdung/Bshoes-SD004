package com.vn.test.bshoes.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

/**
 * Server-side validity rules for a phiếu giảm giá, kept pure so they can be
 * unit-tested without a database.
 *
 * These are the rules the POS uses to LIST vouchers (PhieuGiamGiaRepository
 * .findDangHieuLuc, which replaced view_phieu_giam_gia_hoat_dong — the new schema
 * no longer has that view). Until now nothing re-checked them when
 * a voucher was actually APPLIED: HoaDonServiceImpl.thanhToan() looked the id up
 * with findById() and discounted with it, so an expired, disabled, soft-deleted
 * or fully-used voucher still worked if its id was posted directly.
 */
public final class VoucherRules {

    /** loai_giam_gia: 0 = %, 1 = số tiền, 2 = miễn phí vận chuyển (UC-AD-54). */
    public static final int LOAI_FREESHIP = 2;

    private VoucherRules() {
    }

    public static boolean laFreeship(Integer loai) {
        return Integer.valueOf(LOAI_FREESHIP).equals(loai);
    }

    /**
     * Mã freeship (UC-AD-54): số tiền giảm vào phí ship — tối đa {@code giaTri} (0 / null = miễn
     * toàn bộ), không vượt phí ship, 0 khi tiền hàng chưa đạt đơn tối thiểu.
     */
    public static BigDecimal tinhGiamShip(BigDecimal giaTri, BigDecimal donToiThieu, BigDecimal tienHang, BigDecimal phiShip) {
        BigDecimal ship = phiShip == null ? BigDecimal.ZERO : phiShip.max(BigDecimal.ZERO);
        BigDecimal tong = tienHang == null ? BigDecimal.ZERO : tienHang;
        if (ship.signum() == 0) return BigDecimal.ZERO;
        if (donToiThieu != null && tong.compareTo(donToiThieu) < 0) return BigDecimal.ZERO;
        BigDecimal giam = giaTri == null || giaTri.signum() <= 0 ? ship : giaTri.min(ship);
        return giam.setScale(0, RoundingMode.HALF_UP);
    }

    /**
     * @return null when the voucher may be used, otherwise a message explaining
     *         why it may not (safe to show to the cashier).
     */
    public static String validate(Boolean trangThai, Boolean trangThaiXoa,
                                  Instant batDau, Instant ketThuc,
                                  Integer soLuong, Instant now) {
        if (Boolean.TRUE.equals(trangThaiXoa)) {
            return "Phiếu giảm giá đã bị xoá.";
        }
        if (!Boolean.TRUE.equals(trangThai)) {
            return "Phiếu giảm giá đang bị tắt.";
        }
        if (batDau != null && now.isBefore(batDau)) {
            return "Phiếu giảm giá chưa đến ngày áp dụng.";
        }
        if (ketThuc != null && now.isAfter(ketThuc)) {
            return "Phiếu giảm giá đã hết hạn.";
        }
        if (soLuong != null && soLuong <= 0) {
            return "Phiếu giảm giá đã hết lượt sử dụng.";
        }
        return null;
    }

    /**
     * Số tiền giảm của phiếu cho một tổng tiền. CSDL mới không còn hàm
     * dbo.tinh_tien_giam_gia nên tính ở đây; PHẢI khớp frontend utils/voucher.js để quầy
     * hiển thị đúng số tiền server ghi nhận.
     *
     * @param loai 0 = giảm %, 1 = giảm số tiền
     * @param giamToiDa null hoặc 0 = không giới hạn
     * @return đã làm tròn đồng, không âm, không vượt tổng
     */
    public static BigDecimal tinhGiam(Integer loai, BigDecimal giaTri, BigDecimal donToiThieu,
                                      BigDecimal giamToiDa, BigDecimal tong) {
        BigDecimal tongTien = tong == null ? BigDecimal.ZERO : tong;
        if (tongTien.signum() <= 0 || laFreeship(loai)) return BigDecimal.ZERO;   // freeship giảm phí ship, không giảm tiền hàng
        if (donToiThieu != null && tongTien.compareTo(donToiThieu) < 0) return BigDecimal.ZERO;
        BigDecimal gt = giaTri == null ? BigDecimal.ZERO : giaTri;
        BigDecimal giam = Integer.valueOf(0).equals(loai)
                ? tongTien.multiply(gt).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                : gt;
        if (giamToiDa != null && giamToiDa.signum() > 0 && giam.compareTo(giamToiDa) > 0) {
            giam = giamToiDa;
        }
        giam = giam.max(BigDecimal.ZERO).min(tongTien);
        return giam.setScale(0, RoundingMode.HALF_UP);
    }
}
