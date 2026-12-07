package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.HoaDon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HoaDonRepository extends JpaRepository<HoaDon, Integer> {

    boolean existsByMaHoaDon(String maHoaDon);

    /** Hóa đơn chờ ở quầy = trang_thai 0 + loai_hoa_don 0 (POS). Đơn online chờ xác nhận không tính. */
    List<HoaDon> findByTrangThaiAndLoaiHoaDon(Integer trangThai, Boolean loaiHoaDon);

    /** UC-AD-89: số hóa đơn chờ tại quầy của một thu ngân. */
    long countByTrangThaiAndLoaiHoaDonAndIdNhanVien_Id(Integer trangThai, Boolean loaiHoaDon, Integer idNhanVien);

    long countByTrangThaiAndLoaiHoaDonAndIdNhanVienIsNull(Integer trangThai, Boolean loaiHoaDon);

    List<HoaDon> findByTrangThaiAndLoaiHoaDonAndIdNhanVien_Id(Integer trangThai, Boolean loaiHoaDon, Integer idNhanVien);

    /**
     * Khách tra cứu đơn (chưa có đăng nhập cho khách): phải khớp CẢ SĐT lẫn mã đơn, chỉ
     * SĐT thì ai biết số điện thoại cũng xem được đơn người khác (UC-MH-02).
     * Bỏ hoá đơn nháp tại quầy (chờ + POS) — đó không phải đơn của khách.
     */
    @Query("select h from HoaDon h where h.soDienThoai = ?1 and h.maHoaDon in ?2 "
            + "and not (h.trangThai = 0 and h.loaiHoaDon = false) order by h.id desc")
    List<HoaDon> traCuu(String soDienThoai, java.util.Collection<String> maHoaDon);

    /**
     * UC-AD-42: đơn online còn Chờ xác nhận, có dòng chuyển khoản vẫn Chờ thanh toán từ trước
     * {@code moc}, và chưa có dòng nào thu thành công (nhân viên đã xác nhận chuyển khoản thì bỏ qua).
     * Đơn COD không có dòng BANK chờ nên không bao giờ vào đây.
     */
    @Query("select distinct h from HoaDon h, ThanhToanHoaDon t where t.idHoaDon = h "
            + "and h.loaiHoaDon = true and h.trangThai = 0 "
            + "and t.trangThai = 0 and t.idPhuongThucThanhToan.maPhuongThuc in ('BANK', 'VNPAY', 'CARD') and t.ngayTao < ?1 "
            + "and not exists (select t2 from ThanhToanHoaDon t2 where t2.idHoaDon = h and t2.trangThai = 1)")
    List<HoaDon> findChuyenKhoanQuaHan(java.time.Instant moc);

    /**
     * #174: đơn online COD còn Chờ xác nhận, đặt trước {@code moc}. Đơn có khoản chuyển khoản / VNPay đang chờ
     * hoặc đã thu (đơn trả trước) không tính — chúng có luật hạn thanh toán riêng.
     */
    // #196: đơn đợi hàng về quay lại Chờ xác nhận — tính hạn từ lần vào Chờ xác nhận cuối, không phải ngày đặt
    @Query("select h from HoaDon h where h.loaiHoaDon = true and h.trangThai = 0 "
            + "and coalesce((select max(l.thoiGianThayDoi) from LichSuHoaDon l where l.idHoaDon = h and l.trangThaiMoi = 0), h.ngayTao) < ?1 "
            + "and not exists (select t from ThanhToanHoaDon t where t.idHoaDon = h and t.trangThai in (0, 1) "
            + "and t.idPhuongThucThanhToan.maPhuongThuc in ('BANK', 'VNPAY', 'CARD'))")
    List<HoaDon> findCodQuaHanXacNhan(java.time.Instant moc);

    /** #196: đơn Chờ khách chọn (thiếu hàng) từ trước {@code moc} — quá hạn chọn thì tự hủy. */
    @Query("select h from HoaDon h where h.trangThai = 10 "
            + "and coalesce((select max(l.thoiGianThayDoi) from LichSuHoaDon l where l.idHoaDon = h and l.trangThaiMoi = 10), h.ngayCapNhat) < ?1")
    List<HoaDon> findChoKhachChonQuaHan(java.time.Instant moc);

    /** #196: đơn Đợi hàng về, cũ trước (ưu tiên khách đợi lâu). */
    @Query("select h from HoaDon h where h.trangThai = 11 order by h.ngayCapNhat asc, h.id asc")
    List<HoaDon> findDoiHangVe();

    /** #196: lần vào trạng thái {@code tt} gần nhất của đơn (hạn chọn tính từ đây). */
    @Query("select max(l.thoiGianThayDoi) from LichSuHoaDon l where l.idHoaDon.id = ?1 and l.trangThaiMoi = ?2")
    java.time.Instant lanVaoTrangThai(Integer idHoaDon, Integer tt);

    /**
     * UC-AD-51: đơn Đang giao từ trước {@code moc} (lần chuyển sang Đang giao cuối cùng; không có
     * lịch sử thì lấy ngày cập nhật) và không có yêu cầu đổi trả đang xử lý (Chờ kiểm tra / Chờ duyệt / Hợp lệ).
     */
    @Query("select h from HoaDon h where h.trangThai = 2 "
            + "and coalesce((select max(l.thoiGianThayDoi) from LichSuHoaDon l where l.idHoaDon = h and l.trangThaiMoi = 2), h.ngayCapNhat) < ?1 "
            + "and not exists (select p from PhieuTraHang p where p.idHoaDon = h.id and p.trangThaiXoa = false and p.trangThai in (0, 1, 2)) "
            // #161 / UC-AD-96: đơn có lần giao thất bại đang chờ giao lại — chưa xong, không tự hoàn thành / đối soát
            + "and not exists (select lg from LanGiaoHang lg where lg.idHoaDon = h and lg.ketQua = 'THAT_BAI')")
    List<HoaDon> findDangGiaoQuaHan(java.time.Instant moc);

    /** #188: đơn Đã giao (9) từ trước {@code moc}, không có yêu cầu đổi trả đang xử lý. */
    @Query("select h from HoaDon h where h.trangThai = 9 "
            + "and coalesce((select max(l.thoiGianThayDoi) from LichSuHoaDon l where l.idHoaDon = h and l.trangThaiMoi = 9), h.ngayCapNhat) < ?1 "
            + "and not exists (select p from PhieuTraHang p where p.idHoaDon = h.id and p.trangThaiXoa = false and p.trangThai in (0, 1, 2))")
    List<HoaDon> findDaGiaoQuaHan(java.time.Instant moc);

    /** UC-AD-99: đơn quầy Chờ khách lấy (7) đã quá hạn lấy hàng. */
    @Query("select h from HoaDon h where h.trangThai = 7 and h.hanLayHang < ?1")
    List<HoaDon> findChoKhachLayQuaHan(java.time.Instant bayGio);

    /** Đơn của khách đăng nhập; bỏ hoá đơn nháp tại quầy giống traCuu. */
    @Query("select h from HoaDon h where h.idKhachHang.id = ?1 "
            + "and not (h.trangThai = 0 and h.loaiHoaDon = false) order by h.id desc")
    List<HoaDon> findDonCuaKhach(Integer idKhachHang);

    /** UC-AD-60: tổng chi tiêu (đơn Hoàn thành) từ mốc {@code tu}, bỏ qua đơn {@code boQua} (-1 = không bỏ) — xếp hạng thành viên. */
    @Query("select coalesce(sum(h.tongTienPhaiTra), 0) from HoaDon h where h.idKhachHang.id = ?1 "
            + "and h.trangThai = 3 and h.ngayTao >= ?2 and h.id <> ?3")
    java.math.BigDecimal tongChiTieuTu(Integer idKhachHang, java.time.Instant tu, Integer boQua);

    /** #221: lần có đơn Hoàn thành gần nhất của khách (mốc gia hạn ví điểm). */
    @Query("select max(h.ngayTao) from HoaDon h where h.idKhachHang.id = ?1 and h.trangThai = 3")
    java.time.Instant lanHoanThanhCuoi(Integer idKhachHang);
}
