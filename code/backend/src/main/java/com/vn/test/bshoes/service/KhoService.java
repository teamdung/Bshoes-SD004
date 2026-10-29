package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.KhoDto;

import java.util.List;

/** Nghiệp vụ kho (UC-AD-58): phiếu nhập kho, cảnh báo sắp hết, lịch sử biến động tồn. */
public interface KhoService {

    KhoDto.PhieuNhap taoPhieuNhap(KhoDto.PhieuNhapRequest req, Integer idNhanVien, String nguoi);

    List<KhoDto.PhieuNhap> danhSachPhieuNhap(int gioiHan);

    List<KhoDto.SapHet> sapHet();

    KhoDto.LichSuTon lichSuTon(int idSanPhamChiTiet);
}
