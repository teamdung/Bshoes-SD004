package com.vn.test.bshoes.service.chat;

import java.math.BigDecimal;
import java.util.List;

/** #245: AI tư vấn phối giày (xem ảnh khách gửi, gợi ý mẫu thật của shop). Test thay bằng bản giả. */
public interface ThuGiayAi {

    /** Một tin trong lịch sử (cũ trước). anh: đường dẫn /api/uploads/thu-giay/... hoặc null. */
    record Tin(String nguoiGui, String noiDung, String anh) {
    }

    /** Thẻ sản phẩm gắn dưới câu trả lời. */
    record TheSanPham(int id, String ma, String ten, String thuongHieu, String anh, BigDecimal giaTu, BigDecimal giaGoc,
                      int phanTramGiam) {
    }

    record TraLoi(String noiDung, List<TheSanPham> sanPham) {
    }

    boolean dangBat();

    TraLoi traLoi(List<Tin> lichSu);
}
