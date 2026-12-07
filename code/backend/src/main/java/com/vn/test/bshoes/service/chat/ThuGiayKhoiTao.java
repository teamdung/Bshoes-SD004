package com.vn.test.bshoes.service.chat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * #251: khi backend khởi động, tự tạo phần CSDL của "Thử giày cùng BShoes" nếu máy chưa có (giống
 * code/tools/thu-giay-245.sql): bảng thu_giay_tin (+ cột da_xoa, chỉ mục) và 3 khóa cấu hình giới hạn lượt.
 * Có rồi thì bỏ qua — không xóa / sửa dữ liệu nào khác. Máy trong nhóm chỉ cần đặt ANTHROPIC_API_KEY,
 * OPENAI_API_KEY rồi chạy nhánh main. Lỗi (vd tài khoản CSDL không có quyền tạo bảng) chỉ ghi log, backend vẫn chạy.
 */
@Component
@org.springframework.core.annotation.Order(10)   // sau NangCapCsdl (#262)
public class ThuGiayKhoiTao implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ThuGiayKhoiTao.class);

    static final List<String> LENH = List.of(
            """
            IF OBJECT_ID('thu_giay_tin') IS NULL
            CREATE TABLE thu_giay_tin
            (
                id_tin INT IDENTITY(1,1) NOT NULL,
                id_khach_hang INT NOT NULL,
                nguoi_gui VARCHAR(10) NOT NULL,
                noi_dung NVARCHAR(4000) NOT NULL CONSTRAINT DF_tgt_nd DEFAULT N'',
                anh VARCHAR(300) NULL,
                san_pham NVARCHAR(MAX) NULL,
                thoi_gian DATETIME2(0) NOT NULL,
                da_xoa BIT NOT NULL CONSTRAINT DF_tgt_xoa DEFAULT 0,
                CONSTRAINT PK_thu_giay_tin PRIMARY KEY (id_tin),
                CONSTRAINT FK_tgt_khach FOREIGN KEY (id_khach_hang) REFERENCES khach_hang(id_khach_hang),
                CONSTRAINT CK_tgt_nguoi_gui CHECK (nguoi_gui IN ('KHACH', 'AI'))
            )""",
            "IF COL_LENGTH('thu_giay_tin', 'da_xoa') IS NULL "
                    + "ALTER TABLE thu_giay_tin ADD da_xoa BIT NOT NULL CONSTRAINT DF_tgt_xoa DEFAULT 0",
            "IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_tgt_khach') "
                    + "CREATE INDEX IX_tgt_khach ON thu_giay_tin (id_khach_hang, id_tin)",
            "IF NOT EXISTS (SELECT 1 FROM cau_hinh WHERE khoa = 'thu_giay.tin_ngay') INSERT INTO cau_hinh (khoa, gia_tri) VALUES ('thu_giay.tin_ngay', '20')",
            "IF NOT EXISTS (SELECT 1 FROM cau_hinh WHERE khoa = 'thu_giay.anh_ngay') INSERT INTO cau_hinh (khoa, gia_tri) VALUES ('thu_giay.anh_ngay', '5')",
            "IF NOT EXISTS (SELECT 1 FROM cau_hinh WHERE khoa = 'thu_giay.tao_anh_ngay') INSERT INTO cau_hinh (khoa, gia_tri) VALUES ('thu_giay.tao_anh_ngay', '3')");

    private final JdbcTemplate jdbc;

    public ThuGiayKhoiTao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        khoiTao();
    }

    /** Chạy lần lượt các lệnh (mỗi lệnh tự kiểm tra đã có chưa); trả true nếu không lệnh nào lỗi. */
    public boolean khoiTao() {
        boolean ok = true;
        for (String l : LENH) {
            try {
                jdbc.execute(l);
            } catch (RuntimeException e) {
                ok = false;
                log.warn("Thử giày: không tự tạo được phần CSDL ({}). Chạy tay code/tools/thu-giay-245.sql.", e.getMessage());
            }
        }
        return ok;
    }
}
