# BShoes — Luồng màn hình

> Tài liệu **A-4**: từ mỗi màn hình, bấm nút nào thì đi tới đâu (màn khác, modal hay gọi API). Mã màn hình M-xx và mã UC lấy từ [use-case-va-man-hinh.md](use-case-va-man-hinh.md) (A-3).
> Mỗi module có **người phụ trách**. Người đó giữ phần luồng của module mình luôn đúng với code: khi thêm hoặc sửa nút, cập nhật bảng tương ứng trong cùng PR.
> Nguồn: `code/frontend/src/router/index.js`, `config/screens.js` và các file `views/*.vue`. Cập nhật: 2026-10-08.

## 1. Sơ đồ điều hướng tổng thể

Nét liền là luồng đã có, nét đứt là luồng sẽ làm (Kế hoạch).

```mermaid
flowchart LR
    subgraph KH["Phía khách (công khai)"]
        M02["M-02 Trang chủ<br/>/home"]
        M03["M-03 Chi tiết SP<br/>/san-pham/:id"]
        M04["M-04 Giỏ hàng<br/>/gio-hang"]
        M17["M-17 Đăng ký<br/>/dang-ky"]
        M18["M-18 Đăng nhập khách<br/>/dang-nhap"]
        M19["M-19 Tài khoản của tôi<br/>/tai-khoan"]
        M20["M-20 Đổi trả<br/>/doi-tra"]
    end
    subgraph QT["Phía quản trị (cần đăng nhập NV)"]
        M01["M-01 Đăng nhập NV<br/>/login"]
        SB{{"Sidebar<br/>(lọc theo quyền)"}}
        M05["M-05 Doanh thu /"]
        M06["M-06 Sản phẩm"]
        M07["M-07 Bán hàng (POS)"]
        M08["M-08 Giao hàng"]
        M09["M-09 Đặt trước"]
        M10["M-10 Nhân viên"]
        M11["M-11 Khách hàng"]
        M12["M-12 Lịch sử"]
        M13["M-13 Bảo hành"]
        M14["M-14 Khuyến mãi"]
        M15["M-15 Hệ thống"]
        M21["M-21 Phiếu trả hàng"]
    end

    M02 -- "bấm ảnh / tên SP" --> M03
    M02 -- "icon giỏ hàng" --> M04
    M02 -- "Theo dõi đơn hàng (footer)" --> M04
    M02 -- "Đăng nhập (header)" --> M01
    M02 -- "icon Trang quản trị" --> M05
    M03 -- "Mua ngay / icon giỏ" --> M04
    M03 -- "Tiếp tục mua sắm" --> M02
    M04 -- "Tiếp tục mua sắm / Mua tiếp" --> M02
    M01 -- "Đăng nhập thành công" --> SB
    M01 -- "Xem cửa hàng" --> M02
    SB --> M05 & M06 & M07 & M08 & M09 & M10 & M11 & M12 & M13 & M14 & M15
    SB -.-> M21
    M05 -- "Quản lý sản phẩm →" --> M06
    M15 -- "Đăng xuất" --> M01

    M02 -. "Đăng nhập (header, thay cho M-01)" .-> M18
    M18 -. "Chưa có tài khoản? Đăng ký" .-> M17
    M17 -. "Đăng ký xong" .-> M18
    M18 -. "Đăng nhập thành công" .-> M02
    M02 -. "icon tài khoản" .-> M19
    M19 -. "Yêu cầu đổi trả (tab Đơn hàng)" .-> M20
    M19 -. "tab Đổi trả → xem phiếu" .-> M20
```

**Luật chung của router** (`router/index.js`):
- Các route công khai là `login`, `home`, `gio-hang`, `san-pham-detail`, `style-guide`. Mọi route khác: chưa đăng nhập thì chuyển về `/login?redirect=<đường dẫn>`.
- Đã đăng nhập nhưng không có quyền vào màn đó thì chuyển về màn đầu tiên vai trò được phép (`landingRoute`).
- API trả 401 (hết phiên) thì chuyển về `/login?expired=1`.
- Đường dẫn không tồn tại thì chuyển về `/`.
- Màn mới phía khách (M-17 → M-20) phải được thêm vào danh sách `PUBLIC`, hoặc dùng guard riêng cho khách. **Không** dùng chung guard của nhân viên.

## 2. Phân công theo module

| Module | Màn hình | Phụ trách | Nhánh |
|---|---|---|---|
| Sản phẩm | M-02, M-03, M-06, M-09 | **Dũng** | `feature/02-san-pham-kho` |
| Tài khoản & nhân sự | M-01, M-10, M-11, M-15, M-17, M-18, M-19 (tab Thông tin, Địa chỉ) | **Hiếu** | `feature/01-auth-nhan-vien` |
| Mua hàng & bán hàng | M-04, M-05, M-07, M-08, M-12, M-14, M-19 (tab Đơn hàng) | **Ngọc** | `feature/03-ban-hang-thong-ke` |
| Đổi trả / Bảo hành | M-13, M-20, M-21, M-19 (tab Đổi trả) | **Trường** | `feature/04-storefront-tra-hang` |
| Dùng chung | M-16 Style guide, layout (`AppSidebar`, `AppHeader`) | Ai sửa thì báo nhóm trước | — |

M-19 có 4 tab do 3 người làm. Hiếu dựng khung màn và 2 tab Thông tin, Địa chỉ. Ngọc thêm tab Đơn hàng, Trường thêm tab Đổi trả.

## 3. Module Sản phẩm — Dũng

### M-02 Trang chủ cửa hàng (`/home`)

| Nút / thao tác | Đi tới / kết quả | UC |
|---|---|---|
| Logo BShoes | `/home` | UC-SP-01 |
| Danh mục trên thanh nav | Lọc lưới sản phẩm tại chỗ | UC-SP-01 |
| Ô tìm kiếm + nút kính lúp | Lọc lưới tại chỗ (bỏ dấu tiếng Việt) | UC-SP-02 |
| Sắp xếp giá / bán chạy | Sắp xếp lưới tại chỗ | UC-SP-02 |
| Bấm ảnh / tên sản phẩm | M-03 `/san-pham/:id` | UC-SP-03 |
| Thêm vào giỏ (trên thẻ SP) | Thêm vào giỏ localStorage + toast. Bị chặn khi tồn = 0 | UC-MH-01 |
| Đặt trước (thẻ SP hết hàng) | Mở modal `DatTruocModal` | UC-SP-06 |
| Icon giỏ hàng | M-04 `/gio-hang` | UC-MH-01 |
| Icon Trang quản trị | `/` → nếu chưa đăng nhập thì M-01 | — |
| Đăng nhập (header) | Hiện tại: M-01 (đăng nhập NV). **Kế hoạch:** M-18 | UC-TK-02 |
| Footer "Theo dõi đơn hàng" | M-04 (tab Đơn của tôi) | UC-MH-02 |
| Footer "Chính sách bảo hành" | Hiện tại trỏ `/bao-hanh` (màn quản trị) nên khách bị đẩy về `/login`. **Cần sửa**, trỏ sang trang chính sách hoặc M-20 | UC-DT-01 |
| API lỗi | Hiện banner đỏ "ĐANG HIỂN THỊ DỮ LIỆU DEMO" + nút Thử lại | — |

### M-03 Chi tiết sản phẩm (`/san-pham/:id`)

| Nút / thao tác | Đi tới / kết quả | UC |
|---|---|---|
| Chọn màu / size | Đổi biến thể, cập nhật giá và tồn. Biến thể hết hàng bị đánh dấu | UC-SP-04, UC-SP-05 |
| − / + số lượng | Đổi số lượng trong khoảng 1 … tồn | UC-SP-05 |
| Thêm vào giỏ | Thêm vào giỏ + toast, ở lại trang | UC-MH-01 |
| Mua ngay | Thêm vào giỏ → M-04 | UC-MH-01 |
| Đặt trước (biến thể hết hàng) | Mở `DatTruocModal` | UC-SP-06 |
| Tiếp tục mua sắm / logo | M-02 | — |
| Icon giỏ hàng | M-04 | — |
| Không tìm thấy SP → "Về trang chủ" | M-02 | UC-SP-03 |

### M-06 Sản phẩm (quản trị, `/san-pham`)

| Tab / nút | Kết quả | UC |
|---|---|---|
| Tab Sản phẩm / Sản phẩm chi tiết / Danh mục / Thuộc tính | Đổi tab trong màn | UC-AD-01 → 03 |
| Tạo mới / Lưu (Sửa) / Làm mới | Gọi API tạo / sửa, hoặc xóa trắng form | UC-AD-02, UC-AD-03 |
| Ẩn (Xóa mềm) | Xóa mềm (`trang_thai_xoa = 1`) | UC-AD-02, UC-AD-03 |
| Xem danh sách bị ẩn | Mở modal "Sản phẩm đã ẩn" / "Biến thể đã ẩn" → nút khôi phục | UC-AD-02, UC-AD-03 |
| Chọn ảnh / Upload | Mở `ImagePicker` / tải ảnh ≤ 1MB | UC-AD-06 |
| Thêm biến thể cho SP | Chuyển sang tab Sản phẩm chi tiết, lọc sẵn theo SP | UC-AD-03 |
| Nhập (kho) | `POST /san-pham-chi-tiet/{id}/nhap-kho` | UC-AD-04 |
| Xuất / Import JSON | Tải file JSON / chọn file để nhập | UC-AD-02 |
| **Kế hoạch:** ô Thời hạn bảo hành, Ngày dự kiến | Lưu cùng form SP / biến thể | UC-SP-07 |

### M-09 Đặt trước (`/dat-truoc`)

| Tab / nút | Kết quả | UC |
|---|---|---|
| Tab Tất cả / Chờ hàng / Đã có hàng / Đã chuyển đơn / Đã hủy. **Theo CSDL mới:** Đang chờ, Đã thông báo, Đã chuyển đơn, Hủy | Lọc danh sách | UC-AD-12 |
| Chọn dòng → cập nhật trạng thái / Chuyển đơn | Chuyển đơn thì tạo hóa đơn chờ + trừ kho | UC-AD-12 |
| Xóa (icon thùng rác) | Xóa phiếu đặt trước (có xác nhận) | UC-AD-12 |

## 4. Module Tài khoản & nhân sự — Hiếu

### M-01 Đăng nhập nhân viên (`/login`)

| Nút | Đi tới / kết quả | UC |
|---|---|---|
| Đăng nhập | Thành công: về `?redirect=` nếu có quyền, không thì về `landingRoute` của vai trò. Thất bại: hiện thông báo lỗi | UC-AD-19 |
| Vào demo (Admin) | Vào giao diện offline, các màn hiện banner dữ liệu demo | UC-AD-19 |
| Xem cửa hàng | M-02 | — |

### Khung quản trị (sidebar + header, mọi màn M-05 → M-15)

| Nút | Đi tới | Ghi chú |
|---|---|---|
| Mục trên sidebar | Màn tương ứng trong `SCREENS` | Chỉ hiện các màn nhân viên có quyền |
| Đăng xuất (sidebar) | Xóa phiên → M-01 | |
| Xem cửa hàng (header) | M-02 | |

### M-10 Nhân viên (`/nhan-vien`)

| Tab / nút | Kết quả | UC |
|---|---|---|
| Tab Danh sách | Tạo mới / Lưu (Sửa) / Làm mới / Xoá (có xác nhận) | UC-AD-16, UC-AD-18 |
| Tab Phân quyền | Ma trận nhân viên × màn hình | UC-AD-17 |
| Tab Vai trò (template) | Sửa danh sách màn mặc định của vai trò | UC-AD-17 |

### M-11 Khách hàng (`/khach-hang`)

| Tab / nút | Kết quả | UC |
|---|---|---|
| Tab Khách hàng: Tạo mới / Lưu (Sửa) / Làm mới / Xoá | CRUD khách hàng (xóa mềm) | UC-AD-13 |
| Tab Địa chỉ: chọn khách → Thêm địa chỉ / Tạo mới / Lưu (Sửa) / Làm mới | CRUD địa chỉ của khách đang chọn | UC-AD-14 |

### M-15 Hệ thống (`/he-thong`)

| Nút | Kết quả |
|---|---|
| Đăng xuất | Xác nhận → xóa phiên → M-01 |
| Tải file log / Xoá log | Tải hoặc xóa log phía client |

### Màn mới (Kế hoạch)

| Màn | Nút | Đi tới / kết quả | UC |
|---|---|---|---|
| M-18 Đăng nhập khách | Đăng nhập | Thành công: về trang trước đó (hoặc M-02). Thất bại: hiện lỗi | UC-TK-02 |
| | Chưa có tài khoản? Đăng ký | M-17 | UC-TK-01 |
| M-17 Đăng ký | Đăng ký | Thành công: M-18 (điền sẵn tài khoản). Trùng hoặc sai dữ liệu: hiện lỗi tại ô | UC-TK-01 |
| | Đã có tài khoản? Đăng nhập | M-18 | — |
| Header storefront (khi đã đăng nhập) | Icon tài khoản | M-19 | UC-TK-03 |
| | Đăng xuất | Xóa phiên khách → M-02 | UC-TK-02 |
| M-19 tab Thông tin | Lưu / Đổi mật khẩu | `PUT` hồ sơ của chính mình | UC-TK-03 |
| M-19 tab Địa chỉ | Thêm / Sửa / Xóa / Đặt mặc định | CRUD địa chỉ của chính mình | UC-TK-04 |
| M-19 (chưa đăng nhập) | — | Chuyển về M-18 kèm `?redirect=/tai-khoan` | UC-TK-02 |

## 5. Module Mua hàng & bán hàng — Ngọc

### M-04 Giỏ hàng (`/gio-hang`)

| Nút / tab | Đi tới / kết quả | UC |
|---|---|---|
| Tab Giỏ hàng / Đơn của tôi | Đổi tab | — |
| − / + số lượng, icon xóa dòng, Xoá hết giỏ | Sửa giỏ localStorage. Chặn vượt tồn (toast) | UC-MH-01 |
| Đặt hàng | `POST /api/gio-hang/checkout` → màn xác nhận (mã đơn) | UC-MH-01 |
| Màn xác nhận → Xem đơn của tôi | Tab Đơn của tôi + tra cứu | UC-MH-02 |
| Màn xác nhận → Mua tiếp | M-02 | — |
| Tra cứu (theo SĐT) | Danh sách đơn | UC-MH-02 |
| Đã nhận hàng | `PUT /nhan-hang/{id}`, đóng đơn | UC-MH-02 |
| Tiếp tục mua sắm / Mua sắm ngay (giỏ trống) | M-02 | — |
| **Kế hoạch:** chọn địa chỉ đã lưu, ô mã giảm giá, chọn COD / chuyển khoản | Ở trong form đặt hàng | UC-MH-01, UC-MH-03 |
| **Kế hoạch:** M-19 tab Đơn hàng | Danh sách đơn của khách đăng nhập | UC-MH-02 |

### M-07 Bán hàng tại quầy (`/hoa-don`)

| Nút | Kết quả | UC |
|---|---|---|
| Tạo hóa đơn | Tạo hóa đơn chờ (tối đa 3) | UC-AD-07 |
| Quét QR / Nhập mã | Mở `QrScanner` → thêm SP theo mã | UC-AD-08 |
| Nhập tay | Mở modal nhập mã → Thêm | UC-AD-08 |
| Thêm vào giỏ (lưới SP) | Thêm dòng + trừ kho | UC-AD-08 |
| Tăng / Giảm số lượng / Bỏ sản phẩm | Sửa dòng, hoàn kho tương ứng | UC-AD-08 |
| Hoàn trả (1 dòng) | Hiện chỉ đổi nhãn, **chưa hoàn kho** (F-POS-07) | UC-DT-06 |
| Tra cứu (SĐT) / Thêm khách hàng mới | Gán khách / mở modal thêm khách → Lưu & gán | UC-AD-13 |
| Tab Hóa đơn / Đặt hàng | Bán tại quầy / tạo đơn giao | UC-AD-07, UC-AD-10 |
| Thanh toán | Chuyển khoản: mở modal VietQR → "Đã chuyển khoản". Tiền mặt / thẻ: gọi API ngay → in hóa đơn | UC-AD-09 |
| Giao hàng (thanh toán) | Tạo đơn trạng thái Chờ giao | UC-AD-10 |
| Phiếu tạm tính | In phiếu tạm tính | UC-AD-09 |
| Hủy | Hủy hóa đơn, hoàn kho | UC-AD-07 |

### M-08 Giao hàng (`/don-hang`)

| Tab / nút | Kết quả | UC |
|---|---|---|
| Tab trạng thái (hiện tại: Tất cả, Chờ, Thành công, Chờ giao, Đã giao, Trả hàng, Huỷ). **Theo CSDL mới:** Chờ xác nhận, Đã xác nhận, Đang giao, Hoàn thành, Đã hủy | Lọc đơn | UC-AD-10 |
| **Kế hoạch:** Xác nhận thanh toán (đơn chuyển khoản) | Dòng `thanh_toan_hoa_don` 0 → 1 | UC-MH-03 |
| Đã giao (đơn Chờ giao) | `POST /{id}/da-giao` | UC-AD-10 |
| Trả hàng (đơn 1/3/4) | `POST /{id}/tra-hang`: trả nguyên đơn + hoàn kho. Sẽ được thay bằng luồng phiếu trả hàng | UC-DT-01 |
| In hóa đơn / Thêm khách hàng | In / mở modal thêm khách | UC-AD-10 |

### M-12 Lịch sử hóa đơn (`/lich-su`)

| Nút | Kết quả | UC |
|---|---|---|
| Lọc trạng thái / tìm kiếm | Lọc bảng | UC-AD-11 |
| Chi tiết | Mở modal "Hoá đơn HDxx" | UC-AD-11 |
| Trong modal: In hóa đơn / Đánh dấu Đã giao / Trả hàng / Đóng | In / đổi trạng thái / trả nguyên đơn / đóng modal | UC-AD-11 |

### M-14 Khuyến mãi (`/phieu-giam-gia`)

| Nút | Kết quả | UC |
|---|---|---|
| Thêm phiếu / Sửa | Mở modal "Thêm/Sửa phiếu giảm giá" → Lưu / Huỷ | UC-AD-15 |
| Xoá | Xác nhận → xóa | UC-AD-15 |
| **Kế hoạch:** tab Chương trình giảm giá → Thêm / Sửa / Gán biến thể | Modal chương trình, chọn biến thể và giá sau giảm | UC-AD-25 |

### M-05 Doanh thu (`/`)

| Nút | Kết quả | UC |
|---|---|---|
| Chọn năm / kỳ | Vẽ lại biểu đồ | UC-AD-20 → 22 |
| Xuất Excel | Tải file .xls | UC-AD-20 |
| "Quản lý sản phẩm →" | M-06 | — |
| **Kế hoạch:** khối Báo cáo tồn kho | — | UC-AD-23 |

## 6. Module Đổi trả / Bảo hành — Trường

### M-13 Bảo hành (`/bao-hanh`, mô hình cũ)

CSDL mới không còn bảng `bao_hanh`. Các nút dưới đây giữ nguyên trên giao diện, nhưng dữ liệu chuyển sang `phieu_tra_hang` với `loai_phieu = 1` (UC-AD-24).

| Nút | Kết quả | UC |
|---|---|---|
| Tab trạng thái (Tất cả, Chờ xác thực, Chờ lấy hàng, Hết hạn, Thành công, Hỏng/Hoàn trả) | Lọc danh sách | UC-AD-24 |
| Tìm kiếm / Đặt lại / Làm mới | Lọc / xóa lọc / tải lại | UC-AD-24 |
| Thêm mới | Modal "Thêm mới đơn bảo hành" → Lưu / Huỷ | UC-AD-24 |
| Xác nhận xử lý | Lưu trạng thái mới của phiếu đang chọn | UC-AD-24 |
| Hủy phiếu / Hủy đơn | Xác nhận → hủy | UC-AD-24 |
| In phiếu bảo hành | In | UC-AD-24 |
| Export / Import | Xuất CSV / nhập file | UC-AD-24 |

### Màn mới (Kế hoạch)

| Màn | Nút | Đi tới / kết quả | UC |
|---|---|---|---|
| M-19 tab Đơn hàng | Yêu cầu đổi trả (trên dòng hàng của đơn Đã giao) | M-20 form tạo phiếu, điền sẵn dòng hóa đơn | UC-DT-01 |
| M-20 Tạo yêu cầu | Gửi yêu cầu | Tạo `phieu_tra_hang` → chuyển sang chi tiết phiếu `/doi-tra/:id` | UC-DT-01 |
| | Huỷ | Quay lại M-19 | — |
| M-19 tab Đổi trả | Bấm 1 phiếu | M-20 chi tiết `/doi-tra/:id`, có thanh tiến trình trạng thái | UC-DT-02 |
| M-21 Phiếu trả hàng (quản trị) | Tab trạng thái (0 Chờ kiểm tra, 1 Chờ duyệt, 2 Hợp lệ, 3 Từ chối, 4 Hoàn tất) + lọc loại phiếu (Trả hàng / Bảo hành) | Lọc danh sách | UC-DT-04 |
| | Kiểm tra (phiếu trạng thái 0) | Modal kiểm tra: đạt điều kiện, trong hạn (tự tính), ghi chú → Lưu → trạng thái 1 | UC-DT-04 |
| | Duyệt / Từ chối (phiếu trạng thái 1) | Modal duyệt: kết quả, ghi chú → Lưu → trạng thái 2 hoặc 3 | UC-DT-05 |
| | Xử lý (phiếu trạng thái 2): Trả lại khách / Đổi mới / Hoàn tiền | Chọn hình thức → cập nhật kho/tiền → trạng thái 4 | UC-DT-03 |
| | Sản phẩm trả về | Nhập lại kho (cộng tồn) / Trả nhà máy | UC-DT-06 |
