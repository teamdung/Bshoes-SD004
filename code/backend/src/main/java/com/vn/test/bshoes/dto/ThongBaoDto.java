package com.vn.test.bshoes.dto;

import java.time.Instant;

/** UC-AD-45: một thông báo trong chuông thông báo của khách. */
public record ThongBaoDto(Integer id, String tieuDe, String noiDung, boolean daDoc, Instant ngayTao,
                          Integer idHoaDon, String maHoaDon) {
}
