package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.CapNhatPhieuTraRequest;
import com.vn.test.bshoes.dto.HoaDonTraHangDto;
import com.vn.test.bshoes.dto.PhieuTraHangDto;
import com.vn.test.bshoes.dto.SanPhamTraVeDto;
import com.vn.test.bshoes.dto.XuLyTraVeRequest;
import com.vn.test.bshoes.dto.TaoPhieuTraRequest;

import java.util.List;

public interface PhieuTraHangService {

    /** UC-DT-01: khách tra hóa đơn (mã + SĐT) để chọn dòng cần trả. */
    HoaDonTraHangDto traCuuHoaDon(String maHoaDon, String soDienThoai);

    /** UC-DT-01: tạo phiếu ở trạng thái Chờ kiểm tra. {@code nguoiTao} ghi vào cột audit. */
    PhieuTraHangDto taoPhieu(TaoPhieuTraRequest req, String nguoiTao);

    /** UC-DT-02: các phiếu của một hóa đơn (khách xác thực bằng mã HĐ + SĐT), mới nhất trước. */
    List<PhieuTraHangDto> danhSachCuaKhach(String maHoaDon, String soDienThoai);

    /** UC-DT-02: chi tiết một phiếu; SĐT phải khớp hóa đơn của phiếu. */
    PhieuTraHangDto chiTietCuaKhach(String maPhieu, String soDienThoai);

    // ---------- #241: khách đã đăng nhập (đơn phải đúng của tài khoản) ----------

    HoaDonTraHangDto traCuuHoaDonCuaTaiKhoan(String maHoaDon, int idKhachHang);

    PhieuTraHangDto taoPhieuCuaTaiKhoan(TaoPhieuTraRequest req, int idKhachHang, String nguoiTao);

    /** Mọi phiếu trả của các đơn thuộc tài khoản, mới nhất trước. */
    List<PhieuTraHangDto> danhSachCuaTaiKhoan(int idKhachHang);

    /** Khách tự hủy phiếu còn Chờ kiểm tra / Chờ duyệt → Khách đã hủy. */
    PhieuTraHangDto huyCuaTaiKhoan(String maPhieu, int idKhachHang, String nguoi);

    /** #261: nhân viên nhập CSV yêu cầu trả hàng, mỗi mã hóa đơn một phiếu; trả kết quả từng hóa đơn. */
    List<com.vn.test.bshoes.dto.NhapPhieuTraCsvRequest.KetQua> nhapCsv(com.vn.test.bshoes.dto.NhapPhieuTraCsvRequest req, String nguoiTao);

    /** M-21: danh sách phiếu cho nhân viên, lọc theo trạng thái / loại (null = tất cả). */
    List<PhieuTraHangDto> danhSach(Integer trangThai);

    PhieuTraHangDto chiTiet(int id);

    /**
     * UC-DT-04: nhân viên kiểm tra sản phẩm. Trong hạn được tự tính theo ngày yêu cầu;
     * phiếu chuyển Chờ kiểm tra → Chờ duyệt.
     */
    PhieuTraHangDto kiemTra(int id, CapNhatPhieuTraRequest req, Integer idNhanVien, String nguoiCapNhat);

    /**
     * UC-DT-05: duyệt phiếu đã kiểm tra. Chấp nhận chỉ khi đạt điều kiện và trong hạn;
     * từ chối phải có lý do. Chờ duyệt → Hợp lệ / Từ chối.
     */
    PhieuTraHangDto duyet(int id, CapNhatPhieuTraRequest req, Integer idNhanVien, String nguoiCapNhat);

    /**
     * UC-DT-03: xử lý phiếu Hợp lệ → Hoàn tất. Trả lại khách: không đổi kho/tiền.
     * Đổi mới: trừ kho đúng biến thể khách đã mua. Hoàn tiền: hoàn đơn giá × số lượng,
     * ghi thanh toán trạng thái Hoàn tiền. Đổi mới / hoàn tiền ghi hàng trả về (Chờ kiểm tra).
     */
    /** UC-AD-52: phiếu trả hàng đã duyệt — cửa hàng xác nhận đã nhận được hàng khách gửi trả. */
    PhieuTraHangDto nhanHangTra(int id, String nguoiCapNhat);

    PhieuTraHangDto xuLy(int id, CapNhatPhieuTraRequest req, Integer idNhanVien, String nguoiCapNhat);

    /** UC-DT-06: hàng khách trả về, lọc theo trạng thái (null = tất cả). */
    List<SanPhamTraVeDto> danhSachTraVe(Integer trangThai);

    /** UC-DT-06: Chờ kiểm tra → Nhập lại kho (cộng tồn) / Trả nhà máy (không cộng tồn). */
    SanPhamTraVeDto xuLyTraVe(int id, XuLyTraVeRequest req, Integer idNhanVien);
}
