package com.vn.test.bshoes.service;

import com.vn.test.bshoes.controller.KhongCoQuyenException;
import com.vn.test.bshoes.dto.NhanVienDto;
import com.vn.test.bshoes.dto.NhanVienQuyenDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * #270: phạm vi tài khoản nhân viên mà người đang đăng nhập được xem / sửa ở màn Tài khoản.
 * ADMIN: mọi tài khoản. MANAGER: chỉ tài khoản chức vụ Nhân viên (STAFF) — không thấy quản trị viên và quản lý khác,
 * không tạo / đổi ai thành ADMIN / MANAGER. Vai trò khác: không có màn này (ApiAuthFilter đã chặn).
 * Tài khoản của chính mình xem ở /api/tai-khoan-cua-toi.
 */
@Service
public class PhamViNhanVien {

    public static final String ADMIN = "ADMIN", MANAGER = "MANAGER", STAFF = "STAFF";

    private final JdbcTemplate jdbc;

    public PhamViNhanVien(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Mã vai trò (ADMIN / MANAGER / STAFF) của nhân viên. */
    public String maVaiTroNhanVien(Integer idNhanVien) {
        if (idNhanVien == null) return null;
        List<String> ds = jdbc.queryForList("SELECT v.ma_vai_tro FROM nhan_vien n JOIN vai_tro v ON v.id_vai_tro = n.id_vai_tro "
                + "WHERE n.id_nhan_vien = ?", String.class, idNhanVien);
        return ds.isEmpty() ? null : ds.get(0);
    }

    private Map<Integer, String> maTheoIdVaiTro() {
        Map<Integer, String> m = new HashMap<>();
        jdbc.query("SELECT id_vai_tro, ma_vai_tro FROM vai_tro", rs -> { m.put(rs.getInt(1), rs.getString(2)); });
        return m;
    }

    public boolean laAdmin(Integer idNguoi) {
        return ADMIN.equals(maVaiTroNhanVien(idNguoi));
    }

    /** Người này được xem / sửa tài khoản có vai trò `maMucTieu` không. */
    static boolean duocQuanLy(String maNguoi, String maMucTieu) {
        if (ADMIN.equals(maNguoi)) return true;
        return MANAGER.equals(maNguoi) && STAFF.equals(maMucTieu);
    }

    /** Lọc danh sách theo phạm vi (ADMIN giữ nguyên; MANAGER chỉ còn STAFF). */
    public <T> List<T> loc(Integer idNguoi, List<T> ds, Function<T, Integer> idVaiTro) {
        String ma = maVaiTroNhanVien(idNguoi);
        if (ADMIN.equals(ma)) return ds;
        Map<Integer, String> vt = maTheoIdVaiTro();
        return ds.stream().filter(x -> duocQuanLy(ma, vt.get(idVaiTro.apply(x)))).toList();
    }

    public List<NhanVienDto> locNhanVien(Integer idNguoi, List<NhanVienDto> ds) {
        return loc(idNguoi, ds, NhanVienDto::getIdVaiTro);
    }

    public List<NhanVienQuyenDto> locBangQuyen(Integer idNguoi, List<NhanVienQuyenDto> ds) {
        return loc(idNguoi, ds, NhanVienQuyenDto::getIdVaiTro);
    }

    /** Chặn xem / sửa / tắt / xóa tài khoản ngoài phạm vi (403). */
    public void yeuCauQuanLy(Integer idNguoi, Integer idMucTieu) {
        if (idNguoi == null) throw new KhongCoQuyenException("Bạn cần đăng nhập để dùng chức năng này.");
        String ma = maVaiTroNhanVien(idNguoi);
        if (ADMIN.equals(ma)) return;
        String mucTieu = maVaiTroNhanVien(idMucTieu);
        if (mucTieu == null) return;   // không tồn tại → để service báo 404 / lỗi như cũ
        if (!duocQuanLy(ma, mucTieu)) {
            throw new KhongCoQuyenException("Quản lý chỉ xem / sửa được tài khoản của nhân viên.");
        }
    }

    /** Chặn gán chức vụ ngoài phạm vi khi tạo / sửa (quản lý chỉ gán được Nhân viên). */
    public void yeuCauGanVaiTro(Integer idNguoi, Integer idVaiTro) {
        String ma = maVaiTroNhanVien(idNguoi);
        if (ADMIN.equals(ma)) return;
        if (idVaiTro == null) return;   // service tự báo thiếu chức vụ
        if (!Objects.equals(STAFF, maTheoIdVaiTro().get(idVaiTro))) {
            throw new KhongCoQuyenException("Quản lý chỉ tạo / gán được chức vụ Nhân viên.");
        }
    }
}
