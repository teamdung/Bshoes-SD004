package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.GoiYSanPhamDto;
import com.vn.test.bshoes.dto.SanPhamDto;
import com.vn.test.bshoes.entity.SanPham;
import com.vn.test.bshoes.entity.YeuThich;
import com.vn.test.bshoes.repository.SanPhamRepository;
import com.vn.test.bshoes.repository.YeuThichRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

/**
 * Sản phẩm yêu thích (UC-AD-56). Khách đã đăng nhập lưu ở bảng yeu_thich; khách vãng lai lưu
 * trên máy và gộp vào đây khi đăng nhập. Sản phẩm đã ẩn không hiện trong danh sách và không
 * thêm được.
 */
@Service
public class YeuThichService {

    static final int TOI_DA = 200;

    private final YeuThichRepository repo;
    private final SanPhamRepository sanPhamRepo;
    private final SanPhamService sanPhamService;

    public YeuThichService(YeuThichRepository repo, SanPhamRepository sanPhamRepo, SanPhamService sanPhamService) {
        this.repo = repo;
        this.sanPhamRepo = sanPhamRepo;
        this.sanPhamService = sanPhamService;
    }

    /** Danh sách yêu thích dạng thẻ sản phẩm (ảnh, giá mới nhất); bỏ sản phẩm đã ẩn. */
    @Transactional(readOnly = true)
    public List<GoiYSanPhamDto.The> lay(int idKhachHang) {
        List<YeuThich> ds = repo.findByKhach(idKhachHang);
        if (ds.isEmpty()) return List.of();
        Map<Integer, SanPhamDto> dangHien = new HashMap<>();
        sanPhamService.findAllActive().forEach(p -> dangHien.put(p.getId(), p));
        return ds.stream().map(y -> dangHien.get(y.getIdSanPham())).filter(Objects::nonNull)
                .map(p -> new GoiYSanPhamDto.The(p.getId(), p.getMa(), p.getTen(), p.getThuongHieu(), p.getImageUrl(),
                        p.getGiaTu(), p.getGiaDen(), null))
                .toList();
    }

    @Transactional
    public List<GoiYSanPhamDto.The> them(int idKhachHang, int idSanPham) {
        if (!dangHien(idSanPham)) throw new IllegalArgumentException("Sản phẩm không tồn tại hoặc đã ngừng hiển thị");
        luu(idKhachHang, idSanPham, Instant.now());
        return lay(idKhachHang);
    }

    @Transactional
    public List<GoiYSanPhamDto.The> xoa(int idKhachHang, int idSanPham) {
        repo.xoa(idKhachHang, idSanPham);
        return lay(idKhachHang);
    }

    /** Đăng nhập: thêm các sản phẩm yêu thích trên máy (bỏ id sai / đã ẩn / đã có). */
    @Transactional
    public List<GoiYSanPhamDto.The> gop(int idKhachHang, List<Integer> idSanPham) {
        // Danh sách trên máy: phần tử đầu là mới bấm nhất → lưu sau cùng để đứng đầu khi sắp theo ngày.
        List<Integer> nguoc = new ArrayList<>(chuanHoa(idSanPham));
        Collections.reverse(nguoc);
        Instant now = Instant.now();
        int i = 0;
        for (Integer id : nguoc) {
            if (dangHien(id)) luu(idKhachHang, id, now.plusMillis(i++));
        }
        return lay(idKhachHang);
    }

    @Transactional(readOnly = true)
    public long soNguoi(int idSanPham) {
        return repo.countByIdSanPham(idSanPham);
    }

    /** Bỏ null / id sai / trùng, giữ thứ tự, tối đa 200. */
    static Set<Integer> chuanHoa(List<Integer> ids) {
        Set<Integer> kq = new LinkedHashSet<>();
        for (Integer id : ids == null ? List.<Integer>of() : ids) {
            if (kq.size() >= TOI_DA) break;
            if (id != null && id > 0) kq.add(id);
        }
        return kq;
    }

    private boolean dangHien(int idSanPham) {
        SanPham sp = sanPhamRepo.findById(idSanPham).orElse(null);
        return sp != null && !Boolean.TRUE.equals(sp.getTrangThaiXoa());
    }

    private void luu(int idKhachHang, int idSanPham, Instant luc) {
        if (repo.existsByIdKhachHangAndIdSanPham(idKhachHang, idSanPham)) return;
        YeuThich y = new YeuThich();
        y.setIdKhachHang(idKhachHang);
        y.setIdSanPham(idSanPham);
        y.setNgayTao(luc);
        repo.save(y);
    }
}
