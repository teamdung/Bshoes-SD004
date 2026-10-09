package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.PhuongThucThanhToan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PhuongThucThanhToanRepository extends JpaRepository<PhuongThucThanhToan, Integer> {

    Optional<PhuongThucThanhToan> findByMaPhuongThuc(String maPhuongThuc);
}
