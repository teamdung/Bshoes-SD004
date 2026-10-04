# BShoes — Tài liệu dự án

> Đồ án tốt nghiệp (DATN): **BShoes — Website quản lý và bán giày**.
> Tài liệu mô tả mục tiêu, phạm vi, chức năng, cách cài đặt và quy ước của dự án dựa trên mã nguồn hiện tại (`D:\DATN\code`) và tài liệu thiết kế mới (`doc/2607_BShoesWeb.pdf` — ERD, `doc/erd_thuc_the_chuc_nang.drawio` — sơ đồ phân rã chức năng).
> Nhãn trạng thái: **Đã có** = chạy được trong code; **Một phần** = có nhưng chưa đủ theo thiết kế mới; **Kế hoạch** = có trong tài liệu mới, chưa có code.
> Cập nhật: 2026-10-04. Kiến trúc chi tiết: xem [architecture.md](architecture.md). Giao diện: xem [frontend-design-system.md](frontend-design-system.md).

## 1. Mục tiêu

- Số hóa hoạt động của một cửa hàng giày: quản lý sản phẩm theo biến thể (màu × size), tồn kho, bán hàng tại quầy, đơn giao hàng, khách hàng, nhân viên, khuyến mãi, bảo hành/trả hàng và báo cáo doanh thu.
- Mở kênh bán online đơn giản cho khách: xem sản phẩm, đặt hàng COD, tra cứu đơn, đặt trước hàng hết.
- Chuyển ứng dụng desktop NetBeans Swing cũ sang kiến trúc web hiện đại (Spring Boot REST + Vue 3 SPA), giữ đúng nghiệp vụ cũ và mở rộng theo thiết kế mới.

## 2. Phạm vi

**Trong phạm vi**

- Một cửa hàng (không đa chi nhánh), một kho.
- Hai giao diện trong cùng một SPA: **Cửa hàng** (công khai) và **Quản trị** (nhân viên đăng nhập).
- Thanh toán tại quầy (tiền mặt, chuyển khoản/thẻ xác nhận thủ công) và COD cho đơn online.
- Phân quyền theo màn hình cho từng nhân viên.

**Ngoài phạm vi (hiện tại)**

- Cổng thanh toán online (VNPay, MoMo…), tích hợp đơn vị vận chuyển, tính phí ship tự động.
- Ứng dụng di động native, đa ngôn ngữ, đa tiền tệ.
- Tài khoản khách hàng — có trong sơ đồ chức năng mới nhưng **chưa** được mô hình hóa trong ERD (xem mục 4).

## 3. Tác nhân (actors) và vai trò

| Tác nhân | Mô tả | Cách truy cập |
|---|---|---|
| Khách hàng (khách vãng lai) | Xem sản phẩm, đặt hàng COD, tra cứu đơn theo SĐT, xác nhận đã nhận hàng, đăng ký đặt trước | Storefront `/home`, không đăng nhập |
| Quản trị (`ADMIN`) | Toàn quyền (`quyen = *`) | Đăng nhập nhân viên |
| Quản lý (`QL`) | Mọi màn quản trị | Đăng nhập nhân viên |
| Nhân viên bán hàng (`NV`) | Doanh thu, Bán hàng, Giao hàng, Đặt trước, Bảo hành | Đăng nhập nhân viên |
| Kế toán (`KT`) | Doanh thu, Lịch sử, Khuyến mãi | Đăng nhập nhân viên |
| Bảo hành (`BH`) | Bảo hành, Lịch sử | Đăng nhập nhân viên |
| Nhập kho (`NK`) | Sản phẩm, Đặt trước | Đăng nhập nhân viên |

Các vai trò trên là **template** seed trong `vai_tro.quyen`; quyền thực tế của từng nhân viên lưu ở `nhan_vien_quyen` và có thể chỉnh trong tab Phân quyền. Thiết kế mới còn tách vai trò **NV kiểm tra** và **NV duyệt** cho phiếu trả hàng (cột `id_nv_kiem_tra`, `id_nv_duyet`) — **Kế hoạch**.

## 4. Danh sách chức năng

Đối chiếu sơ đồ phân rã chức năng (`erd_thuc_the_chuc_nang.drawio`) với code và checklist `backend/docs/checklist/feature-backlog.csv` (170 mục: 166 Implemented, 1 Partial, 1 Not implemented, 2 Legacy).

### 4.1. Customer view

| Nhóm | Chức năng | Trạng thái | Ghi chú / nơi cài đặt |
|---|---|---|---|
| Sản phẩm | Danh mục sản phẩm | Đã có | `HomeView`, `/api/loai-san-pham` |
| | Tìm kiếm / lọc sản phẩm | Đã có | Lọc danh mục, sắp xếp giá/bán chạy, tìm không dấu (`utils/catalog.js`) |
| | Xem chi tiết sản phẩm | Đã có | `SanPhamDetailView` (`/san-pham/:id`) |
| | Chọn size & màu | Đã có | Đánh dấu biến thể hết hàng |
| | Xem giá & tồn kho | Đã có | |
| | Đặt trước sản phẩm | Đã có | `DatTruocModal`, chỉ khi tồn = 0 |
| Tài khoản | Đăng nhập | **Kế hoạch** | Chỉ có đăng nhập nhân viên |
| | Đăng ký | **Kế hoạch** | `khach_hang` chưa có cột tài khoản/mật khẩu |
| | Thông tin cá nhân | **Kế hoạch** | |
| | Quản lý địa chỉ | **Kế hoạch** (phía khách) | Bảng `dia_chi` và CRUD phía quản trị đã có |
| Mua hàng | Đặt hàng | Đã có | Giỏ hàng localStorage → `POST /api/gio-hang/checkout` (COD) |
| | Tra cứu đơn hàng | Đã có | Theo số điện thoại |
| | Thanh toán | **Một phần** | Chỉ COD; chưa có thanh toán online |
| Đổi trả / Bảo hành | Yêu cầu trả hàng | **Kế hoạch** | Bảng `phieu_tra_hang` |
| | Theo dõi xử lý | **Kế hoạch** | |
| | Đổi mới / Hoàn tiền | **Kế hoạch** | `hinh_thuc_xu_ly`, `id_spct_doi_moi`, `so_tien_hoan` |

### 4.2. Seller / Admin view

| Nhóm | Chức năng | Trạng thái | Ghi chú / nơi cài đặt |
|---|---|---|---|
| Quản lý sản phẩm | Loại SP, Chất liệu, Kiểu dáng, Kiểu cổ giày, Kiểu dây giày, Thương hiệu, Xuất xứ, Kích cỡ, Màu sắc | Đã có | Tab Danh mục / Thuộc tính trong `SanPhamView`; import/export CSV |
| | Sản phẩm | Đã có | CRUD, xóa mềm, thùng rác/khôi phục, import/export JSON |
| | Chi tiết sản phẩm / biến thể | Đã có | Bắt buộc có giá, màu, size (Bean Validation) |
| | Tồn kho | Đã có | Nhập kho `POST /san-pham-chi-tiet/{id}/nhap-kho` |
| | Giá bán | Đã có | `don_gia` (code có thêm `gia_nhap`) |
| | Hình ảnh | Đã có | Upload ≤ 1MB hoặc chọn từ kho ảnh có sẵn |
| | Thời hạn bảo hành theo SP, ngày dự kiến về hàng | **Kế hoạch** | Cột mới `thoi_han_bao_hanh`, `ngay_du_kien` |
| Quản lý bán hàng | Hóa đơn (POS tại quầy) | Đã có | Tối đa 3 hóa đơn chờ, quét QR/barcode, in hóa đơn |
| | Chi tiết hóa đơn | Đã có | |
| | Trạng thái đơn hàng | Đã có | 0 Chờ, 1 Thành công, 2 Huỷ, 3 Chờ giao, 4 Đã giao, 5 Trả hàng |
| | Thanh toán | Đã có | Tiền mặt / Chuyển khoản VietQR (xác nhận tay) / Thẻ / kết hợp; áp phiếu giảm giá |
| | Lịch sử hóa đơn | Đã có | `LichSuView`, bảng `lich_su_hoa_don` |
| | Giao hàng | Đã có | `DonHangView`: tab theo trạng thái, đánh dấu đã giao, trả hàng |
| | Hoàn trả 1 dòng hàng tại POS | **Một phần** | Chỉ đổi nhãn trên màn, không hoàn kho (F-POS-07) |
| Quản lý khách hàng | Danh sách khách hàng | Đã có | Tìm kiếm, thêm/sửa, xóa mềm |
| | Địa chỉ khách hàng | Đã có | `/api/dia-chi` |
| Khuyến mãi | Phiếu giảm giá, điều kiện giảm, thời gian áp dụng, số lượng | Đã có | Kiểm tra hợp lệ lúc áp dụng (`VoucherRules`), trừ lượt nguyên tử |
| Trả hàng & Bảo hành | Phiếu trả hàng / bảo hành | **Một phần** | Có phiếu bảo hành kiểu cũ (`bao_hanh`) và trả nguyên hóa đơn; chưa có `phieu_tra_hang` |
| | Kiểm tra điều kiện | **Kế hoạch** | `dat_dieu_kien`, `trong_han` |
| | Duyệt yêu cầu | **Kế hoạch** | `id_nv_duyet`, `ket_qua_duyet` |
| | Đổi mới / Hoàn tiền | **Kế hoạch** | |
| | Sản phẩm trả về | **Kế hoạch** | Bảng `san_pham_tra_ve` |
| Đặt trước | Quản lý phiếu đặt trước, chuyển thành đơn | Đã có | `DatTruocView` (không có trong sơ đồ chức năng mới, nhưng có bảng `dat_truoc`) |
| Quản lý nhân viên | Danh sách nhân viên | Đã có | |
| | Vai trò / Phân quyền | Đã có | Ma trận nhân viên × màn hình, áp template vai trò |
| | Tài khoản | Đã có | Mật khẩu chưa mã hóa (F-AUTH-08) |
| | Trạng thái | Đã có | |
| Báo cáo / Thống kê | Doanh thu | Đã có | Theo ngày/tháng/năm, dòng tiền, xuất Excel |
| | Bán hàng | Đã có | Top SP, trending |
| | Tồn kho | **Kế hoạch** | Chưa có báo cáo tồn kho riêng |
| | Hiệu quả hoạt động | Đã có (diễn giải) | ROI, retention khách hàng |
| Hệ thống | Thông tin phiên, tải/xóa log client | Đã có | `HeThongView` |

## 5. Phân rã module

| Module | Frontend (view / panel) | Backend (controller → service) | Bảng chính |
|---|---|---|---|
| Xác thực & phân quyền | `LoginView`, `useAuth`, `config/screens.js`, `PhanQuyenPanel`, `VaiTroPanel` | `AuthController`, `ApiAuthFilter`, `NhanVienQuyenService`, `VaiTroService` | `nhan_vien`, `vai_tro`, `nhan_vien_quyen` |
| Cửa hàng (storefront) | `HomeView`, `SanPhamDetailView`, `GioHangView`, `useCart` | `SanPhamController`, `SanPhamChiTietController` (GET công khai), `GioHangController` | `san_pham`, `san_pham_chi_tiet`, `hoa_don` |
| Sản phẩm & thuộc tính | `SanPhamView`, `DanhMucPanel`, `ThuocTinhPanel`, `ImagePicker` | `SanPhamQlController`, `SanPhamChiTietController`, 9 controller thuộc tính, `UploadController` | `san_pham`, `san_pham_chi_tiet`, bảng thuộc tính |
| Bán hàng tại quầy | `HoaDonView`, `useHoaDon`, `QrScanner`, `AddKhachHangModal` | `HoaDonController` → `HoaDonServiceImpl` | `hoa_don`, `hoa_don_chi_tiet`, `lich_su_hoa_don` |
| Giao hàng | `DonHangView` | `HoaDonController` (`da-giao`, `tra-hang`) | `hoa_don` |
| Lịch sử hóa đơn | `LichSuView` | `LichSuHoaDonController`, `HoaDonChiTietController` | `lich_su_hoa_don` |
| Đặt trước | `DatTruocView`, `DatTruocModal` | `DatTruocController` | `dat_truoc` |
| Bảo hành / Trả hàng | `BaoHanhView` | `BaoHanhController` (+ **kế hoạch**: controller phiếu trả hàng) | `bao_hanh` → `phieu_tra_hang`, `san_pham_tra_ve` |
| Khách hàng | `KhachHangView` | `KhachHangController`, `DiaChiController` | `khach_hang`, `dia_chi` |
| Nhân viên | `NhanVienView` | `NhanVienController` | `nhan_vien` |
| Khuyến mãi | `PhieuGiamGiaView` | `PhieuGiamGiaController`, `VoucherRules` | `phieu_giam_gia`, view `view_phieu_giam_gia_hoat_dong` |
| Thống kê | `DashboardView` (Chart.js), `useThongKe` | `ThongKeController` → `ThongKeRepository` | `hoa_don`, `hoa_don_chi_tiet` |
| Hệ thống & log | `HeThongView`, `utils/logger.js` | `ClientLogController`, `RequestLoggingFilter`, `PingController` | — (file log) |

## 6. Cài đặt và chạy

### 6.1. Yêu cầu

- **JDK 17** (`JAVA_HOME` trỏ tới JDK 17).
- **Node.js 20+ / npm 10+**.
- **Microsoft SQL Server** (cổng 1433) và công cụ chạy script (SSMS / Azure Data Studio / `sqlcmd`).
- Internet ở lần build đầu (Maven wrapper và npm tải dependency).

### 6.2. Cơ sở dữ liệu

1. Tạo CSDL rỗng tên `BShoes` (các lệnh `CREATE DATABASE` ở đầu script đang bị comment):
   ```sql
   CREATE DATABASE BShoes;
   ```
2. Chạy toàn bộ `code/sqlBshoes.sql` trên CSDL **mới** (script dựa vào thứ tự IDENTITY để khớp khóa ngoại của dữ liệu seed). Script tạo bảng, seed dữ liệu mẫu (vai trò, nhân viên, sản phẩm, phiếu giảm giá 2025–2030…), view `view_phieu_giam_gia_hoat_dong` và function `tinh_tien_giam_gia`.
3. Cấu hình kết nối trong `code/backend/src/main/resources/application.properties` (`spring.datasource.*`) cho đúng máy của bạn. Không commit mật khẩu thật; khi triển khai nên truyền qua biến môi trường, ví dụ `SPRING_DATASOURCE_PASSWORD`.

> Script SQL đang được cập nhật để khớp ERD mới. Sau khi kéo bản mới, chạy lại script trên CSDL mới.

### 6.3. Backend (cổng 8085)

```bash
cd code/backend
./mvnw -DskipTests compile        # Windows PowerShell: .\mvnw.cmd -DskipTests compile
./mvnw spring-boot:run            # khởi động được cả khi DB chưa sẵn sàng (chế độ degraded)
./mvnw test                       # unit test, không cần DB
```

Tùy chọn: `-Dspring-boot.run.jvmArguments="-DLOG_DIR=/duong/dan/log"` để đổi thư mục log; `-Dapp.cors.origins=http://host:port` khi frontend chạy khác origin.

### 6.4. Frontend (cổng 5173)

```bash
cd code/frontend
npm ci                 # cài đúng theo package-lock.json
npm run dev            # http://localhost:5173, proxy /api -> http://localhost:8085
npm test               # vitest
npm run build          # build ra dist/
npm run preview        # phục vụ bản build ở :4173 (có cùng proxy)
```

API ở máy khác: `VITE_API_TARGET=http://192.168.1.50:8085 npm run dev`.

### 6.5. Đăng nhập và kiểm tra nhanh

- Mở `http://localhost:5173/login`, đăng nhập bằng một tài khoản nhân viên trong dữ liệu seed (bảng `nhan_vien`). Hệ thống điều hướng về màn hình đầu tiên mà vai trò được phép.
- Nút **"Vào demo"** cho phép xem giao diện khi backend tắt: mọi màn hiện banner đỏ "ĐANG HIỂN THỊ DỮ LIỆU DEMO".
- Storefront: `http://localhost:5173/home`. Style guide: `/style-guide`.
- Bản xem trước tĩnh không cần build: mở `code/backend/preview/index.html` (dữ liệu mock, cần Internet để tải CDN).

## 7. Cấu trúc thư mục

```
D:\DATN
├─ doc/                                  Tài liệu dự án (thư mục này)
│  ├─ README.md                          Mục lục tài liệu
│  ├─ architecture.md                    Tài liệu kiến trúc
│  ├─ project-overview.md                Tài liệu dự án (file này)
│  ├─ frontend-design-system.md          Design system frontend
│  ├─ 2607_BShoesWeb.pdf                 ERD mô hình dữ liệu mới
│  ├─ erd_thuc_the_chuc_nang.drawio      Sơ đồ phân rã chức năng (Customer / Seller-Admin)
│  └─ erd_generated_from_sql.drawio      ERD sinh từ sqlBshoes.sql (đang được tạo)
└─ code/
   ├─ sqlBshoes.sql                      Schema + seed SQL Server (CSDL BShoes)
   ├─ backend/                           Spring Boot API
   │  ├─ pom.xml, mvnw, mvnw.cmd
   │  ├─ src/main/java/com/vn/test/bshoes/
   │  │  ├─ config/  security/  controller/  service/(impl/)  repository/  entity/  dto/
   │  │  └─ BshoesApplication.java
   │  ├─ src/main/resources/             application.properties, logback-spring.xml, templates/ (legacy)
   │  ├─ src/test/                       Unit test + application.properties cho test
   │  ├─ docs/                           Checklist chức năng/test, spec & plan các phase
   │  ├─ preview/                        Bản HTML xem trước không cần build
   │  └─ ref/BShoes_lts/                 Ứng dụng NetBeans cũ (chỉ tham khảo, không build)
   └─ frontend/                          Vue 3 + Vite SPA
      ├─ package.json, vite.config.js, vitest.config.js, index.html
      ├─ public/images/shoes/            Kho ảnh giày mẫu
      └─ src/
         ├─ api/  composables/  components/{layout,ui,panels}/  config/
         ├─ router/  styles/  utils/  mock/  views/
         └─ main.js, App.vue
```

## 8. Quy ước code và đặt tên

### 8.1. Chung

- **Ngôn ngữ miền tiếng Việt không dấu** cho tên bảng, cột, lớp, biến nghiệp vụ (`HoaDon`, `soLuongTon`, `phieu_giam_gia`); từ kỹ thuật giữ tiếng Anh (`Controller`, `Repository`, `findAll`, `create`).
- Chuỗi hiển thị và thông báo lỗi bằng **tiếng Việt có dấu**.
- Comment giải thích *tại sao*; được phép viết tiếng Việt hoặc tiếng Anh.

### 8.2. CSDL

- Bảng và cột `snake_case`: `san_pham_chi_tiet`, `so_luong_ton`.
- Khóa chính `id_<ten_bang>` (ngoại lệ: `lich_su_hoa_don.id`); khóa ngoại cùng tên với khóa chính được tham chiếu.
- Mã nghiệp vụ `ma_<...>`, tên `ten_<...>`; cột trạng thái `trang_thai`, xóa mềm `trang_thai_xoa`.
- Cột audit: `nguoi_tao(_ma)`, `nguoi_cap_nhat`, `ngay_tao(_ma)`, `ngay_cap_nhat` (tên chưa đồng nhất giữa các bảng — giữ nguyên theo ERD).
- Chuỗi có dấu dùng `nvarchar`, tiền dùng `money`.

### 8.3. Backend (Java)

- Gói theo tầng: `controller`, `service` (interface) + `service/impl` (`<Ten>ServiceImpl`), `repository` (`<Ten>Repository`), `entity`, `dto` (`<Ten>Dto`, `<HanhDong>Request`/`Response`).
- Entity: tên lớp `PascalCase` theo bảng; trường quan hệ đặt tiền tố `id` và giữ kiểu entity (`private HoaDon idHoaDon;`) — sinh từ reverse-engineering.
- Inject qua constructor; `@Transactional` ở service (`readOnly = true` cho truy vấn).
- Controller REST dưới `/api/<ten-mien-kebab-case>`; CRUD thuộc tính: `PUT` không có `{id}` trên path (id nằm trong body).
- Lỗi nghiệp vụ: ném `IllegalArgumentException` (dữ liệu sai) / `IllegalStateException` (trạng thái không cho phép) với thông điệp tiếng Việt; `GlobalExceptionHandler` chuyển thành JSON.
- Quan hệ lazy phải fetch-join trong repository vì `open-in-view=false`.
- Không thêm stored procedure/trigger mới; logic nằm ở service. Ngoại lệ đã có: `tinh_tien_giam_gia`, `view_phieu_giam_gia_hoat_dong`.

### 8.4. Frontend (Vue)

- Component `PascalCase.vue`; view kết thúc bằng `View` (`HoaDonView.vue`); primitive chung tiền tố `App` (`AppButton`, `AppModal`).
- Composable `useXxx.js`; module API `src/api/<mien>.js` export đối tượng `<mien>Api` (`khachHangApi.findAll()`…).
- Dùng `<script setup>`; props có kiểu và mặc định; sự kiện v-model theo chuẩn `update:modelValue` / `update:open`.
- Route path kebab-case trùng `key` màn hình trong `config/screens.js`; thêm màn quản trị mới = thêm 1 mục `SCREENS` + route + `ScreenPermissions` ở backend.
- Test đặt cạnh file nguồn: `<ten>.test.js`.
- Chi tiết UI: xem [frontend-design-system.md](frontend-design-system.md).

### 8.5. Quy trình chất lượng

- `backend/docs/checklist/CHECKLIST-RULES.md`: quy tắc R1–R12 cho checklist chức năng/test; mỗi vòng review chạy lại toàn bộ regression (`docs/regression-checklist.md`).
- Spec và kế hoạch theo phase: `backend/docs/superpowers/specs/`, `backend/docs/superpowers/plans/`.

## 9. Thuật ngữ (glossary)

| Thuật ngữ | Giải thích |
|---|---|
| SP / Sản phẩm | Mẫu giày (bảng `san_pham`), gắn các thuộc tính chung |
| SPCT / Biến thể / Sản phẩm chi tiết | Một tổ hợp sản phẩm × màu × size, có giá, tồn kho, ảnh (`san_pham_chi_tiet`) |
| Thuộc tính | Danh mục phụ: loại SP, chất liệu, kiểu dáng, kiểu cổ giày, kiểu dây giày, thương hiệu, xuất xứ, kích cỡ, màu sắc |
| HĐ / Hóa đơn | Đơn bán (`hoa_don`), tại quầy hoặc giao hàng |
| HĐCT | Dòng hàng của hóa đơn (`hoa_don_chi_tiet`) |
| Hóa đơn chờ | Hóa đơn `trang_thai = 0` đang được lập tại quầy |
| POS | Point of Sale — màn Bán hàng tại quầy |
| COD | Cash on Delivery — thanh toán khi nhận hàng |
| PGG / Phiếu giảm giá / Voucher | Mã khuyến mãi (`phieu_giam_gia`) |
| Đặt trước | Khách đăng ký mua biến thể đang hết hàng (`dat_truoc`) |
| Phiếu trả hàng | Yêu cầu trả/đổi/bảo hành cho một dòng hóa đơn (`phieu_tra_hang`, thiết kế mới) |
| Sản phẩm trả về | Hàng khách gửi lại, được kiểm tra trước khi nhập kho/hủy (`san_pham_tra_ve`) |
| Xóa mềm | Đánh dấu `trang_thai_xoa = 1` thay vì xóa bản ghi |
| Màn hình (screen key) | Khóa quyền như `hoa-don`, `san-pham` dùng chung cho sidebar, router và API |
| Template quyền | Danh sách màn mặc định của một vai trò (`vai_tro.quyen`) |
| Storefront | Giao diện cửa hàng công khai cho khách |
| Dữ liệu demo / mock | Dữ liệu giả trong `frontend/src/mock` hiển thị khi API lỗi |
| DTO | Data Transfer Object — đối tượng JSON trao đổi giữa API và SPA |
