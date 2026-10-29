package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.HoaDonDienTu;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface HoaDonDienTuRepository extends JpaRepository<HoaDonDienTu, Integer> {

    Optional<HoaDonDienTu> findByIdHoaDon(Integer idHoaDon);

    Optional<HoaDonDienTu> findByMaTraCuu(String maTraCuu);

    boolean existsByMaTraCuu(String maTraCuu);

    @Query("SELECT COALESCE(MAX(h.soHoaDon), 0) FROM HoaDonDienTu h WHERE h.kyHieu = :kyHieu")
    int soLonNhat(@Param("kyHieu") String kyHieu);
}
