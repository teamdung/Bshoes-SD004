package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.GioHangKhach;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GioHangKhachRepository extends JpaRepository<GioHangKhach, Integer> {

    /** Giỏ của một khách, kèm biến thể / sản phẩm / màu / size để khỏi N+1. */
    @Query("select g from GioHangKhach g join fetch g.idSanPhamChiTiet v join fetch v.idSanPham "
            + "left join fetch v.idMauSac left join fetch v.idKichCo where g.idKhachHang = ?1 order by g.id")
    List<GioHangKhach> findByKhach(int idKhachHang);

    @Modifying
    @Query("delete from GioHangKhach g where g.idKhachHang = ?1")
    void deleteByKhach(int idKhachHang);
}
