package com.vn.test.bshoes.service.impl;

import com.vn.test.bshoes.dto.SanPhamDto;
import com.vn.test.bshoes.service.SanPhamQlService;
import com.vn.test.bshoes.service.SanPhamService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SanPhamQlServiceImpl implements SanPhamQlService {

    private final SanPhamService sanPhamService;

    public SanPhamQlServiceImpl(SanPhamService sanPhamService) {
        this.sanPhamService = sanPhamService;
    }

    /** #172: biến thể (setter để test dựng bằng constructor không phải đổi). */
    private com.vn.test.bshoes.service.SanPhamChiTietService bienTheService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setBienTheService(com.vn.test.bshoes.service.SanPhamChiTietService bienTheService) {
        this.bienTheService = bienTheService;
    }

    @Override
    @Transactional
    public SanPhamDto createKemBienThe(SanPhamDto dto, List<com.vn.test.bshoes.dto.BienTheDto> bienThe) {
        if (bienThe == null || bienThe.isEmpty()) {
            throw new IllegalArgumentException("Chưa có biến thể nào — chọn màu, kích cỡ rồi bấm Tạo biến thể tự động.");
        }
        SanPhamDto sp = sanPhamService.create(dto);
        bienTheService.createMany(sp.getId(), bienThe);   // lỗi → ném ra, rollback cả sản phẩm
        return sanPhamService.findById(sp.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<SanPhamDto> findAllActive() {
        return sanPhamService.findAllActive();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SanPhamDto> findRecycle() {
        return sanPhamService.findRecycle();
    }

    @Override
    @Transactional(readOnly = true)
    public SanPhamDto findById(int id) {
        return sanPhamService.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SanPhamDto> search(String keyword) {
        return sanPhamService.search(keyword);
    }

    @Override
    @Transactional
    public SanPhamDto create(SanPhamDto dto) {
        return sanPhamService.create(dto);
    }

    @Override
    @Transactional
    public SanPhamDto update(SanPhamDto dto) {
        return sanPhamService.update(dto);
    }

    @Override
    @Transactional
    public SanPhamDto setDanhMuc(int idSanPham, Integer idLoai) {
        return sanPhamService.setDanhMuc(idSanPham, idLoai);
    }

    @Override
    @Transactional
    public void softDelete(String ma) {
        sanPhamService.softDelete(ma);
    }

    @Override
    @Transactional
    public void restore(String ma) {
        sanPhamService.restore(ma);
    }
}
