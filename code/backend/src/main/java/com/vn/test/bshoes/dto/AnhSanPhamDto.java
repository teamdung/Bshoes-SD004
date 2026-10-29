package com.vn.test.bshoes.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Một ảnh của sản phẩm (UC-AD-47). mau null = ảnh chung cho mọi màu. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnhSanPhamDto {
    private Integer id;
    private String url;
    private String mau;       // tên màu (mau_sac.ten_mau_sac), null = ảnh chung
    private Integer thuTu;
}
