package com.vn.test.bshoes.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.NoSuchElementException;

import static org.assertj.core.api.Assertions.assertThat;

/** #261: Optional.orElseThrow() → 404 JSON; request sai (thiếu tham số / sai phương thức) → 400 / 405 kèm message (TC-SYS-06-01). */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler h = new GlobalExceptionHandler();

    private static MockHttpServletRequest req(String method) {
        return new MockHttpServletRequest(method, "/api/mau-sac/1");
    }

    @Test
    @DisplayName("không tìm thấy → 404 kèm message; message mặc định của Optional được thay bằng tiếng Việt")
    void khongTimThay() {
        var r = h.handleNotFound(new NoSuchElementException("Không tìm thấy sản phẩm id 999999."), req("GET"));
        assertThat(r.getStatusCode().value()).isEqualTo(404);
        assertThat(r.getBody()).containsEntry("message", "Không tìm thấy sản phẩm id 999999.").containsEntry("error", true);
        assertThat(h.handleNotFound(new NoSuchElementException("No value present"), req("PUT")).getBody().get("message"))
                .isEqualTo("Không tìm thấy dữ liệu yêu cầu.");
    }

    @Test
    @DisplayName("request sai (thiếu tham số / sai phương thức) → 400 / 405 kèm message, không còn 500 'lỗi hệ thống'")
    void requestSai() {
        var thieu = h.handleBadRequestShape(new org.springframework.web.bind.MissingServletRequestParameterException("trangThai", "Integer"), req("PUT"));
        assertThat(thieu.getStatusCode().value()).isEqualTo(400);
        assertThat((String) thieu.getBody().get("message")).contains("trangThai");
        var sai = h.handleBadRequestShape(new org.springframework.web.HttpRequestMethodNotSupportedException("POST"), req("POST"));
        assertThat(sai.getStatusCode().value()).isEqualTo(405);
        assertThat((String) sai.getBody().get("message")).contains("POST");
    }
}
