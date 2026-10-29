package com.vn.test.bshoes.dto;

/** Thông tin người mua khách yêu cầu ghi trên hóa đơn điện tử (UC-AD-67). */
public record LapHoaDonDienTuRequest(String tenDonVi, String maSoThue, String diaChi, String email) {}
