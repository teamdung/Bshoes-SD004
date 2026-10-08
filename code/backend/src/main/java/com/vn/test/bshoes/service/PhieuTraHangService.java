package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.HoaDonTraHangDto;
import com.vn.test.bshoes.dto.PhieuTraHangDto;
import com.vn.test.bshoes.dto.TaoPhieuTraRequest;

import java.util.List;

public interface PhieuTraHangService {

    /** UC-DT-01: khách tra hóa đơn (mã + SĐT) để chọn dòng cần trả / bảo hành. */
    HoaDonTraHangDto traCuuHoaDon(String maHoaDon, String soDienThoai);

    /** UC-DT-01: tạo phiếu ở trạng thái Chờ kiểm tra. {@code nguoiTao} ghi vào cột audit. */
    PhieuTraHangDto taoPhieu(TaoPhieuTraRequest req, String nguoiTao);

    /** UC-DT-02: các phiếu của một hóa đơn (khách xác thực bằng mã HĐ + SĐT), mới nhất trước. */
    List<PhieuTraHangDto> danhSachCuaKhach(String maHoaDon, String soDienThoai);

    /** UC-DT-02: chi tiết một phiếu; SĐT phải khớp hóa đơn của phiếu. */
    PhieuTraHangDto chiTietCuaKhach(String maPhieu, String soDienThoai);
}
