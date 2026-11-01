package com.vn.test.bshoes.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Lưu ảnh / video khách tải lên (đánh giá UC-AD-44, bằng chứng trả hàng UC-AD-52) vào thư mục
 * uploads, phục vụ lại ở /api/uploads/**. Kiểu tệp xét theo chữ ký đầu tệp, không tin
 * Content-Type trình duyệt gửi.
 */
@Service
public class TepTaiLenService {

    /** Ảnh: giao diện thu nhỏ trước khi gửi nên giới hạn 1MB. */
    public static final long TOI_DA_ANH = 1_048_576L;
    /** Video ngắn: tối đa 15MB. */
    public static final long TOI_DA_VIDEO = 15L * 1_048_576L;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    /** ".jpg" / ".png" / ".webp" theo chữ ký đầu tệp; null = không phải ảnh nhận được. */
    public static String duoiAnh(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return ".jpg";
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') return ".png";
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') return ".webp";
        return null;
    }

    /** ".mp4" / ".mov" (hộp ftyp) / ".webm" (EBML); null = không phải video nhận được. */
    public static String duoiVideo(byte[] b) {
        if (b.length >= 12 && b[4] == 'f' && b[5] == 't' && b[6] == 'y' && b[7] == 'p') {
            return (b[8] == 'q' && b[9] == 't') ? ".mov" : ".mp4";
        }
        if (b.length >= 4 && (b[0] & 0xFF) == 0x1A && (b[1] & 0xFF) == 0x45 && (b[2] & 0xFF) == 0xDF && (b[3] & 0xFF) == 0xA3) {
            return ".webm";
        }
        return null;
    }

    /** Lưu ảnh, trả đường dẫn /api/uploads/&lt;tienTo&gt;-&lt;uuid&gt;.&lt;đuôi&gt;. */
    public String luuAnh(MultipartFile file, String tienTo) {
        byte[] b = docTep(file, TOI_DA_ANH, "Ảnh phải nhỏ hơn 1MB.");
        String duoi = duoiAnh(b);
        if (duoi == null) throw new IllegalArgumentException("Chỉ nhận ảnh JPG, PNG hoặc WebP.");
        return ghi(b, tienTo, duoi);
    }

    /** Lưu ảnh hoặc video (bằng chứng trả hàng); trả [đường dẫn, "anh" | "video"]. */
    public String[] luuAnhHoacVideo(MultipartFile file, String tienTo) {
        byte[] b = docTep(file, TOI_DA_VIDEO, "Video tối đa 15MB.");
        String duoi = duoiAnh(b);
        if (duoi != null) {
            if (b.length >= TOI_DA_ANH) throw new IllegalArgumentException("Ảnh phải nhỏ hơn 1MB.");
            return new String[]{ghi(b, tienTo, duoi), "anh"};
        }
        duoi = duoiVideo(b);
        if (duoi == null) throw new IllegalArgumentException("Chỉ nhận ảnh JPG / PNG / WebP hoặc video MP4 / WebM / MOV.");
        return new String[]{ghi(b, tienTo, duoi), "video"};
    }

    private static byte[] docTep(MultipartFile file, long toiDa, String quaLon) {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("Chưa chọn tệp.");
        if (file.getSize() >= toiDa) throw new IllegalArgumentException(quaLon);
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Không đọc được tệp", e);
        }
    }

    private String ghi(byte[] b, String tienTo, String duoi) {
        try {
            Path dir = Path.of(uploadDir);
            Files.createDirectories(dir);
            String ten = tienTo + "-" + UUID.randomUUID() + duoi;
            Files.write(dir.resolve(ten), b);
            return "/api/uploads/" + ten;
        } catch (IOException e) {
            throw new UncheckedIOException("Không lưu được tệp", e);
        }
    }
}
