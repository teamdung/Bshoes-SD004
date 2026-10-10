package com.vn.test.bshoes.service;
import com.vn.test.bshoes.dto.AttributeDto;
import com.vn.test.bshoes.dto.PhanQuyenDto;
import java.util.List;
public interface VaiTroService {
    List<AttributeDto> findAll();
    AttributeDto findById(int id);
    /** Roles with their (hardcoded, read-only) permission set — tab Vai trò. */
    List<PhanQuyenDto> findAllQuyen();
}
