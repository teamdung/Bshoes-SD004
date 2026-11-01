package com.vn.test.bshoes.service;

import com.vn.test.bshoes.entity.CauHinh;
import com.vn.test.bshoes.repository.CauHinhRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** UC-AD-61: kênh hỗ trợ khách lưu ở bảng cau_hinh (repository giả lập bằng Map). */
class HoTroServiceTest {

    private final Map<String, CauHinh> db = new HashMap<>();
    private HoTroService service;

    @BeforeEach
    void setUp() {
        CauHinhRepository repo = mock(CauHinhRepository.class);
        when(repo.findById(anyString())).thenAnswer(inv -> Optional.ofNullable(db.get(inv.<String>getArgument(0))));
        when(repo.save(any(CauHinh.class))).thenAnswer(inv -> { CauHinh c = inv.getArgument(0); db.put(c.getKhoa(), c); return c; });
        when(repo.findByKhoaStartingWith(anyString())).thenAnswer(inv -> db.values().stream()
                .filter(c -> c.getKhoa().startsWith(inv.<String>getArgument(0))).toList());
        service = new HoTroService(repo, Clock.systemUTC());
    }

    @Test
    @DisplayName("Lưu: hotline chuẩn hóa về chữ số + link tel quốc tế; kênh trống thì ẩn; tắt nút")
    void luuVaDoc() {
        HoTroService.HoTro h = service.luu(new HoTroService.HoTroRequest(true, "0901 000.000", "https://zalo.me/0901000000", " "), "NV001");
        assertThat(h.hotline()).isEqualTo("0901000000");
        assertThat(h.hotlineTel()).isEqualTo("+84901000000");
        assertThat(h.zalo()).isEqualTo("https://zalo.me/0901000000");
        assertThat(h.messenger()).isNull();
        assertThat(h.hien()).isTrue();
        assertThat(db.get("ho_tro.hotline").getNguoiCapNhat()).isEqualTo("NV001");
        assertThat(service.luu(new HoTroService.HoTroRequest(false, null, null, "https://m.me/bshoes.vn"), "NV001").hien()).isFalse();
    }

    @Test
    @DisplayName("Chặn hotline sai, link Zalo / Messenger không đúng trang chính chủ")
    void chanSai() {
        assertThatThrownBy(() -> service.luu(new HoTroService.HoTroRequest(true, "12345", null, null), "x")).hasMessageContaining("Hotline");
        assertThatThrownBy(() -> service.luu(new HoTroService.HoTroRequest(true, null, "https://evil.example/zalo", null), "x")).hasMessageContaining("Zalo");
        assertThatThrownBy(() -> service.luu(new HoTroService.HoTroRequest(true, null, "javascript:alert(1)", null), "x")).hasMessageContaining("Zalo");
        assertThatThrownBy(() -> service.luu(new HoTroService.HoTroRequest(true, null, null, "http://m.me/x"), "x")).hasMessageContaining("Messenger");
        assertThat(HoTroService.chuanHotline("+84 901 000 000")).isEqualTo("+84901000000");
        assertThat(HoTroService.tel("+84901000000")).isEqualTo("+84901000000");
    }

    @Test
    @DisplayName("Chưa cấu hình gì: nút vẫn hiện (mặc định), các kênh rỗng")
    void macDinh() {
        HoTroService.HoTro h = service.lay();
        assertThat(h.hien()).isTrue();
        assertThat(h.hotline()).isNull();
    }
}
