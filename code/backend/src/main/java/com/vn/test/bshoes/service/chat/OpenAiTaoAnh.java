package com.vn.test.bshoes.service.chat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * #247: tạo ảnh đi thử bằng OpenAI GPT Image (mặc định gpt-image-2.6-sunburst — sửa ảnh chi tiết) qua
 * POST /v1/images/edits: 2 ảnh đầu vào (ảnh khách, ảnh giày) dạng data URL base64 + yêu cầu. Ảnh trả về ở
 * data[0].b64_json. Khóa: biến môi trường OPENAI_API_KEY (bshoes.thu-giay.anh.api-key). Tổ chức OpenAI cần được
 * xác minh (Organization Verification) mới dùng được GPT Image.
 */
@Service
public class OpenAiTaoAnh implements TaoAnhThuGiay {

    private static final Logger log = LoggerFactory.getLogger(OpenAiTaoAnh.class);
    static final String LOI_CHUNG = "Chưa tạo được ảnh thử lúc này. Bạn thử lại sau ít phút, hoặc gửi một ảnh khác rõ hơn nhé.";
    static final String LOI_AN_TOAN = "Ảnh này không tạo được ảnh thử. Bạn gửi ảnh khác thấy rõ bàn chân hoặc cả người (đủ sáng, không bị che) nhé.";

    static final String YEU_CAU = """
            Virtual try-on for a shoe shop. Image 1 is the customer's photo. Image 2 is the product photo of the shoe "%s".
            Edit image 1 so the person is wearing exactly the shoes from image 2 (same model, colors, materials, logos and details), \
            replacing any shoes they currently wear. If image 1 only shows feet, put the shoes on those feet.
            Keep everything else in image 1 unchanged: the person, face, body, clothing, pose, background, lighting and framing. \
            Photorealistic, with correct size, perspective and shadows for the feet. Do not add text or other objects.""";

    private final String apiKey;
    private final String model;
    private final String chatLuong;
    private final JsonMapper json;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();

    public OpenAiTaoAnh(@Value("${bshoes.thu-giay.anh.api-key:}") String apiKey,
                        @Value("${bshoes.thu-giay.anh.model:gpt-image-2.6-sunburst}") String model,
                        @Value("${bshoes.thu-giay.anh.chat-luong:medium}") String chatLuong,
                        JsonMapper json) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model;
        this.chatLuong = chatLuong;
        this.json = json;
    }

    @Override
    public boolean dangBat() {
        return !apiKey.isEmpty();
    }

    static Map<String, Object> phanAnh(Anh a) {
        return Map.of("image_url", "data:" + a.kieu() + ";base64," + Base64.getEncoder().encodeToString(a.noiDung()));
    }

    /** Thân yêu cầu JSON gửi /v1/images/edits. */
    Map<String, Object> than(Anh anhKhach, Anh anhGiay, String tenGiay) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("model", model);
        b.put("images", List.of(phanAnh(anhKhach), phanAnh(anhGiay)));
        b.put("prompt", YEU_CAU.formatted(tenGiay == null ? "" : tenGiay.replace("\"", "'")));
        b.put("size", "auto");
        b.put("quality", chatLuong);
        b.put("output_format", "jpeg");
        b.put("n", 1);
        return b;
    }

    @Override
    public Anh tao(Anh anhKhach, Anh anhGiay, String tenGiay) {
        HttpRequest req = HttpRequest.newBuilder(URI.create("https://api.openai.com/v1/images/edits"))
                .timeout(Duration.ofSeconds(150))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(than(anhKhach, anhGiay, tenGiay))))
                .build();
        HttpResponse<String> res;
        try {
            res = http.send(req, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            log.warn("OpenAI tạo ảnh lỗi mạng: {}", e.toString());
            throw new IllegalStateException(LOI_CHUNG);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(LOI_CHUNG);
        }
        if (res.statusCode() / 100 != 2) {
            String body = res.body() == null ? "" : res.body();
            log.warn("OpenAI tạo ảnh HTTP {}: {}", res.statusCode(), body.length() > 600 ? body.substring(0, 600) : body);
            throw new IllegalStateException(body.contains("moderation_blocked") || body.contains("safety") ? LOI_AN_TOAN : LOI_CHUNG);
        }
        return docAnh(json.readTree(res.body()));
    }

    /** data[0].b64_json → ảnh JPEG; không có → lỗi dễ hiểu. */
    static Anh docAnh(JsonNode goc) {
        String data = goc.path("data").path(0).path("b64_json").asString("");
        if (data.isEmpty()) {
            log.warn("OpenAI không trả ảnh");
            throw new IllegalStateException(LOI_CHUNG);
        }
        String dinhDang = goc.path("output_format").asString("jpeg");
        return new Anh(Base64.getDecoder().decode(data), "image/" + ("jpg".equals(dinhDang) ? "jpeg" : dinhDang));
    }
}
