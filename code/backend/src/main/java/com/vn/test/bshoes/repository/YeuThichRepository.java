package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.YeuThich;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface YeuThichRepository extends JpaRepository<YeuThich, Integer> {

    /** Yêu thích của một khách, mới bấm tim đứng đầu. */
    @Query("select y from YeuThich y where y.idKhachHang = ?1 order by y.ngayTao desc, y.id desc")
    List<YeuThich> findByKhach(int idKhachHang);

    boolean existsByIdKhachHangAndIdSanPham(Integer idKhachHang, Integer idSanPham);

    long countByIdSanPham(Integer idSanPham);

    @Modifying
    @Query("delete from YeuThich y where y.idKhachHang = ?1 and y.idSanPham = ?2")
    int xoa(int idKhachHang, int idSanPham);
}
