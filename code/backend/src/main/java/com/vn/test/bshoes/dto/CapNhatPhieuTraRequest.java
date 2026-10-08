package com.vn.test.bshoes.dto;

import lombok.Data;

/** Body cho các bước nhân viên xử lý phiếu trả hàng / bảo hành; mỗi bước dùng các trường của mình. */
@Data
public class CapNhatPhieuTraRequest {
    /** Kiểm tra (UC-DT-04): sản phẩm có đạt điều kiện trả / bảo hành không. */
    private Boolean datDieuKien;
    private String ghiChu;
}
