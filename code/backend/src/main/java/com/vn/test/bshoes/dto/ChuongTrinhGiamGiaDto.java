package com.vn.test.bshoes.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/** Chương trình giảm giá theo sản phẩm (UC-AD-25), dùng cho cả đọc lẫn tạo / sửa. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChuongTrinhGiamGiaDto {
    private Integer id;
    private String ma;
    private String ten;
    private Integer loai;            // 0 = %, 1 = số tiền
    private BigDecimal giaTri;
    private BigDecimal giamToiDa;
    private BigDecimal donToiThieu;
    private Integer soLuong;
    private String batDau;           // ISO-8601 (Instant.toString / input datetime)
    private String ketThuc;
    private Boolean trangThai;
    private Boolean dangHieuLuc;     // đang chạy lúc này (chỉ đọc)
    private Integer soBienThe;       // số biến thể đã gán (chỉ đọc)
    private List<BienThe> bienThes;  // chỉ có khi xem chi tiết

    /** Một biến thể đã gán vào chương trình. */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BienThe {
        private Integer id;                 // id_chuong_trinh_spct
        private Integer idSanPhamChiTiet;
        private String sku;
        private String ten;
        private BigDecimal giaGoc;
        private BigDecimal giaSauGiam;
        private Integer gioiHanSoLuong;
        private Integer soLuongDaBan;
        private Boolean trangThai;
    }
}
