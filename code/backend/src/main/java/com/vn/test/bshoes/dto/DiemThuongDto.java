package com.vn.test.bshoes.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** UC-AD-60: điểm, hạng và lịch sử điểm của một khách (tab Điểm thưởng, ô dùng điểm). */
public record DiemThuongDto(
        int diem,
        String maHang,
        String tenHang,
        double heSoTich,
        BigDecimal chiTieu12Thang,
        String hangKe,              // null khi đã hạng cao nhất
        BigDecimal conThieuLenHang,
        int giaTriDiem,             // 1 điểm = ? ₫ khi dùng
        int phanTramTich,           // % giá trị đơn được quy ra điểm (trước hệ số hạng)
        int toiDaPhanTramDon,       // dùng điểm tối đa ?% tiền hàng
        List<MucHang> cacHang,
        List<Dong> lichSu,
        Instant hanDiem,            // #221: ví điểm hết hạn lúc này nếu không có đơn Hoàn thành mới (null: không có điểm)
        int thangHetHan) {

    public record MucHang(String ma, String ten, long tuChiTieu, double heSoTich) {}

    public record Dong(int soDiem, String loai, String ghiChu, Instant ngayTao, String maHoaDon) {}
}
