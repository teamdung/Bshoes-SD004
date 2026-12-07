package com.vn.test.bshoes.controller;

/** Bản ghi không tồn tại → GlobalExceptionHandler trả 404 JSON {error, message} (TC-SYS-06-01). */
public class KhongTimThayException extends RuntimeException {
    public KhongTimThayException(String message) {
        super(message);
    }
}
