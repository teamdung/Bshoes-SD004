/*
   #221: bảng cấu hình điểm thưởng + loại giao dịch điểm mới + cột mốc báo hết hạn.
   Máy đang dùng CSDL cũ chạy 1 lần (chạy lại không sao); máy dựng mới từ sqlBshoes.sql đã có (mục 25d2).
   sqlcmd -S localhost -U sa -P <mk> -d BShoes -C -I -i code/tools/diem-thuong-221.sql
*/
/* #221: cấu hình chương trình điểm thưởng (1 dòng, id = 1) — quản lý sửa ở màn Điểm thưởng. */
IF OBJECT_ID('cau_hinh_diem') IS NULL
CREATE TABLE cau_hinh_diem
(
    id INT NOT NULL,
    phan_tram_tich INT NOT NULL,            -- % tiền hàng quy ra điểm
    gia_tri_diem INT NOT NULL,              -- 1 điểm = ? ₫
    toi_da_phan_tram_don INT NOT NULL,      -- dùng điểm tối đa % tiền hàng
    nguong_bac BIGINT NOT NULL,             -- chi tiêu 12 tháng để lên Bạc / Vàng
    nguong_vang BIGINT NOT NULL,
    he_so_dong DECIMAL(4, 2) NOT NULL,
    he_so_bac DECIMAL(4, 2) NOT NULL,
    he_so_vang DECIMAL(4, 2) NOT NULL,
    thang_het_han INT NOT NULL,             -- ví điểm hết hạn sau N tháng không có đơn Hoàn thành
    ngay_bao_truoc INT NOT NULL,            -- báo khách trước N ngày
    diem_sn_dong INT NOT NULL,              -- điểm tặng sinh nhật theo hạng
    diem_sn_bac INT NOT NULL,
    diem_sn_vang INT NOT NULL,
    gui_email BIT NOT NULL,                 -- gửi email khi tặng sinh nhật / báo hết hạn (chuông luôn có)
    nguoi_cap_nhat NVARCHAR(100) NULL,
    ngay_cap_nhat DATETIME NULL,
    CONSTRAINT PK_cau_hinh_diem PRIMARY KEY (id),
    CONSTRAINT CK_cau_hinh_diem_mot_dong CHECK (id = 1)
);
GO
IF NOT EXISTS (SELECT 1 FROM cau_hinh_diem)
    INSERT INTO cau_hinh_diem (id, phan_tram_tich, gia_tri_diem, toi_da_phan_tram_don, nguong_bac, nguong_vang,
                               he_so_dong, he_so_bac, he_so_vang, thang_het_han, ngay_bao_truoc,
                               diem_sn_dong, diem_sn_bac, diem_sn_vang, gui_email)
    VALUES (1, 1, 1000, 50, 5000000, 15000000, 1.0, 1.5, 2.0, 12, 30, 50, 100, 200, 0);
GO
/* #221: thêm loại giao dịch điểm: điều chỉnh thủ công, tặng sinh nhật, hết hạn */
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_lsd_loai' AND definition LIKE '%HET_HAN%')
BEGIN
    IF EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_lsd_loai') ALTER TABLE lich_su_diem DROP CONSTRAINT CK_lsd_loai;
    ALTER TABLE lich_su_diem ADD CONSTRAINT CK_lsd_loai
        CHECK (loai IN ('TICH', 'DUNG', 'HOAN_DUNG', 'TRU_TICH', 'DIEU_CHINH', 'SINH_NHAT', 'HET_HAN'));
END
GO
/* #221: mốc hoạt động đã báo "điểm sắp hết hạn" (không báo lặp cho cùng một mốc) */
IF COL_LENGTH('khach_hang', 'bao_het_han_diem_moc') IS NULL
    ALTER TABLE khach_hang ADD bao_het_han_diem_moc DATETIME NULL;
GO
