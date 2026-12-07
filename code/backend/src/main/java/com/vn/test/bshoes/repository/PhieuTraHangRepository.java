package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.PhieuTraHang;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PhieuTraHangRepository extends JpaRepository<PhieuTraHang, Integer> {

    // fetch-join chi tiết vì open-in-view=false
    @Query("select distinct p from PhieuTraHang p left join fetch p.chiTiet "
            + "where p.trangThaiXoa = false and p.idHoaDon = :idHoaDon order by p.id desc")
    List<PhieuTraHang> findByHoaDon(@Param("idHoaDon") Integer idHoaDon);

    @Query("select distinct p from PhieuTraHang p left join fetch p.chiTiet "
            + "where p.trangThaiXoa = false and p.maPhieuTra = :ma")
    Optional<PhieuTraHang> findByMa(@Param("ma") String ma);

    @Query("select distinct p from PhieuTraHang p left join fetch p.chiTiet "
            + "where p.trangThaiXoa = false and p.id = :id")
    Optional<PhieuTraHang> findActiveById(@Param("id") Integer id);

    /** #241: phiếu của các hóa đơn (tab Trả hàng của tài khoản khách). */
    @Query("select distinct p from PhieuTraHang p left join fetch p.chiTiet "
            + "where p.trangThaiXoa = false and p.idHoaDon in :ids order by p.id desc")
    List<PhieuTraHang> findByHoaDonIn(@Param("ids") java.util.Collection<Integer> ids);

    /** Màn quản trị M-21: lọc theo trạng thái (null = tất cả). */
    @Query("select distinct p from PhieuTraHang p left join fetch p.chiTiet "
            + "where p.trangThaiXoa = false "
            + "and (:trangThai is null or p.trangThai = :trangThai) "
            + "order by p.id desc")
    List<PhieuTraHang> search(@Param("trangThai") Integer trangThai);
}
