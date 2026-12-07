package com.vn.test.bshoes.dto;

import lombok.Data;

import java.util.List;

/**
 * #261 (TC-BH-08-01): nhân viên nhập CSV yêu cầu trả hàng (ví dụ khách gửi qua điện thoại / mang hàng ra quầy).
 * Mỗi dòng một sản phẩm; các dòng cùng mã hóa đơn gộp thành một phiếu. Áp dụng đủ luật như khách tự gửi:
 * đơn Hoàn thành, còn hạn, lý do chọn sẵn, có ảnh bằng chứng.
 */
@Data
public class NhapPhieuTraCsvRequest {
    private List<Dong> dong;

    @Data
    public static class Dong {
        private String maHoaDon;
        private String sku;
        private Integer soLuong;
        private String lyDo;
        /** Đường dẫn ảnh bằng chứng (đã tải lên), nhiều ảnh cách nhau bằng "|". */
        private String anh;
    }

    /** Kết quả từng hóa đơn: maPhieu khi tạo được, loi khi không. */
    public record KetQua(String maHoaDon, String maPhieu, String loi) { }
}
