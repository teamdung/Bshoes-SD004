package com.vn.test.bshoes.service.chat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** #247: yêu cầu gửi OpenAI /v1/images/edits và đọc ảnh trả về; chưa có khóa → tắt. */
class OpenAiTaoAnhTest {

    static final JsonMapper J = JsonMapper.builder().build();

    @Test
    @DisplayName("2 ảnh đầu vào dạng data URL theo thứ tự ảnh khách → ảnh giày; tên giày trong yêu cầu; JPEG, chất lượng cấu hình")
    void than() {
        OpenAiTaoAnh o = new OpenAiTaoAnh("k", "gpt-image-2.6-sunburst", "medium", J);
        Map<String, Object> b = o.than(new TaoAnhThuGiay.Anh(new byte[]{1, 2, 3}, "image/jpeg"),
                new TaoAnhThuGiay.Anh(new byte[]{4}, "image/webp"), "Nike \"Air\"");
        assertThat(b.get("model")).isEqualTo("gpt-image-2.6-sunburst");
        assertThat(b.get("images")).isEqualTo(List.of(Map.of("image_url", "data:image/jpeg;base64,AQID"), Map.of("image_url", "data:image/webp;base64,BA==")));
        assertThat((String) b.get("prompt")).contains("\"Nike 'Air'\"");
        assertThat(b).containsEntry("quality", "medium").containsEntry("output_format", "jpeg").containsEntry("n", 1);
    }

    @Test
    @DisplayName("Đọc data[0].b64_json; không có ảnh → lỗi dễ hiểu")
    void docAnh() {
        TaoAnhThuGiay.Anh a = OpenAiTaoAnh.docAnh(J.readTree("{\"data\":[{\"b64_json\":\"/9j/\"}],\"output_format\":\"jpeg\"}"));
        assertThat(a.kieu()).isEqualTo("image/jpeg");
        assertThat(a.noiDung()).containsExactly(0xFF - 256, 0xD8 - 256, 0xFF - 256);
        assertThatThrownBy(() -> OpenAiTaoAnh.docAnh(J.readTree("{\"data\":[]}"))).hasMessage(OpenAiTaoAnh.LOI_CHUNG);
    }

    @Test
    @DisplayName("Chưa có khóa → tắt")
    void dangBat() {
        assertThat(new OpenAiTaoAnh("", "m", "medium", J).dangBat()).isFalse();
        assertThat(new OpenAiTaoAnh("k", "m", "medium", J).dangBat()).isTrue();
    }
}
