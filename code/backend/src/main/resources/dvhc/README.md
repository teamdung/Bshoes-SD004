# Danh mục đơn vị hành chính (UC-AD-40)

`don-vi-hanh-chinh.json`: 34 tỉnh / thành phố và 3.321 phường / xã theo sắp xếp đơn vị hành chính
hai cấp, hiệu lực từ 01/07/2025 (không còn cấp quận / huyện).

```json
[{ "ma": 1, "ten": "Thành phố Hà Nội", "phuong": [{ "ma": 4, "ten": "Phường Ba Đình" }, ...] }, ...]
```

- `ma` là mã đơn vị hành chính chuẩn (mã tỉnh, mã phường / xã), lưu vào `dia_chi.ma_tinh` / `dia_chi.ma_phuong`.
- Nguồn: provinces.open-api.vn, `GET /api/v2/?depth=2`, tải ngày 29/10/2026. File nằm trong repo để
  app chạy demo không cần gọi API ngoài.
- Backend đọc file một lần khi khởi động (`DonViHanhChinhService`) và trả cho frontend qua
  `GET /api/dvhc`.
