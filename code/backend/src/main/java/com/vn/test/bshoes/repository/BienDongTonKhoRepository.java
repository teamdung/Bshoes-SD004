package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.BienDongTonKho;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BienDongTonKhoRepository extends JpaRepository<BienDongTonKho, Integer> {

    @Query("select b from BienDongTonKho b where b.idSanPhamChiTiet = ?1 order by b.thoiGian desc, b.id desc")
    List<BienDongTonKho> findByBienThe(int idSanPhamChiTiet);
}
