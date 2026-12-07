package com.vn.test.bshoes.controller;

import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

import java.util.Arrays;
import java.util.stream.Stream;

/**
 * TC-SYS-06-01: các API GET "/{id}" trả null khi không có bản ghi → trước đây ra 200 rỗng. Ở đây đổi thành
 * 404 JSON có message rõ ràng (qua GlobalExceptionHandler), áp dụng chung cho mọi controller.
 */
@RestControllerAdvice
public class KhongTimThayAdvice implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        GetMapping g = returnType.getMethodAnnotation(GetMapping.class);
        return g != null && Stream.concat(Arrays.stream(g.value()), Arrays.stream(g.path())).anyMatch("/{id}"::equals);
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType contentType,
                                  Class<? extends HttpMessageConverter<?>> converterType,
                                  ServerHttpRequest request, ServerHttpResponse response) {
        if (body != null) return body;
        String path = request.getURI().getPath();
        throw new KhongTimThayException("Không tìm thấy dữ liệu có mã " + path.substring(path.lastIndexOf('/') + 1) + ".");
    }
}
