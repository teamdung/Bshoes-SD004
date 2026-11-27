/*
   Đổi mã mọi hóa đơn sang dạng HD + ngày tháng năm - giờ phút, ví dụ HD12112026-1126
   (giống MaHoaDon ở backend). ngay_tao lưu giờ UTC nên cộng 7 giờ ra giờ Việt Nam. Nhiều hóa đơn cùng một
   phút: đơn đầu (id nhỏ nhất) giữ mã gốc, các đơn sau thêm -2, -3…
   Chạy lại nhiều lần vẫn ra cùng kết quả.

   Cách chạy trên DB đang dùng (đổi tên DB nếu khác):
     sqlcmd -S localhost,1433 -U sa -P <mật khẩu> -d BShoes -I -f 65001 -i code/tools/doi-ma-hoa-don.sql
*/
SET NOCOUNT ON;

WITH m AS (
    SELECT id_hoa_don,
           'HD' + FORMAT(DATEADD(HOUR, 7, ngay_tao), 'ddMMyyyy-HHmm') AS goc,
           ROW_NUMBER() OVER (PARTITION BY FORMAT(DATEADD(HOUR, 7, ngay_tao), 'ddMMyyyy-HHmm') ORDER BY id_hoa_don) AS n
    FROM hoa_don
)
UPDATE h
SET ma_hoa_don = CASE WHEN m.n = 1 THEN m.goc ELSE m.goc + '-' + CAST(m.n AS VARCHAR(3)) END
FROM hoa_don h
JOIN m ON m.id_hoa_don = h.id_hoa_don;

PRINT CONCAT(N'Đã đổi mã ', @@ROWCOUNT, N' hóa đơn');
