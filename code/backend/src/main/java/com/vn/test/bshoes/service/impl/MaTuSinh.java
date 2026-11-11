package com.vn.test.bshoes.service.impl;

import java.util.UUID;

/**
 * Mã danh mục / thuộc tính do server sinh (#147): tiền tố + id 3 chữ số, vd LSP007, MS019.
 * Cột mã NOT NULL + UNIQUE nên lần lưu đầu (để lấy id) cần một mã tạm duy nhất — cùng cách
 * SKU biến thể ở SanPhamChiTietServiceImpl.
 */
final class MaTuSinh {
    private MaTuSinh() {}

    /** Mã tạm 20 ký tự (vừa cột VARCHAR(20)), bị thay ngay sau lần lưu đầu. */
    static String tam() { return "T" + UUID.randomUUID().toString().replace("-", "").substring(0, 19); }

    static String ma(String tienTo, Integer id) { return String.format("%s%03d", tienTo, id); }
}
