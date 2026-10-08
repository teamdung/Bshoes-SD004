package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.HoaDon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface HoaDonRepository extends JpaRepository<HoaDon, Integer> {

    List<HoaDon> findByTrangThai(Integer trangThai);

    /** Hóa đơn chờ ở quầy = trang_thai 0 + loai_hoa_don 0 (POS). Đơn online chờ xác nhận không tính. */
    List<HoaDon> findByTrangThaiAndLoaiHoaDon(Integer trangThai, Boolean loaiHoaDon);

    long countByTrangThaiAndLoaiHoaDon(Integer trangThai, Boolean loaiHoaDon);

    /**
     * Khách tra cứu đơn của mình bằng SĐT (chưa có đăng nhập cho khách).
     * Bỏ hoá đơn nháp tại quầy (chờ + POS) — đó không phải đơn của khách.
     */
    @Query("select h from HoaDon h where h.soDienThoai = ?1 and not (h.trangThai = 0 and h.loaiHoaDon = false) order by h.id desc")
    List<HoaDon> findBySoDienThoai(String soDienThoai);

    HoaDon findByMaHoaDon(String ma);

    /**
     * Vouchers currently usable at the till. Returns a projection, NOT the
     * PhieuGiamGia entity: the view omits the audit columns the entity maps, and
     * entity hydration then failed with "Unable to find column position by name:
     * ngay_cap_nhat" on every call. See {@link VoucherActiveView}.
     */
    @Query(value = "SELECT * FROM view_phieu_giam_gia_hoat_dong", nativeQuery = true)
    List<VoucherActiveView> getVouchersActive();

    @Query(value = "SELECT dbo.tinh_tien_giam_gia(?1, ?2)", nativeQuery = true)
    java.math.BigDecimal tinhGiamGia(int idPhieu, BigDecimal tongTien);
}
