package com.vn.test.bshoes.service;

import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Danh mục tỉnh / thành phố → phường / xã theo đơn vị hành chính hai cấp từ 01/07/2025
 * (UC-AD-40). Đọc một lần từ resources/dvhc/don-vi-hanh-chinh.json khi khởi động, không gọi
 * API ngoài. Dùng để trả danh mục cho frontend và kiểm tra mã khi lưu địa chỉ.
 */
@Service
public class DonViHanhChinhService {

    public record PhuongXa(int ma, String ten) {}

    public record Tinh(int ma, String ten, List<PhuongXa> phuong) {}

    private static final String FILE = "/dvhc/don-vi-hanh-chinh.json";

    private final List<Tinh> danhSach;
    private final Map<Integer, Tinh> theoMa = new LinkedHashMap<>();

    public DonViHanhChinhService() {
        this(FILE);
    }

    /** Cho test: đọc file khác trong classpath. */
    DonViHanhChinhService(String file) {
        try (InputStream in = DonViHanhChinhService.class.getResourceAsStream(file)) {
            if (in == null) throw new IllegalStateException("Thiếu file danh mục hành chính " + file);
            danhSach = List.copyOf(JsonMapper.builder().build().readValue(in, new TypeReference<List<Tinh>>() {}));
        } catch (IOException e) {
            throw new UncheckedIOException("Không đọc được " + file, e);
        }
        danhSach.forEach(t -> theoMa.put(t.ma(), t));
    }

    public List<Tinh> danhSach() {
        return danhSach;
    }

    /** null khi không có tỉnh mã này. */
    public Tinh tinh(Integer maTinh) {
        return maTinh == null ? null : theoMa.get(maTinh);
    }

    /** null khi không có, hoặc phường / xã không thuộc tỉnh đã chọn. */
    public PhuongXa phuong(Integer maTinh, Integer maPhuong) {
        Tinh t = tinh(maTinh);
        if (t == null || maPhuong == null) return null;
        return t.phuong().stream().filter(p -> p.ma() == maPhuong).findFirst().orElse(null);
    }
}
