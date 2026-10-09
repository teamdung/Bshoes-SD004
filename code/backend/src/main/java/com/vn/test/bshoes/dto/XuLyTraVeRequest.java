package com.vn.test.bshoes.dto;

import lombok.Data;

/** UC-DT-06: 1 = Nhập lại kho, 2 = Trả nhà máy. */
@Data
public class XuLyTraVeRequest {
    private Integer trangThai;
    private String ghiChu;
}
