package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.SanPhamDto;

import java.util.List;

public interface SanPhamService {
    List<SanPhamDto> findAllActive();
    List<SanPhamDto> findRecycle();
    SanPhamDto findById(int id);

    /** Theo mã sản phẩm (đường dẫn thân thiện, UC-AD-63); sản phẩm đã ẩn coi như không có → null. */
    SanPhamDto findByMa(String ma);
    List<SanPhamDto> search(String keyword);
    SanPhamDto create(SanPhamDto dto);
    SanPhamDto update(SanPhamDto dto);
    /** Assign a product to a category (idLoai=null removes it from any category). */
    SanPhamDto setDanhMuc(int idSanPham, Integer idLoai);
    void softDelete(String ma);
    void restore(String ma);
}
