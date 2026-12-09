package com.vn.test.bshoes.controller;

/** Đã đăng nhập nhưng thao tác ngoài phạm vi quyền → GlobalExceptionHandler trả 403 JSON {error, message} (#270). */
public class KhongCoQuyenException extends RuntimeException {
    public KhongCoQuyenException(String message) {
        super(message);
    }
}
