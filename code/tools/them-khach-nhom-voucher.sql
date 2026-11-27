/*
   #201: 3 khách mẫu để mỗi nhóm khách của phiếu giảm giá cá nhân (#199) có ít nhất 1 khách
   tại thời điểm chạy:
     KH901  Hạng Vàng      — 1 đơn Hoàn thành ≥ 15 triệu, 30 ngày trước
     KH902  Lâu không mua  — 1 đơn Hoàn thành 120 ngày trước
     KH903  Sinh nhật      — ngày sinh trong tháng hiện tại, chưa mua
   Ngày tháng tính theo lúc chạy (giờ lưu UTC như Hibernate, mã hóa đơn theo giờ VN như MaHoaDon).
   Không sửa khách / đơn có sẵn, không trừ tồn (đơn lịch sử). Đã có KH901–KH903 thì bỏ qua.
   Khối này cũng nằm trong code/sqlBshoes.sql (mục 25b).

   Chạy trên DB đang dùng (đổi tên DB nếu khác):
     sqlcmd -S localhost,1433 -U sa -P <mật khẩu> -d BShoes -I -f 65001 -i code/tools/them-khach-nhom-voucher.sql
*/
SET NOCOUNT ON;

IF NOT EXISTS (SELECT 1 FROM khach_hang WHERE ma_khach_hang IN ('KH901', 'KH902', 'KH903'))
BEGIN
    DECLARE @now DATETIME = SYSUTCDATETIME();
    DECLARE @homNayVN DATE = CAST(DATEADD(HOUR, 7, @now) AS DATE);
    DECLARE @cash INT = (SELECT id_phuong_thuc_thanh_toan FROM phuong_thuc_thanh_toan WHERE ma_phuong_thuc = 'CASH');
    DECLARE @nv INT = (SELECT TOP 1 id_nhan_vien FROM nhan_vien ORDER BY id_nhan_vien);
    DECLARE @maNv NVARCHAR(50) = (SELECT ma_nhan_vien FROM nhan_vien WHERE id_nhan_vien = @nv);

    -- biến thể đắt nhất đang có giá: dùng cho cả 2 đơn
    DECLARE @spct INT, @sku VARCHAR(50), @tenSp NVARCHAR(255), @gia DECIMAL(19, 2);
    SELECT TOP 1 @spct = ct.id_san_pham_chi_tiet, @sku = ct.sku, @tenSp = sp.ten_san_pham, @gia = ct.don_gia
    FROM san_pham_chi_tiet ct JOIN san_pham sp ON sp.id_san_pham = ct.id_san_pham
    WHERE ct.don_gia > 0 AND ct.trang_thai_xoa = 0
    ORDER BY ct.don_gia DESC, ct.id_san_pham_chi_tiet;

    -- khách
    INSERT INTO khach_hang (ma_khach_hang, ten_khach_hang, gioi_tinh, so_dien_thoai, email, dia_chi, ngay_sinh,
                            ngay_tao_ma, ngay_cap_nhat, trang_thai, trang_thai_xoa)
    VALUES
    ('KH901', N'Trương Hoàng Kim', N'Nữ', '0919000901', 'hoangkim.kh901@example.com', N'Hà Nội',
     '1990-04-12', DATEADD(DAY, -60, @now), @now, 1, 0),
    ('KH902', N'Lý Văn Lâu', N'Nam', '0919000902', 'vanlau.kh902@example.com', N'Hải Phòng',
     '1993-08-20', DATEADD(DAY, -200, @now), @now, 1, 0),
    ('KH903', N'Mai Thu Sinh', N'Nữ', '0919000903', 'thusinh.kh903@example.com', N'Hà Nội',
     DATEFROMPARTS(1998, MONTH(@homNayVN), 15), DATEADD(DAY, -45, @now), @now, 1, 0);

    -- 2 đơn Hoàn thành mua tại quầy: KH901 ≥ 15 triệu 30 ngày trước, KH902 1 đôi 120 ngày trước
    DECLARE @don TABLE (ma_khach VARCHAR(20), so_ngay INT, so_luong INT);
    INSERT INTO @don VALUES ('KH901', 30, CEILING(15000000 / @gia) + 1), ('KH902', 120, 1);

    DECLARE @maKhach VARCHAR(20), @soNgay INT, @sl INT, @t DATETIME, @idKhach INT, @tong DECIMAL(19, 2), @idHd INT;
    DECLARE c CURSOR LOCAL FAST_FORWARD FOR SELECT ma_khach, so_ngay, so_luong FROM @don;
    OPEN c;
    FETCH NEXT FROM c INTO @maKhach, @soNgay, @sl;
    WHILE @@FETCH_STATUS = 0
    BEGIN
        SET @t = DATEADD(DAY, -@soNgay, @now);
        SET @tong = @gia * @sl;
        SELECT @idKhach = id_khach_hang FROM khach_hang WHERE ma_khach_hang = @maKhach;

        INSERT INTO hoa_don (id_khach_hang, id_nhan_vien, ma_hoa_don, tong_tien_ban_dau, tien_giam_gia, tong_tien_phai_tra,
                             tong_tien_da_thanh_toan, tien_con_thieu, ten_nguoi_nhan, so_dien_thoai, ghi_chu,
                             nguoi_tao, ngay_tao, ngay_cap_nhat, trang_thai, loai_hoa_don)
        SELECT @idKhach, @nv, 'HD' + FORMAT(DATEADD(HOUR, 7, @t), 'ddMMyyyy-HHmm'), @tong, 0, @tong,
               @tong, 0, k.ten_khach_hang, k.so_dien_thoai, N'Mua tại cửa hàng (dữ liệu mẫu nhóm khách #201)',
               @maNv, @t, @t, 3, 0
        FROM khach_hang k WHERE k.id_khach_hang = @idKhach;
        SET @idHd = SCOPE_IDENTITY();

        INSERT INTO hoa_don_chi_tiet (id_hoa_don, id_san_pham_chi_tiet, sku, ten_san_pham, don_gia, so_luong, tien_giam, thanh_tien, ngay_tao)
        VALUES (@idHd, @spct, @sku, @tenSp, @gia, @sl, 0, @tong, @t);

        INSERT INTO thanh_toan_hoa_don (id_hoa_don, id_phuong_thuc_thanh_toan, so_tien, thoi_gian_thanh_toan, trang_thai, ghi_chu, nguoi_tao, ngay_tao)
        VALUES (@idHd, @cash, @tong, @t, 1, N'Thanh toán đủ bằng tiền mặt', @maNv, @t);

        INSERT INTO lich_su_hoa_don (id_hoa_don, id_nhan_vien, trang_thai_cu, trang_thai_moi, ghi_chu, thoi_gian_thay_doi, nguoi_tao, ngay_tao)
        VALUES (@idHd, @nv, NULL, 0, N'Tạo hóa đơn', @t, @maNv, @t),
               (@idHd, @nv, 0, 3, N'Hoàn thành giao dịch', DATEADD(MINUTE, 5, @t), @maNv, @t);

        FETCH NEXT FROM c INTO @maKhach, @soNgay, @sl;
    END
    CLOSE c;
    DEALLOCATE c;

    PRINT N'Đã thêm 3 khách mẫu nhóm voucher (KH901–KH903) và 2 đơn hoàn thành';
END
ELSE
    PRINT N'Đã có KH901–KH903 — bỏ qua';
