package com.vn.test.bshoes.service.chat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * #245: Thử giày cùng BShoes — lưu lịch sử + thẻ sản phẩm, giới hạn tin / ảnh mỗi ngày, xóa cuộc trò chuyện không trả
 * lại lượt, ảnh tự xóa sau 30 ngày. AI giả (không gọi Claude).
 * Chạy: ./mvnw test -Dtest=ThuGiayDbIT -Dbshoes.it=true -Dbshoes.it.db=BShoes_IT
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${bshoes.it.url:jdbc:sqlserver://localhost:1433;databaseName=${bshoes.it.db:BShoes_IT};encrypt=true;trustServerCertificate=true}",
        "spring.datasource.hikari.initialization-fail-timeout=1"
})
@EnabledIfSystemProperty(named = "bshoes.it", matches = "true")
@Transactional
class ThuGiayDbIT {

    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;
    @TempDir Path tmp;

    /** AI giả: ghi lại lịch sử nhận được, trả 1 thẻ. */
    static class AiGia implements ThuGiayAi {
        final List<List<Tin>> daNhan = new ArrayList<>();
        public boolean dangBat() { return true; }
        public TraLoi traLoi(List<Tin> lichSu) {
            daNhan.add(lichSu);
            return new TraLoi("Bộ này hợp sneaker trắng.", List.of(new TheSanPham(1, "SP1", "Giày thử", "Nike", "/api/uploads/sp-test.jpg",
                    new BigDecimal("1000000"), null, 0)));
        }
    }

    /** #247: tạo ảnh giả — trả PNG, hoặc ném lỗi khi loi = true; ghi lại tên giày nhận được. */
    static class TaoAnhGia implements TaoAnhThuGiay {
        boolean loi;
        final List<String> daGoi = new ArrayList<>();
        public boolean dangBat() { return true; }
        public Anh tao(Anh khach, Anh giay, String ten) {
            daGoi.add(ten + "|" + khach.kieu() + "|" + giay.kieu());
            if (loi) throw new IllegalStateException(OpenAiTaoAnh.LOI_AN_TOAN);
            return new Anh(PNG, "image/png");
        }
    }

    static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D};
    static final byte[] JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10, 'J', 'F', 'I', 'F', 0, 1, 1};

    AiGia ai;
    TaoAnhGia taoAnh;
    Instant luc = Instant.parse("2026-12-10T03:00:00Z");   // 10h sáng VN
    ThuGiayService sv;
    int khach;

    ThuGiayService tao(Instant t) {
        return new ThuGiayService(jdbc, ai, taoAnh, json, Clock.fixed(t, ZoneOffset.UTC), tmp.toString(), "http://localhost:5173");
    }

    @BeforeEach
    void chuanBi() {
        ai = new AiGia();
        taoAnh = new TaoAnhGia();
        sv = tao(luc);
        jdbc.update("INSERT INTO khach_hang (ma_khach_hang, ten_khach_hang, so_dien_thoai, email) VALUES ('T245A', N'Khách thử giày', '0924500001', 'T245A@example.invalid')");
        khach = jdbc.queryForObject("SELECT id_khach_hang FROM khach_hang WHERE ma_khach_hang = 'T245A'", Integer.class);
        sv.luuCauHinh(new ThuGiayService.CauHinh(3, 1, 2), "TEST");
    }

    @Test
    @DisplayName("Gửi chữ + ảnh → lưu ảnh, AI nhận lịch sử có ảnh, câu trả lời kèm thẻ; xem lại đủ; lượt giảm")
    void guiVaXemLai() {
        ThuGiayService.KetQuaGui kq = sv.gui(khach, "Tìm giày hợp bộ này", JPG);
        assertThat(kq.khach().anh()).startsWith("/api/uploads/thu-giay/").endsWith(".jpg");
        assertThat(Files.exists(tmp.resolve("thu-giay").resolve(kq.khach().anh().substring(kq.khach().anh().lastIndexOf('/') + 1)))).isTrue();
        assertThat(ai.daNhan.get(0)).singleElement().satisfies(t -> {
            assertThat(t.nguoiGui()).isEqualTo("KHACH");
            assertThat(t.anh()).isEqualTo(kq.khach().anh());
        });
        assertThat(kq.ai().sanPham()).extracting(ThuGiayAi.TheSanPham::ten).containsExactly("Giày thử");
        assertThat(kq.luot()).isEqualTo(new ThuGiayService.Luot(3, 2, 1, 0, 2, 2));

        ThuGiayService.CuocThuGiay c = sv.cuoc(khach);
        assertThat(c.tin()).extracting(ThuGiayService.Tin::nguoiGui).containsExactly("KHACH", "AI");
        assertThat(c.tin().get(1).sanPham()).hasSize(1);   // thẻ đọc lại từ JSON
    }

    @Test
    @DisplayName("Hết ảnh / hết tin trong ngày → báo lỗi; sang ngày mới (giờ VN) có lượt lại")
    void gioiHan() {
        assertThatThrownBy(() -> sv.gui(khach, " ", null)).hasMessageContaining("Nhập tin nhắn");
        assertThatThrownBy(() -> sv.gui(khach, "x", new byte[]{1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12})).hasMessageContaining("JPG");
        sv.gui(khach, "", JPG);
        assertThatThrownBy(() -> sv.gui(khach, "ảnh nữa", JPG)).hasMessageContaining("đủ 1 ảnh");
        sv.gui(khach, "chữ 1", null);
        sv.gui(khach, "chữ 2", null);
        assertThatThrownBy(() -> sv.gui(khach, "chữ 3", null)).hasMessageContaining("hết 3 tin");
        // 17h UTC = 0h VN hôm sau
        assertThat(tao(Instant.parse("2026-12-10T17:00:00Z")).luot(khach)).isEqualTo(new ThuGiayService.Luot(3, 3, 1, 1, 2, 2));
    }

    @Test
    @DisplayName("Xóa cuộc trò chuyện: ẩn hết, xóa file ảnh, không trả lại lượt hôm nay")
    void xoa() {
        String anh = sv.gui(khach, "a", JPG).khach().anh();
        sv.gui(khach, "b", null);
        sv.xoa(khach);
        assertThat(sv.cuoc(khach).tin()).isEmpty();
        assertThat(sv.luot(khach)).isEqualTo(new ThuGiayService.Luot(3, 1, 1, 0, 2, 2));
        assertThat(Files.exists(tmp.resolve("thu-giay").resolve(anh.substring(anh.lastIndexOf('/') + 1)))).isFalse();
        sv.gui(khach, "c", null);   // vẫn nhắn tiếp được, AI không thấy tin đã xóa
        assertThat(ai.daNhan.get(ai.daNhan.size() - 1)).extracting(ThuGiayAi.Tin::noiDung).containsExactly("c");
    }

    @Test
    @DisplayName("Ảnh quá 30 ngày tự xóa: file mất, tin còn với ghi chú")
    void donAnh() {
        String anh = sv.gui(khach, "", JPG).khach().anh();
        assertThat(tao(luc.plus(Duration.ofDays(29))).donAnhCu()).isZero();
        tao(luc.plus(Duration.ofDays(31))).donAnhCu();
        ThuGiayService.Tin t = sv.cuoc(khach).tin().get(0);
        assertThat(t.anh()).isNull();
        assertThat(t.noiDung()).isEqualTo(ThuGiayService.CAU_ANH_HET_HAN);
        assertThat(Files.exists(tmp.resolve("thu-giay").resolve(anh.substring(anh.lastIndexOf('/') + 1)))).isFalse();
    }

    @Test
    @DisplayName("Cấu hình: ảnh không quá số tin, giới hạn hợp lệ")
    void cauHinh() {
        assertThat(sv.cauHinh()).isEqualTo(new ThuGiayService.CauHinh(3, 1, 2));
        assertThatThrownBy(() -> sv.luuCauHinh(new ThuGiayService.CauHinh(2, 5, 1), "T")).hasMessageContaining("không được nhiều hơn");
        assertThatThrownBy(() -> sv.luuCauHinh(new ThuGiayService.CauHinh(0, 0, 1), "T")).hasMessageContaining("từ 1");
        assertThatThrownBy(() -> sv.luuCauHinh(new ThuGiayService.CauHinh(5, 1, 99), "T")).hasMessageContaining("ảnh thử giày");
    }

    @Test
    @DisplayName("#247 Thử lên ảnh: cần ảnh khách + mẫu đã gợi ý; ghép thành công → tin AI có ảnh + thẻ, trừ lượt; lỗi không trừ; xóa không hồi lượt")
    void thuLenAnh() throws Exception {
        Files.createDirectories(tmp);
        Files.write(tmp.resolve("sp-test.jpg"), JPG);
        sv.gui(khach, "giày nào hợp?", null);   // có thẻ mẫu 1 nhưng chưa có ảnh khách
        assertThatThrownBy(() -> sv.thuLenAnh(khach, 1)).hasMessageContaining("gửi một ảnh");
        sv.gui(khach, "", JPG);
        assertThatThrownBy(() -> sv.thuLenAnh(khach, 999)).hasMessageContaining("Không tìm thấy mẫu");

        taoAnh.loi = true;
        assertThatThrownBy(() -> sv.thuLenAnh(khach, 1)).hasMessageContaining("ảnh khác");
        assertThat(sv.luot(khach).conTaoAnh()).isEqualTo(2);   // lỗi không trừ lượt
        taoAnh.loi = false;

        ThuGiayService.KetQuaThuAnh kq = sv.thuLenAnh(khach, 1);
        assertThat(taoAnh.daGoi.get(1)).isEqualTo("Giày thử|image/jpeg|image/jpeg");
        assertThat(kq.ai().nguoiGui()).isEqualTo("AI");
        assertThat(kq.ai().anh()).startsWith("/api/uploads/thu-giay/").endsWith(".png");
        assertThat(kq.ai().noiDung()).startsWith("Ảnh thử Giày thử").contains("minh họa do AI");
        assertThat(kq.ai().sanPham()).extracting(ThuGiayAi.TheSanPham::id).containsExactly(1);
        assertThat(kq.luot().conTaoAnh()).isEqualTo(1);
        assertThat(kq.luot().conAnh()).isZero();   // ảnh AI tạo không tính vào ảnh khách gửi

        sv.thuLenAnh(khach, 1);
        assertThatThrownBy(() -> sv.thuLenAnh(khach, 1)).hasMessageContaining("tạo đủ 2 ảnh");
        sv.xoa(khach);
        assertThat(sv.luot(khach).conTaoAnh()).isZero();
        assertThat(sv.cuoc(khach).tin()).isEmpty();
    }
}
