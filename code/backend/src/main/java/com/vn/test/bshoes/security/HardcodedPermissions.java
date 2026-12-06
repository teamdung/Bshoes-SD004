package com.vn.test.bshoes.security;

import java.util.List;
import java.util.Map;

/**
 * UC-AD-17, phương án (b): CSDL mới không có nhan_vien_quyen / vai_tro.quyen, nên quyền
 * cố định theo vai_tro.ma_vai_tro. Muốn đổi quyền của một vai trò thì sửa ở đây.
 *
 * Mỗi mã phải là một {@code key} trong frontend/src/config/screens.js (SCREENS) và là
 * giá trị trong {@link ScreenPermissions} — ScreenPermissionsTest kiểm tra điều này.
 */
public final class HardcodedPermissions {

    /** Toàn quyền: frontend giãn ra mọi SCREENS, ScreenPermissions.allows() cho qua hết. */
    public static final String ALL = "*";

    /** Mọi mã màn hình hợp lệ, cùng thứ tự với SCREENS. */
    public static final List<String> SCREENS = List.of(
            "dashboard", "san-pham", "hoa-don", "dat-truoc", "nhan-vien",
            "khach-hang", "lich-su", "tra-hang", "phieu-giam-gia", "he-thong", "chat", "lich-lam-viec", "ca-ban-hang");

    private static final Map<String, List<String>> BY_ROLE = Map.of(
            // Quản lý: mọi màn trừ Hệ thống.
            "MANAGER", List.of("dashboard", "san-pham", "hoa-don", "dat-truoc", "nhan-vien",
                    "khach-hang", "lich-su", "tra-hang", "phieu-giam-gia", "chat", "lich-lam-viec", "ca-ban-hang"),   // #226 / #253: lịch, chấm công, ca bán hàng
            // Nhân viên: bán hàng tại quầy (cần tra/thêm khách), hóa đơn + giao hàng (#188: màn Đơn giao hàng
            // gộp vào Hóa Đơn — "lich-su"), đặt trước, trả hàng (#36, UC-AD-24).
            "STAFF", List.of("hoa-don", "lich-su", "dat-truoc", "khach-hang", "tra-hang", "chat")   // #203: chat với khách
    );

    private HardcodedPermissions() {
    }

    public static boolean isFullAccess(String maVaiTro) {
        return "ADMIN".equals(maVaiTro);
    }

    /** Danh sách mã màn hình của vai trò; ADMIN -> ["*"], vai trò lạ -> rỗng. */
    public static List<String> getPermissionsList(String maVaiTro) {
        if (maVaiTro == null) return List.of();   // Map.of không nhận khóa null
        if (isFullAccess(maVaiTro)) return List.of(ALL);
        return BY_ROLE.getOrDefault(maVaiTro, List.of());
    }

    /** CSV dùng cho LoginResponse.quyen và ScreenPermissions.allows(). */
    public static String getPermissionsCsv(String maVaiTro) {
        return String.join(",", getPermissionsList(maVaiTro));
    }
}
