package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.BienTheDto;
import com.vn.test.bshoes.dto.PosSanPhamDto;

import java.util.List;

public interface SanPhamChiTietService {
    List<BienTheDto> findActive();
    List<BienTheDto> findByProduct(int idSanPham);
    List<BienTheDto> findAvailable();
    BienTheDto findById(int id);
    BienTheDto create(int idSanPham, BienTheDto dto);

    /** UC-AD-93: tạo nhiều biến thể một lúc — cả lô hoặc không gì cả. */
    List<BienTheDto> createMany(int idSanPham, List<BienTheDto> ds);
    BienTheDto update(int id, BienTheDto dto);

    /** Như update; nguoi = nhân viên sửa, ghi vào lịch sử tồn khi tồn bị sửa trực tiếp. */
    default BienTheDto update(int id, BienTheDto dto, String nguoi) { return update(id, dto); }
    /** Stock-in: add {@code soLuong} units to a variant's on-hand quantity. */
    BienTheDto nhapKho(int id, int soLuong);
    void softDelete(int id);

    /** Biến thể đã ẩn (xóa mềm) — cho màn "Xem danh sách bị ẩn" ở tab Sản phẩm chi tiết. */
    List<BienTheDto> findRecycle();

    void restore(int id);

    /** Storefront listing — includes out-of-stock variants so khách có thể đặt trước. */
    List<PosSanPhamDto> storeProducts();

    /** Look up one variant by its business code (for QR/barcode scan at POS). Cart-friendly shape. */
    PosSanPhamDto findPosByMa(String ma);
}
