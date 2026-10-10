package com.vn.test.bshoes.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** Dashboard summary tiles. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ThongKeTongQuanDto {
    private BigDecimal doanhThu;       // total paid revenue
    private BigDecimal loiNhuan;       // profit = revenue - cost of goods
    private BigDecimal doanhThuThang;  // paid revenue in the current calendar month
    private Integer soDon;             // total invoices
    private Integer donThanhCong;      // trang_thai = 3 (Hoàn thành)
    private Integer donCho;            // trang_thai = 0 (Chờ xác nhận)
    private Integer donHuy;            // trang_thai = 4 (Đã hủy)
    private Integer soSanPhamBan;      // units sold across completed invoices
    /** false khi còn hàng đã bán chưa có giá nhập: lợi nhuận chỉ là ước tính (UC-AD-22). */
    private Boolean giaVonDayDu;
}
