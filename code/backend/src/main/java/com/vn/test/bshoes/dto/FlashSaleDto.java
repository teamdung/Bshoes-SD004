package com.vn.test.bshoes.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Khối Flash Sale ở trang chủ (UC-AD-55): chương trình đang / sắp chạy và hàng trong đó. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FlashSaleDto {
    /** Giờ server lúc trả lời — client tính đồng hồ đếm ngược theo độ lệch với giờ máy. */
    private Instant gioServer;
    private List<ChuongTrinh> chuongTrinh;

    @Data
    @NoArgsConstructor
    public static class ChuongTrinh {
        private Integer id;
        private String ma;
        private String ten;
        private Instant batDau;
        private Instant ketThuc;
        private boolean dangChay;          // false = sắp chạy (chưa tới giờ bắt đầu)
        private Integer phanTramToiDa;     // % giảm lớn nhất trong chương trình — cho banner
        private List<Hang> hang;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Hang {
        private Integer idSanPhamChiTiet;
        private Integer idSanPham;
        private String maSanPham;
        private String ten;
        private String mau;
        private String size;
        private String imageUrl;
        private BigDecimal giaGoc;
        private BigDecimal giaSauGiam;
        private Integer phanTram;
        private Integer gioiHan;           // null = không giới hạn suất
        private Integer daBan;
        private Integer conLai;            // null khi không giới hạn
        private Integer ton;               // tồn kho của biến thể
    }
}
