package com.vn.test.bshoes.service.chat;

/** #247: tạo ảnh "đi thử" — ghép đôi giày (ảnh sản phẩm) vào ảnh khách. Test thay bằng bản giả. */
public interface TaoAnhThuGiay {

    /** Ảnh đầu vào / đầu ra: nội dung + kiểu (image/jpeg, image/png, image/webp). */
    record Anh(byte[] noiDung, String kieu) {
    }

    boolean dangBat();

    /** Trả ảnh đã ghép; không tạo được (bộ lọc an toàn, không thấy chân / giày…) → IllegalStateException kèm lý do dễ hiểu. */
    Anh tao(Anh anhKhach, Anh anhGiay, String tenGiay);
}
