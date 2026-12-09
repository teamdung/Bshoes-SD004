package com.vn.test.bshoes.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.Map;
import java.util.stream.Collectors;

/**
 * Turns business-rule failures (bad args, illegal state like "not enough stock")
 * into 400 responses carrying a readable {@code message}, so the SPA can toast it
 * instead of receiving an opaque 500.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public ResponseEntity<Map<String, Object>> handleBadRequest(RuntimeException ex, HttpServletRequest request) {
        log.warn("400 on {} {}: {}", request.getMethod(), request.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", true, "message", ex.getMessage() == null ? "Yêu cầu không hợp lệ" : ex.getMessage()));
    }

    /**
     * Bean Validation trên entity (ví dụ "biến thể phải có đơn giá > 0") nổ lúc
     * Hibernate flush, tức là SAU khi controller đã chạy xong — không có handler này
     * thì nó rơi vào catch-all và người dùng chỉ thấy "lỗi hệ thống". Gộp các thông
     * điệp lại để SPA toast đúng ràng buộc nào bị vi phạm.
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(ConstraintViolationException ex, HttpServletRequest request) {
        String message = ex.getConstraintViolations().stream()
                .map(v -> ((ConstraintViolation<?>) v).getMessage())
                .distinct()
                .collect(Collectors.joining("; "));
        if (message.isBlank()) message = "Dữ liệu không hợp lệ";
        log.warn("400 on {} {}: {}", request.getMethod(), request.getRequestURI(), message);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", true, "message", message));
    }

    /** #271: trùng hồ sơ khách chưa có mật khẩu → 409 kèm cách kích hoạt để giao diện hiện nút hướng dẫn. */
    @ExceptionHandler(ChuaKichHoatException.class)
    public ResponseEntity<Map<String, Object>> handleChuaKichHoat(ChuaKichHoatException ex, HttpServletRequest request) {
        log.info("409 on {} {}: hồ sơ chưa kích hoạt ({})", request.getMethod(), request.getRequestURI(), ex.cach());
        Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("error", true);
        body.put("message", ex.getMessage());
        body.put("kichHoat", ex.cach());
        if (ex.email() != null) body.put("email", ex.email());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    /** #270: thao tác ngoài phạm vi quyền (vd quản lý xem tài khoản quản trị viên) → 403 có message. */
    @ExceptionHandler(KhongCoQuyenException.class)
    public ResponseEntity<Map<String, Object>> handleForbidden(KhongCoQuyenException ex, HttpServletRequest request) {
        log.warn("403 on {} {}: {}", request.getMethod(), request.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", true, "message", ex.getMessage()));
    }

    /** TC-SYS-06-01: bản ghi không tồn tại → 404 có message (không còn 200 rỗng). */
    @ExceptionHandler(KhongTimThayException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(KhongTimThayException ex, HttpServletRequest request) {
        log.warn("404 on {} {}: {}", request.getMethod(), request.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", true, "message", ex.getMessage()));
    }

    /**
     * TC-TT-01-02: CSDL chặn vì ràng buộc (vd xóa màu đang được biến thể dùng → khóa ngoại) — trước đây rơi vào
     * catch-all thành 500 "lỗi hệ thống". Trả 400 báo rõ dữ liệu đang được dùng / bị trùng; dữ liệu giữ nguyên.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        String goc = String.valueOf(ex.getMostSpecificCause().getMessage());
        String message;
        if (goc.contains("REFERENCE constraint")) {
            message = "DELETE".equals(request.getMethod())
                    ? "Không xóa được vì dữ liệu này đang được dùng ở nơi khác (vd biến thể sản phẩm, hóa đơn). Hãy chuyển sang Ngừng hoạt động."
                    : "Dữ liệu tham chiếu không hợp lệ hoặc đang được dùng ở nơi khác.";
        } else if (goc.contains("UNIQUE") || goc.contains("duplicate key")) {
            message = "Dữ liệu bị trùng với bản ghi đã có.";
        } else {
            message = "Dữ liệu vi phạm ràng buộc của hệ thống, không lưu được.";
        }
        log.warn("400 on {} {}: {}", request.getMethod(), request.getRequestURI(), goc);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", true, "message", message));
    }

    // A multipart just over the servlet limit (e.g. an image near/over 1MB with
    // boundary overhead) would otherwise surface as an opaque 500 — turn it into
    // the same friendly 400 the upload endpoint uses for its own size check.
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> handleUploadTooLarge(MaxUploadSizeExceededException ex, HttpServletRequest request) {
        log.warn("400 on {} {}: upload too large ({})", request.getMethod(), request.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", true, "message", "Ảnh phải nhỏ hơn 1MB"));
    }

    /** #261: Optional.orElseThrow() (sửa / xóa theo id không có) → 404 JSON có message thay vì 500. */
    @ExceptionHandler(java.util.NoSuchElementException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(java.util.NoSuchElementException ex, HttpServletRequest request) {
        String m = ex.getMessage();
        if (m == null || m.isBlank() || "No value present".equals(m)) m = "Không tìm thấy dữ liệu yêu cầu.";
        log.warn("404 on {} {}: {}", request.getMethod(), request.getRequestURI(), m);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", true, "message", m));
    }

    /**
     * #261 (TC-SYS-06-01): lỗi do request sai (thiếu tham số, sai kiểu, body không đọc được, sai phương thức,
     * đường dẫn không có) trước đây rơi vào catch-all 500 "lỗi hệ thống". Trả 4xx kèm message rõ ràng.
     */
    @ExceptionHandler({org.springframework.web.bind.MissingServletRequestParameterException.class,
            org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
            org.springframework.http.converter.HttpMessageNotReadableException.class,
            org.springframework.web.HttpRequestMethodNotSupportedException.class,
            org.springframework.web.servlet.resource.NoResourceFoundException.class})
    public ResponseEntity<Map<String, Object>> handleBadRequestShape(Exception ex, HttpServletRequest request) {
        HttpStatus st = HttpStatus.BAD_REQUEST;
        String m;
        if (ex instanceof org.springframework.web.bind.MissingServletRequestParameterException e) {
            m = "Thiếu tham số bắt buộc \"" + e.getParameterName() + "\".";
        } else if (ex instanceof org.springframework.web.method.annotation.MethodArgumentTypeMismatchException e) {
            m = "Tham số \"" + e.getName() + "\" không đúng kiểu dữ liệu.";
        } else if (ex instanceof org.springframework.http.converter.HttpMessageNotReadableException) {
            m = "Dữ liệu gửi lên không đúng định dạng JSON.";
        } else if (ex instanceof org.springframework.web.HttpRequestMethodNotSupportedException e) {
            st = HttpStatus.METHOD_NOT_ALLOWED;
            m = "Phương thức " + e.getMethod() + " không được hỗ trợ cho đường dẫn này.";
        } else {
            st = HttpStatus.NOT_FOUND;
            m = "Không tìm thấy đường dẫn " + request.getRequestURI() + ".";
        }
        log.warn("{} on {} {}: {}", st.value(), request.getMethod(), request.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(st).body(Map.of("error", true, "message", m));
    }

    // Catch-all: anything else (NPE, DB errors, etc.) used to fall through to
    // Spring's default opaque 500 with no trace in our log and nothing usable
    // for the SPA's crudErrorMessage(response.data.message). Log the full stack
    // trace for diagnosis and still hand the frontend the same JSON shape.
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("500 on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", true, "message", "Đã xảy ra lỗi hệ thống, vui lòng thử lại sau"));
    }
}
