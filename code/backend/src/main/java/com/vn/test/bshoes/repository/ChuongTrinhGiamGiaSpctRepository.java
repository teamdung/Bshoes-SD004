package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.ChuongTrinhGiamGiaSpct;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;

@Repository
public interface ChuongTrinhGiamGiaSpctRepository extends JpaRepository<ChuongTrinhGiamGiaSpct, Integer> {

    /** Biến thể đã gán (chưa xóa) của một chương trình. */
    @Query("select l from ChuongTrinhGiamGiaSpct l join fetch l.idSanPhamChiTiet where l.idChuongTrinh.id = ?1 "
            + "and l.trangThaiXoa = false order by l.id")
    List<ChuongTrinhGiamGiaSpct> findByChuongTrinh(int idChuongTrinh);

    /** Dòng gán đang áp dụng được cho các biến thể lúc now (chưa xét số suất). */
    @Query("select l from ChuongTrinhGiamGiaSpct l join fetch l.idChuongTrinh c "
            + "where l.idSanPhamChiTiet.id in ?1 and l.trangThai = true and l.trangThaiXoa = false "
            + "and c.trangThai = true and c.trangThaiXoa = false "
            + "and c.thoiGianBatDau <= ?2 and c.thoiGianKetThuc >= ?2")
    List<ChuongTrinhGiamGiaSpct> findDangApDung(Collection<Integer> idSpct, Instant now);

    /** Dòng gán mà một dòng hóa đơn đã dùng (khớp biến thể + giá sau giảm đã chụp). */
    @Query("select l from ChuongTrinhGiamGiaSpct l where l.idSanPhamChiTiet.id = ?1 and l.giaSauGiam = ?2 "
            + "and l.trangThaiXoa = false order by l.id desc")
    List<ChuongTrinhGiamGiaSpct> findTheoGia(int idSpct, BigDecimal giaSauGiam);

    /** Giữ suất nguyên tử: chỉ cộng khi còn đủ suất, trả 0 nếu hết. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update ChuongTrinhGiamGiaSpct l set l.soLuongDaBan = l.soLuongDaBan + ?2 where l.id = ?1 "
            + "and (l.gioiHanSoLuong is null or l.soLuongDaBan + ?2 <= l.gioiHanSoLuong)")
    int giuSuat(int id, int soLuong);

    /** Trả suất khi hủy / trả hàng, không xuống dưới 0. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update ChuongTrinhGiamGiaSpct l set l.soLuongDaBan = case when l.soLuongDaBan >= ?2 "
            + "then l.soLuongDaBan - ?2 else 0 end where l.id = ?1")
    int traSuat(int id, int soLuong);
}
