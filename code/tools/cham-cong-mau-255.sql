/*
   #255: chấm công mẫu cho các lịch làm việc đã qua mà chưa chấm (để bảng chấm công khi demo trông thực tế).
   Theo id_lich % 10: 0 vắng, 1–2 đi muộn 6–19 phút, 3 về sớm 10–30 phút, còn lại đúng giờ (vào sớm 0–10′, ra muộn 0–8′).
   Giờ lưu UTC. Chỉ thêm cho lịch chưa có chấm công → chạy lại không sao, không đụng chấm công thật.
   Máy mới tạo bảng cham_cong lần đầu (backend khởi động / sqlBshoes.sql) đã tự thêm.
   sqlcmd -S localhost -U sa -P <mk> -d BShoes -C -I -f 65001 -i code/tools/cham-cong-mau-255.sql
*/
INSERT INTO cham_cong (id_lich, gio_vao, gio_ra)
SELECT l.id_lich,
       DATEADD(MINUTE, CASE WHEN l.id_lich % 10 IN (1, 2) THEN 6 + l.id_lich % 14 ELSE -(l.id_lich % 11) END, x.bd),
       DATEADD(MINUTE, CASE WHEN l.id_lich % 10 = 3 THEN -(10 + l.id_lich % 21) ELSE l.id_lich % 9 END, x.kt)
FROM lich_lam_viec l
JOIN ca_lam_viec c ON c.id_ca = l.id_ca
CROSS APPLY (SELECT DATEADD(HOUR, -7, CAST(l.ngay_lam AS DATETIME) + CAST(c.gio_bat_dau AS DATETIME)) AS bd,
                    DATEADD(HOUR, -7, CAST(l.ngay_lam AS DATETIME) + CAST(c.gio_ket_thuc AS DATETIME)) AS kt) x
WHERE l.da_huy = 0 AND l.id_lich % 10 <> 0
  AND l.ngay_lam < CAST(DATEADD(HOUR, 7, SYSUTCDATETIME()) AS DATE)
  AND NOT EXISTS (SELECT 1 FROM cham_cong cc WHERE cc.id_lich = l.id_lich);
GO
