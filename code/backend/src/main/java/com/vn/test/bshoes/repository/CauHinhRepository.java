package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.CauHinh;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CauHinhRepository extends JpaRepository<CauHinh, String> {

    List<CauHinh> findByKhoaStartingWith(String tienTo);
}
