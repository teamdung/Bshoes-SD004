package com.vn.test.bshoes.service;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Quy tắc yêu cầu trả hàng kèm bằng chứng (UC-AD-52) — hàm thuần để test không cần CSDL.
 */
public final class TraHangRules {

    private TraHangRules() {
    }

    /** Lý do trả hàng chọn sẵn; "Khác" phải kèm mô tả: "Khác: …". */
    public static final List<String> LY_DO_TRA = List.of(
            "Sai size", "Lỗi sản phẩm", "Giao sai mẫu / màu", "Không giống mô tả", "Khác");

    public static final int TOI_DA_ANH = 5;
    public static final int TOI_DA_VIDEO = 1;
    public static final int LOAI_ANH = 0;
    public static final int LOAI_VIDEO = 1;

    /** Đường dẫn do TepTaiLenService tạo cho bằng chứng trả hàng. */
    static final Pattern ANH = Pattern.compile("^/api/uploads/th-[0-9a-f\\-]{36}\\.(jpg|png|webp)$");
    static final Pattern VIDEO = Pattern.compile("^/api/uploads/th-[0-9a-f\\-]{36}\\.(mp4|webm|mov)$");

    /** Lý do hợp lệ của một dòng trả hàng: một lý do chọn sẵn, hoặc "Khác: &lt;mô tả&gt;". */
    public static boolean lyDoHopLe(String lyDo) {
        String l = lyDo == null ? "" : lyDo.trim();
        if (LY_DO_TRA.subList(0, LY_DO_TRA.size() - 1).contains(l)) return true;
        return l.startsWith("Khác:") && !l.substring("Khác:".length()).isBlank();
    }

    /**
     * Kiểm tra bằng chứng gửi kèm. Trả hàng: ít nhất 1 ảnh. Mọi loại: tối đa 5 ảnh, 1 video, chỉ
     * nhận đường dẫn tệp đã tải lên qua API của hệ thống.
     *
     * @return null nếu hợp lệ, ngược lại là câu báo lỗi cho khách
     */
    public static String loiBangChung(List<String> anh, List<String> video, boolean batBuocAnh) {
        List<String> a = anh == null ? List.of() : anh;
        List<String> v = video == null ? List.of() : video;
        if (batBuocAnh && a.isEmpty()) return "Cần ít nhất 1 ảnh chụp sản phẩm để gửi yêu cầu trả hàng.";
        if (a.size() > TOI_DA_ANH) return "Tối đa " + TOI_DA_ANH + " ảnh.";
        if (v.size() > TOI_DA_VIDEO) return "Tối đa " + TOI_DA_VIDEO + " video.";
        if (a.stream().anyMatch(u -> u == null || !ANH.matcher(u).matches())) return "Ảnh bằng chứng không hợp lệ.";
        if (v.stream().anyMatch(u -> u == null || !VIDEO.matcher(u).matches())) return "Video bằng chứng không hợp lệ.";
        return null;
    }
}
