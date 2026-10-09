package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.ThanhToanHoaDon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ThanhToanHoaDonRepository extends JpaRepository<ThanhToanHoaDon, Integer> {

    @Query("select t from ThanhToanHoaDon t join fetch t.idPhuongThucThanhToan where t.idHoaDon.id = ?1 order by t.id")
    List<ThanhToanHoaDon> findByHoaDon(int idHoaDon);
}
