/*
   #245: Thử giày cùng BShoes — lịch sử chat AI tư vấn phối giày của khách đã đăng nhập + giới hạn mỗi ngày.
   Máy đang dùng CSDL cũ chạy 1 lần (chạy lại không sao); máy dựng mới từ sqlBshoes.sql đã có (mục 25d5).
   sqlcmd -S localhost -U sa -P <mk> -d BShoes -C -I -f 65001 -i code/tools/thu-giay-245.sql
*/
IF OBJECT_ID('thu_giay_tin') IS NULL
CREATE TABLE thu_giay_tin
(
    id_tin INT IDENTITY(1,1) NOT NULL,
    id_khach_hang INT NOT NULL,
    nguoi_gui VARCHAR(10) NOT NULL,             /* KHACH | AI */
    noi_dung NVARCHAR(4000) NOT NULL CONSTRAINT DF_tgt_nd DEFAULT N'',
    anh VARCHAR(300) NULL,                      /* /api/uploads/thu-giay/... — tự xóa sau 30 ngày (để NULL) */
    san_pham NVARCHAR(MAX) NULL,                /* JSON các thẻ sản phẩm AI gợi ý */
    thoi_gian DATETIME2(0) NOT NULL,            /* giờ VN */
    da_xoa BIT NOT NULL CONSTRAINT DF_tgt_xoa DEFAULT 0,   /* khách xóa cuộc trò chuyện: tin khách gửi hôm nay ẩn đi nhưng vẫn tính lượt */
    CONSTRAINT PK_thu_giay_tin PRIMARY KEY (id_tin),
    CONSTRAINT FK_tgt_khach FOREIGN KEY (id_khach_hang) REFERENCES khach_hang(id_khach_hang),
    CONSTRAINT CK_tgt_nguoi_gui CHECK (nguoi_gui IN ('KHACH', 'AI'))
);
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_tgt_khach')
    CREATE INDEX IX_tgt_khach ON thu_giay_tin (id_khach_hang, id_tin);
GO
IF NOT EXISTS (SELECT 1 FROM cau_hinh WHERE khoa = 'thu_giay.tin_ngay')
    INSERT INTO cau_hinh (khoa, gia_tri) VALUES ('thu_giay.tin_ngay', '20');
IF NOT EXISTS (SELECT 1 FROM cau_hinh WHERE khoa = 'thu_giay.anh_ngay')
    INSERT INTO cau_hinh (khoa, gia_tri) VALUES ('thu_giay.anh_ngay', '5');
/* #247: số ảnh thử giày AI tạo cho mỗi khách / ngày */
IF NOT EXISTS (SELECT 1 FROM cau_hinh WHERE khoa = 'thu_giay.tao_anh_ngay')
    INSERT INTO cau_hinh (khoa, gia_tri) VALUES ('thu_giay.tao_anh_ngay', '3');
GO
