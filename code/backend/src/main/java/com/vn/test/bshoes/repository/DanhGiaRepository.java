package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.DanhGia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DanhGiaRepository extends JpaRepository<DanhGia, Integer> {

    boolean existsByIdHoaDonChiTiet(Integer idHoaDonChiTiet);
}
