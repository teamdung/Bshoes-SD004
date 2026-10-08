package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.SanPhamTraVe;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SanPhamTraVeRepository extends JpaRepository<SanPhamTraVe, Integer> {

    // fetch-join tới phiếu vì open-in-view=false
    @Query("select t from SanPhamTraVe t join fetch t.phieuTraHangChiTiet ct join fetch ct.phieuTraHang "
            + "where (:trangThai is null or t.trangThai = :trangThai) order by t.id desc")
    List<SanPhamTraVe> search(@Param("trangThai") Integer trangThai);

    @Query("select t from SanPhamTraVe t join fetch t.phieuTraHangChiTiet ct join fetch ct.phieuTraHang where t.id = :id")
    Optional<SanPhamTraVe> findWithPhieu(@Param("id") Integer id);
}
