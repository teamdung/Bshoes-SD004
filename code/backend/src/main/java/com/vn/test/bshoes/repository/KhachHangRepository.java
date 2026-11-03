package com.vn.test.bshoes.repository;

import com.vn.test.bshoes.entity.KhachHang;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface KhachHangRepository extends JpaRepository<KhachHang, Integer> {

    @Query("select k from KhachHang k where k.trangThaiXoa = false or k.trangThaiXoa is null")
    List<KhachHang> findActive();

    @Query("select k from KhachHang k where (k.trangThaiXoa = false or k.trangThaiXoa is null) and " +
            "(lower(k.maKhachHang) like lower(concat('%',?1,'%')) or lower(k.tenKhachHang) like lower(concat('%',?1,'%')) or k.soDienThoai like concat('%',?1,'%'))")
    List<KhachHang> search(String kw);

    boolean existsByMaKhachHang(String ma);
    boolean existsByEmail(String email);
    boolean existsBySoDienThoai(String sdt);

    KhachHang findFirstBySoDienThoaiOrderByIdAsc(String sdt);

    // Khách chưa xóa mềm theo email / SĐT — khớp UX_khach_hang_email / UX_khach_hang_so_dien_thoai
    // (unique có lọc trang_thai_xoa = 0), dùng cho đăng nhập và chặn trùng.
    @Query("select k from KhachHang k where lower(k.email) = lower(?1) and (k.trangThaiXoa = false or k.trangThaiXoa is null)")
    KhachHang findActiveByEmail(String email);

    @Query("select k from KhachHang k where k.soDienThoai = ?1 and (k.trangThaiXoa = false or k.trangThaiXoa is null)")
    KhachHang findActiveBySoDienThoai(String sdt);

    /** UC-AD-84: tên đăng nhập không phân biệt hoa thường. */
    @Query("select k from KhachHang k where lower(k.tenDangNhap) = lower(?1) and (k.trangThaiXoa = false or k.trangThaiXoa is null)")
    KhachHang findActiveByTenDangNhap(String tenDangNhap);

    /** UC-AD-62: khách đã liên kết tài khoản Google này (kể cả đã xóa — để không tạo trùng). */
    KhachHang findByGoogleSub(String googleSub);

    /** UC-AD-70: khách đã liên kết tài khoản Zalo này. */
    KhachHang findByZaloId(String zaloId);

    /**
     * UC-AD-60: cộng (soDiem > 0) hoặc trừ (soDiem < 0) điểm trong một câu UPDATE, chỉ khi kết quả
     * không âm — hai đơn dùng điểm cùng lúc không thể làm điểm âm. Trả 0 nếu không đủ điểm.
     */
    @Modifying
    @Query("update KhachHang k set k.diemTichLuy = k.diemTichLuy + :soDiem where k.id = :id and k.diemTichLuy + :soDiem >= 0")
    int congDiem(@Param("id") int idKhachHang, @Param("soDiem") int soDiem);

    @Query("select k.diemTichLuy from KhachHang k where k.id = :id")
    Integer diemHienCo(@Param("id") int idKhachHang);
}
