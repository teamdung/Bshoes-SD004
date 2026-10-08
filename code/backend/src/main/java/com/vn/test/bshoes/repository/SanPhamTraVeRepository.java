package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.SanPhamTraVe;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SanPhamTraVeRepository extends JpaRepository<SanPhamTraVe, Integer> {
}
