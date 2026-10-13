package com.vn.test.bshoes.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;

/**
 * Ghi tồn kho và thanh toán hoàn tiền cho module đổi trả bằng SQL thuần — cùng lý do
 * với TraHangHoaDonReader: entity SanPhamChiTiet / thanh toán thuộc module khác và
 * còn theo schema cũ.
 */
@Repository
public class TraHangKhoWriter {

    /** Phương thức mặc định khi hoàn tiền (phuong_thuc_thanh_toan.ma_phuong_thuc). */
    public static final String PTTT_HOAN_TIEN = "CASH";

    /** thanh_toan_hoa_don.trang_thai = Hoàn tiền */
    private static final int TT_THANH_TOAN_HOAN_TIEN = 3;

    private final JdbcTemplate jdbc;

    public TraHangKhoWriter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Trừ kho nguyên tử; false khi không đủ tồn (không trừ gì). */
    public boolean truTon(Integer idSanPhamChiTiet, int soLuong) {
        return jdbc.update("""
                UPDATE san_pham_chi_tiet SET so_luong_ton = so_luong_ton - ?, ngay_cap_nhat = GETDATE()
                WHERE id_san_pham_chi_tiet = ? AND so_luong_ton >= ?""",
                soLuong, idSanPhamChiTiet, soLuong) == 1;
    }

    public void congTon(Integer idSanPhamChiTiet, int soLuong) {
        int n = jdbc.update("""
                UPDATE san_pham_chi_tiet SET so_luong_ton = so_luong_ton + ?, ngay_cap_nhat = GETDATE()
                WHERE id_san_pham_chi_tiet = ?""", soLuong, idSanPhamChiTiet);
        if (n != 1) throw new IllegalStateException("Không tìm thấy biến thể " + idSanPhamChiTiet + " để nhập lại kho.");
    }

    /** Ghi một dòng thanh_toan_hoa_don trạng thái Hoàn tiền cho hóa đơn. */
    public void ghiHoanTien(Integer idHoaDon, BigDecimal soTien, String ghiChu, String nguoiTao) {
        int n = jdbc.update("""
                INSERT INTO thanh_toan_hoa_don (id_hoa_don, id_phuong_thuc_thanh_toan, so_tien, trang_thai, ghi_chu, nguoi_tao)
                SELECT ?, id_phuong_thuc_thanh_toan, ?, ?, ?, ? FROM phuong_thuc_thanh_toan WHERE ma_phuong_thuc = ?""",
                idHoaDon, soTien, TT_THANH_TOAN_HOAN_TIEN, ghiChu, nguoiTao, PTTT_HOAN_TIEN);
        if (n != 1) throw new IllegalStateException("Thiếu phương thức thanh toán " + PTTT_HOAN_TIEN + " để ghi hoàn tiền.");
    }
}
