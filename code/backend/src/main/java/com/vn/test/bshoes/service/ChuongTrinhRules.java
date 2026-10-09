package com.vn.test.bshoes.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

/**
 * Luật thuần của chương trình giảm giá theo sản phẩm (UC-AD-25), tách riêng để test không
 * cần CSDL.
 */
public final class ChuongTrinhRules {

    private ChuongTrinhRules() {
    }

    /** Chương trình đang chạy: bật, chưa xóa, now nằm trong [bắt đầu, kết thúc]. */
    public static boolean conHieuLuc(Boolean trangThai, Boolean trangThaiXoa, Instant batDau, Instant ketThuc, Instant now) {
        return Boolean.TRUE.equals(trangThai) && !Boolean.TRUE.equals(trangThaiXoa)
                && batDau != null && ketThuc != null && !now.isBefore(batDau) && !now.isAfter(ketThuc);
    }

    /**
     * Giá sau giảm của một biến thể. loai 0 = giảm % (có trần giamToiDa nếu > 0), 1 = giảm số
     * tiền. Làm tròn tới đồng (khớp dữ liệu mẫu: 15% của 2.790.000 = 2.371.500), không âm.
     */
    public static BigDecimal giaSauGiam(Integer loai, BigDecimal giaTri, BigDecimal giamToiDa, BigDecimal giaGoc) {
        BigDecimal goc = giaGoc == null ? BigDecimal.ZERO : giaGoc;
        BigDecimal gt = giaTri == null ? BigDecimal.ZERO : giaTri;
        BigDecimal giam = Integer.valueOf(0).equals(loai)
                ? goc.multiply(gt).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                : gt;
        if (giamToiDa != null && giamToiDa.signum() > 0 && giam.compareTo(giamToiDa) > 0) giam = giamToiDa;
        giam = giam.max(BigDecimal.ZERO).min(goc);
        return goc.subtract(giam).setScale(0, RoundingMode.HALF_UP);
    }

    /** Còn suất cho thêm soLuong đơn vị: gioiHan NULL = không giới hạn. */
    public static boolean conSuat(Integer gioiHan, Integer daBan, int soLuong) {
        int da = daBan == null ? 0 : daBan;
        return gioiHan == null || da + soLuong <= gioiHan;
    }

    /** Kiểm tra dữ liệu khi tạo / sửa chương trình; trả null nếu hợp lệ, không thì lý do. */
    public static String kiemTra(String ma, String ten, Integer loai, BigDecimal giaTri, Instant batDau, Instant ketThuc) {
        if (ma == null || ma.isBlank() || ma.trim().length() > 20) return "Mã chương trình bắt buộc, tối đa 20 ký tự.";
        if (ten == null || ten.isBlank()) return "Nhập tên chương trình.";
        if (loai == null || (loai != 0 && loai != 1)) return "Loại giảm giá phải là 0 (%) hoặc 1 (số tiền).";
        if (giaTri == null || giaTri.signum() <= 0) return "Giá trị giảm phải lớn hơn 0.";
        if (loai == 0 && giaTri.compareTo(BigDecimal.valueOf(100)) > 0) return "Giảm theo % không quá 100.";
        if (batDau == null || ketThuc == null || !ketThuc.isAfter(batDau)) return "Thời gian kết thúc phải sau thời gian bắt đầu.";
        return null;
    }
}
