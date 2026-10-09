package com.vn.test.bshoes.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Hóa đơn khách tra cứu để chọn dòng cần trả / bảo hành. */
@Data
public class HoaDonTraHangDto {
    private Integer id;
    private String ma;
    private String ngayMua;
    private String tenKhach;
    /** false khi đơn chưa hoàn thành — SPA hiển thị lý do thay vì form. */
    private boolean duocYeuCau;
    private String lyDoKhongDuoc;
    private List<Dong> dong = new ArrayList<>();

    @Data
    public static class Dong {
        private Integer idHoaDonChiTiet;
        private String sku;
        private String tenSanPham;
        private BigDecimal donGia;
        private Integer soLuong;
        /** Số lượng còn được yêu cầu (đã trừ phần nằm trong phiếu khác). */
        private Integer conLai;
        private Integer thoiHanBaoHanhThang;
        private String hanBaoHanh;
        private String hanTraHang;
    }
}
