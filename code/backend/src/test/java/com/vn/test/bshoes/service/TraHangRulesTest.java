package com.vn.test.bshoes.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** UC-AD-52: lý do chọn sẵn, bằng chứng ảnh / video, chữ ký tệp tải lên. */
class TraHangRulesTest {

    private static final String ANH = "/api/uploads/th-123e4567-e89b-12d3-a456-426614174000.jpg";
    private static final String VIDEO = "/api/uploads/th-123e4567-e89b-12d3-a456-426614174000.mp4";

    @Test
    @DisplayName("Lý do: một trong các lý do chọn sẵn, hoặc \"Khác: <mô tả>\"")
    void lyDo() {
        assertThat(TraHangRules.lyDoHopLe("Sai size")).isTrue();
        assertThat(TraHangRules.lyDoHopLe(" Giao sai mẫu / màu ")).isTrue();
        assertThat(TraHangRules.lyDoHopLe("Khác: đế bị bong")).isTrue();
        assertThat(TraHangRules.lyDoHopLe("Khác")).isFalse();
        assertThat(TraHangRules.lyDoHopLe("Khác:   ")).isFalse();
        assertThat(TraHangRules.lyDoHopLe("không thích")).isFalse();
        assertThat(TraHangRules.lyDoHopLe(null)).isFalse();
    }

    @Test
    @DisplayName("Bằng chứng: trả hàng bắt buộc ≥ 1 ảnh; tối đa 5 ảnh + 1 video; chỉ đường dẫn hệ thống tạo")
    void bangChung() {
        assertThat(TraHangRules.loiBangChung(List.of(ANH), List.of(VIDEO), true)).isNull();
        assertThat(TraHangRules.loiBangChung(List.of(), List.of(VIDEO), true)).contains("ít nhất 1 ảnh");
        assertThat(TraHangRules.loiBangChung(null, null, false)).isNull();
        assertThat(TraHangRules.loiBangChung(Collections.nCopies(6, ANH), null, true)).contains("Tối đa 5 ảnh");
        assertThat(TraHangRules.loiBangChung(List.of(ANH), List.of(VIDEO, VIDEO), true)).contains("Tối đa 1 video");
        assertThat(TraHangRules.loiBangChung(List.of("https://x.example/a.jpg"), null, true)).contains("không hợp lệ");
        assertThat(TraHangRules.loiBangChung(List.of(VIDEO), null, true)).contains("Ảnh bằng chứng không hợp lệ");
        assertThat(TraHangRules.loiBangChung(List.of(ANH), List.of(ANH), true)).contains("Video bằng chứng không hợp lệ");
    }

    @Test
    @DisplayName("Chữ ký tệp: MP4 / MOV (ftyp), WebM (EBML) là video; tệp khác bị từ chối")
    void chuKyVideo() {
        assertThat(TepTaiLenService.duoiVideo(new byte[]{0, 0, 0, 0x18, 'f', 't', 'y', 'p', 'i', 's', 'o', 'm'})).isEqualTo(".mp4");
        assertThat(TepTaiLenService.duoiVideo(new byte[]{0, 0, 0, 0x14, 'f', 't', 'y', 'p', 'q', 't', ' ', ' '})).isEqualTo(".mov");
        assertThat(TepTaiLenService.duoiVideo(new byte[]{0x1A, 0x45, (byte) 0xDF, (byte) 0xA3, 0})).isEqualTo(".webm");
        assertThat(TepTaiLenService.duoiVideo("MZ\u0090\u0000 exe".getBytes())).isNull();
        assertThat(TepTaiLenService.duoiAnh(new byte[]{0, 0, 0, 0x18, 'f', 't', 'y', 'p', 'i', 's', 'o', 'm'})).isNull();
    }
}
