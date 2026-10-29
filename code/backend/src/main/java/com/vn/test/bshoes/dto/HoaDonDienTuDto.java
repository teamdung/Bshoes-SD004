package com.vn.test.bshoes.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Hóa đơn điện tử mô phỏng (UC-AD-67) để xem / in / tra cứu. Dòng hàng đọc từ hóa đơn gốc;
 * số tiền thuế là số đã chốt lúc lập. trangThai phản ánh hóa đơn gốc sau đó (đã trả hàng...).
 */
public record HoaDonDienTuDto(
        boolean moPhong,
        String maTraCuu,
        String kyHieu,
        int soHoaDon,
        String ngayLap,
        String maHoaDon,
        NguoiBan nguoiBan,
        String tenDonVi,
        String maSoThue,
        String diaChi,
        String email,
        String trangThaiEmail,
        List<Dong> dong,
        BigDecimal tongTienHang,
        BigDecimal tienGiamGia,
        BigDecimal phiShip,
        BigDecimal tienTruocThue,
        int thueSuat,
        BigDecimal tienThue,
        BigDecimal tongThanhToan,
        String trangThai,
        BigDecimal tienDaHoan,
        boolean khopHoaDonGoc) {

    public record Dong(int stt, String tenHang, String sku, String donViTinh, int soLuong, BigDecimal donGia, BigDecimal thanhTien) {}

    public record NguoiBan(String ten, String maSoThue, String diaChi) {}
}
