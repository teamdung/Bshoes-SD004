package com.vn.test.bshoes.dto;

/**
 * Một mốc trên dòng thời gian đơn hàng cho khách (UC-AD-50). Không chứa tên nhân viên hay ghi
 * chú nội bộ — chỉ nhãn dành cho khách.
 *
 * @param thoiGian Instant ISO
 * @param loai     "trang-thai" | "thanh-toan" | "doi-tra"
 */
public record MocThoiGianDto(String thoiGian, String loai, String tieuDe, String moTa) {
}
