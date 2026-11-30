package com.vn.test.bshoes.service.chat;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * #211: lưu ảnh gửi trong box chat (khách và nhân viên). Chỉ nhận JPG / PNG / WEBP ≤ 5 MB, kiểm tra theo chữ ký
 * đầu file (không tin Content-Type trình duyệt gửi). Lưu ở {app.upload.dir}/chat, phục vụ qua /api/uploads/chat/...
 */
@Service
public class ChatAnhService {

    public static final long TOI_DA_BYTE = 5L * 1024 * 1024;

    private final Path thuMuc;

    public ChatAnhService(@Value("${app.upload.dir:uploads}") String uploadDir) {
        this.thuMuc = Path.of(uploadDir, "chat");
    }

    /** Đuôi file theo chữ ký đầu file; không phải ảnh được nhận thì null. */
    static String duoi(byte[] b) {
        if (b == null || b.length < 12) return null;
        if ((b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return ".jpg";
        if ((b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') return ".png";
        if (b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F' && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') return ".webp";
        return null;
    }

    /** Kiểm tra rồi lưu; trả đường dẫn để hiển thị. */
    public String luu(byte[] noiDung) {
        if (noiDung == null || noiDung.length == 0) throw new IllegalArgumentException("Chưa chọn ảnh.");
        if (noiDung.length > TOI_DA_BYTE) throw new IllegalArgumentException("Ảnh tối đa 5 MB.");
        String duoi = duoi(noiDung);
        if (duoi == null) throw new IllegalArgumentException("Chỉ gửi được ảnh JPG, PNG hoặc WEBP.");
        String ten = UUID.randomUUID() + duoi;
        try {
            Files.createDirectories(thuMuc);
            Files.write(thuMuc.resolve(ten), noiDung);
        } catch (IOException e) {
            throw new UncheckedIOException("Không lưu được ảnh", e);
        }
        return "/api/uploads/chat/" + ten;
    }
}
