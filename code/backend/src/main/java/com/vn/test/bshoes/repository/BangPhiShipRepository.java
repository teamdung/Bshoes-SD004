package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.BangPhiShip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BangPhiShipRepository extends JpaRepository<BangPhiShip, Integer> {

    List<BangPhiShip> findAllByOrderByThuTuAscIdAsc();
}
