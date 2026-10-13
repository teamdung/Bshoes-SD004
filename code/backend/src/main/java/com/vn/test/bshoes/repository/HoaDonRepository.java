package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.HoaDon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HoaDonRepository extends JpaRepository<HoaDon, Integer> {

    List<HoaDon> findByTrangThai(Integer trangThai);

    /** Hóa đơn chờ ở quầy = trang_thai 0 + loai_hoa_don 0 (POS). Đơn online chờ xác nhận không tính. */
    List<HoaDon> findByTrangThaiAndLoaiHoaDon(Integer trangThai, Boolean loaiHoaDon);

    long countByTrangThaiAndLoaiHoaDon(Integer trangThai, Boolean loaiHoaDon);

    /**
     * Khách tra cứu đơn (chưa có đăng nhập cho khách): phải khớp CẢ SĐT lẫn mã đơn, chỉ
     * SĐT thì ai biết số điện thoại cũng xem được đơn người khác (UC-MH-02).
     * Bỏ hoá đơn nháp tại quầy (chờ + POS) — đó không phải đơn của khách.
     */
    @Query("select h from HoaDon h where h.soDienThoai = ?1 and h.maHoaDon in ?2 "
            + "and not (h.trangThai = 0 and h.loaiHoaDon = false) order by h.id desc")
    List<HoaDon> traCuu(String soDienThoai, java.util.Collection<String> maHoaDon);

    HoaDon findByMaHoaDon(String ma);

    /** Đơn của khách đăng nhập; bỏ hoá đơn nháp tại quầy giống traCuu. */
    @Query("select h from HoaDon h where h.idKhachHang.id = ?1 "
            + "and not (h.trangThai = 0 and h.loaiHoaDon = false) order by h.id desc")
    List<HoaDon> findDonCuaKhach(Integer idKhachHang);
}
