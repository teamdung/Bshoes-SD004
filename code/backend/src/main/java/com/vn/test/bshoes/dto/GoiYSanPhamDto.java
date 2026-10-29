package com.vn.test.bshoes.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/** Gợi ý ở trang chi tiết (UC-AD-59): sản phẩm tương tự và thường được mua cùng. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GoiYSanPhamDto {
    private List<The> tuongTu;
    private List<The> muaCung;

    /** Thẻ sản phẩm gọn cho hàng cuộn ngang. */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class The {
        private Integer id;
        private String ma;
        private String ten;
        private String thuongHieu;
        private String imageUrl;
        private BigDecimal giaTu;
        private BigDecimal giaDen;
        private Integer soDonMuaCung;   // chỉ có ở "thường được mua cùng"
    }
}
