package com.vn.test.bshoes.dto;

import lombok.Data;

import java.util.List;

/**
 * Yêu cầu tạo phiếu trả hàng / bảo hành. Khách chưa có đăng nhập (UC-TK-02),
 * nên khách xác thực bằng cặp mã hóa đơn + số điện thoại trên hóa đơn.
 */
@Data
public class TaoPhieuTraRequest {
    private String maHoaDon;
    private String soDienThoai;
    /** 0 = Trả hàng, 1 = Bảo hành */
    private Integer loaiPhieu;
    private List<Dong> dong;
    /** UC-AD-52: đường dẫn ảnh / video đã tải lên qua /api/tra-hang/khach/bang-chung. */
    private List<String> anh;
    private List<String> video;

    @Data
    public static class Dong {
        private Integer idHoaDonChiTiet;
        private Integer soLuong;
        private String lyDo;
    }
}
