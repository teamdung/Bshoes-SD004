package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.SanPhamDto;

import java.util.List;

public interface SanPhamQlService {
    List<SanPhamDto> findAllActive();
    List<SanPhamDto> findRecycle();
    SanPhamDto findById(int id);
    List<SanPhamDto> search(String keyword);
    SanPhamDto create(SanPhamDto dto);
    /** #172: thêm sản phẩm kèm các biến thể trong một giao dịch — lỗi ở đâu thì không lưu gì. */
    SanPhamDto createKemBienThe(SanPhamDto dto, List<com.vn.test.bshoes.dto.BienTheDto> bienThe);
    SanPhamDto update(SanPhamDto dto);
    SanPhamDto setDanhMuc(int idSanPham, Integer idLoai);
    void softDelete(String ma);
    void restore(String ma);
}
