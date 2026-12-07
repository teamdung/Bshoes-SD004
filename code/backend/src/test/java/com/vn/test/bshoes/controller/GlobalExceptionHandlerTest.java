package com.vn.test.bshoes.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockHttpServletRequest;

import java.sql.SQLException;
import java.util.NoSuchElementException;

import static org.assertj.core.api.Assertions.assertThat;

/** #261: lỗi ràng buộc CSDL → 409 nói rõ lý do; không tìm thấy theo id → 404 JSON (TC-TT-01-02, TC-SYS-06-01). */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler h = new GlobalExceptionHandler();

    private static MockHttpServletRequest req(String method) {
        return new MockHttpServletRequest(method, "/api/mau-sac/1");
    }

    @Test
    @DisplayName("xóa bản ghi đang được dùng (FK) → 409, message nói không xóa được vì đang được sử dụng")
    void xoaDangDung() {
        var ex = new DataIntegrityViolationException("x", new SQLException(
                "The DELETE statement conflicted with the REFERENCE constraint \"FK_spct_mau\""));
        var r = h.handleIntegrity(ex, req("DELETE"));
        assertThat(r.getStatusCode().value()).isEqualTo(409);
        assertThat((String) r.getBody().get("message")).contains("Không thể xóa").contains("đang được sử dụng");
    }

    @Test
    @DisplayName("trùng unique khi thêm → 409 'bị trùng'")
    void trungUnique() {
        var ex = new DataIntegrityViolationException("x", new SQLException("Violation of UNIQUE KEY constraint 'UQ_ma'"));
        var r = h.handleIntegrity(ex, req("POST"));
        assertThat(r.getStatusCode().value()).isEqualTo(409);
        assertThat((String) r.getBody().get("message")).contains("trùng");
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
