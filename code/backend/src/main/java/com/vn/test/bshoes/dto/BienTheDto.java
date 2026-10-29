package com.vn.test.bshoes.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BienTheDto {
    private Integer id;
    private String ma;            // SKU (san_pham_chi_tiet.sku), do server sinh
    private String mau;
    private String size;
    private Integer ton;
    private Integer tonToiThieu;  // ngưỡng "sắp hết" của biến thể (UC-AD-58)
    private BigDecimal gia;       // giá bán (don_gia)
    private BigDecimal giaNhap;   // giá vốn (gia_nhap, có thể null) — cho báo cáo ROI
    private String imageUrl;
    /** 0 Ngừng bán, 1 Đang bán, 2 Hết hàng, 3 Đặt trước (TrangThaiBienThe). */
    private Integer trangThai;
    private LocalDate ngayDuKienRaMat;
    private LocalDate ngayDuKienCoHang;

    /**
     * Tên sản phẩm cha. Chỉ điền ở danh sách thùng rác (findRecycle) — ở đó biến thể
     * đứng một mình nên chỉ thấy mã/màu/cỡ thì không biết là của sản phẩm nào. Các
     * đường đọc khác để null có chủ ý: điền nó sẽ deref proxy LAZY idSanPham cho từng
     * dòng, tức là N+1 truy vấn trên đúng những endpoint nóng nhất.
     */
    private String tenSanPham;
}
