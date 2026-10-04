# BShoes — Frontend Design System

> Nguồn: `code/frontend/src/styles/` (`_tokens.scss`, `_bootstrap.scss`, `app.scss`), `src/components/{ui,layout}/`, các view trong `src/views/`, và trang sống **`/style-guide`** (`StyleGuideView.vue`).
> `backend/preview/assets/app.css` và `backend/src/main/resources/static/css/app.css` là theme của bản preview / Thymeleaf cũ (13 dòng, `--bs-green: #0B895A`, `--bs-green-2: #0E9F67`) — chỉ còn giá trị tham khảo, không dùng cho SPA.
> Nhãn: **[Đã có]** trong code; **[Đề xuất]** = hướng dẫn cho màn hình mới, chưa có trong code.
> Cập nhật: 2026-10-04.

## 1. Nền tảng

- **Bootstrap 5.3** (biên dịch từ SCSS) được theme lại bằng biến Sass trong `_bootstrap.scss` → mọi lớp `btn-primary`, `text-primary`, `bg-success`… đều mang màu thương hiệu.
- **CSS custom properties** trong `_tokens.scss` (`:root`) là nguồn token cho CSS tự viết (`var(--c-primary)`…).
- **bootstrap-icons** (font) cho toàn bộ icon.
- Thứ tự nạp trong `app.scss`: `tokens` → `bootstrap` (đã override) → `bootstrap-icons.css` → style toàn cục.
- Chỉ có **giao diện sáng** (light); chưa hỗ trợ dark mode.

## 2. Design tokens

### 2.1. Màu sắc

**Thương hiệu (xanh lá BShoes)**

| Token | Giá trị | Dùng cho |
|---|---|---|
| `--c-primary` / `$primary` | `#0B895A` | Header, sidebar, nút chính, tiêu đề bảng, nhấn mạnh |
| `--c-primary-dark` | `#097A4F` | Hover / trạng thái nhấn |
| `--c-primary-darker` | `#086B45` | Gradient hero storefront, active sâu |
| `--c-primary-light` | `#12A76D` | Điểm nhấn sáng |
| `--c-primary-subtle` | `#E7F4EF` | Nền dòng bảng hover / dòng đang chọn, nền icon StatCard |
| `--c-primary-subtle-text` | `#0A6E48` | Chữ trên nền subtle |

**Ngữ nghĩa** — mỗi màu có bộ ba *đậm / nền nhạt / chữ trên nền nhạt*:

| Ý nghĩa | Màu chính | Nền nhạt (`-subtle`) | Chữ (`-text`) |
|---|---|---|---|
| Success | `--c-success` `#1B9E4B` | `#E6F4EA` | `#157347` |
| Warning | `--c-warning` `#E8A317` | `#FFF4E0` | `#9A6700` |
| Danger | `--c-danger` `#E5484D` | `#FDECEA` | `#B42318` |
| Info | `--c-info` `#2B8CD6` | `#E7F1FB` | `#1F6FB2` |
| Neutral (trong StatusBadge) | `--c-text-muted` | `#EEF1F4` | `--c-text-muted` |

**Bề mặt và chữ**

| Token | Giá trị | Dùng cho |
|---|---|---|
| `--c-bg` | `#F5F7FA` | Nền trang (`body`) |
| `--c-surface` | `#FFFFFF` | Card, bảng, modal |
| `--c-border` | `#E5E9EF` | Viền card/bảng/ô nhập |
| `--c-text` | `#1F2933` | Chữ chính |
| `--c-text-muted` | `#6B7280` | Nhãn phụ, tiêu đề cột |

Màu khác xuất hiện trong code: nền tiêu đề bảng `#FAFBFC` (DataTable), thanh cuộn `#C7CED6` / hover `#A9B3BE`, banner demo `#b02a37`, nhãn "sale" storefront `#ffe08a` / `#7a5b00`.

### 2.2. Typography

| Token / quy tắc | Giá trị |
|---|---|
| `--font-base`, `$font-family-sans-serif` | `"Inter", "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif` |
| Cỡ chữ gốc (`body`) | `15px`, antialiased |
| Tiêu đề trang (`PageHeader`) | `h4`, `fw-bold`, màu `--c-text` |
| Nhãn form (`.form-label`) | `.85rem`, weight 600 |
| Tiêu đề cột bảng, nhãn StatCard | `.72rem`, UPPERCASE, `letter-spacing .04em`, weight 600, màu muted |
| Giá trị StatCard | `1.5rem`, weight 700 |
| Badge trạng thái | `.78rem`, weight 600 |
| Brand header | `1.05rem` bold; phụ đề `.72rem` |

> Lưu ý: font **Inter không được nạp** (không có `<link>` Google Fonts hay `@font-face` trong `index.html`/SCSS), nên thực tế hiển thị bằng *Segoe UI* trên Windows. Nếu muốn dùng Inter, thêm Google Fonts vào `index.html` **[Đề xuất]**.

### 2.3. Spacing

Thang 4px:

| Token | `--sp-1` | `--sp-2` | `--sp-3` | `--sp-4` | `--sp-5` | `--sp-6` |
|---|---|---|---|---|---|---|
| Giá trị | 4px | 8px | 12px | 16px | 24px | 32px |

Trong template dùng song song các utility Bootstrap (`mb-3`, `gap-2`, `p-3`…), tương đương thang trên (Bootstrap `1 = 4px`, `2 = 8px`, `3 = 16px`, `4 = 24px`).

### 2.4. Bo góc, bóng, focus, chuyển động

| Token | Giá trị |
|---|---|
| `--radius-sm` / `$border-radius-sm` | 6px |
| `--radius` / `$border-radius` | 10px |
| `--radius-pill` | 999px |
| `--shadow-sm` | `0 1px 2px rgba(16,24,40,.06)` — card, bảng, nav active |
| `--shadow` | `0 4px 12px rgba(16,24,40,.08)` — toast |
| `--shadow-lg` | `0 12px 32px rgba(16,24,40,.16)` — modal |
| `--focus-ring` | `0 0 0 3px rgba(11,137,90,.25)` — ô nhập, nút khi focus |
| `--transition` | `150ms ease` |

### 2.5. Layout và breakpoint

| Token / giá trị | Ý nghĩa |
|---|---|
| `--sidebar-w` | 220px (thu gọn: 64px) |
| `--header-h` | 56px |
| `@media (max-width: 992px)` | Breakpoint chính (11 chỗ): lưới "bảng + panel chi tiết" chuyển thành 1 cột; `InspectorPanel` bỏ sticky |
| `@media (max-width: 860px)` | Trang chi tiết sản phẩm storefront chuyển 1 cột |
| Breakpoint Bootstrap | `sm 576`, `md 768`, `lg 992`, `xl 1200`, `xxl 1400` dùng qua lớp lưới `col-*` |

Màn quản trị được tối ưu cho **desktop/tablet ngang**; nhiều bảng có `min-width` (vd. `.nv-table { min-width: 860px }`) và cuộn ngang trên màn hẹp.

## 3. Layout shell

```
┌──────────────────────────── AppHeader (56px, nền primary) ───────────────────────────┐
│ [☰]  BShoes / Quản lý cửa hàng giày                    [Xem cửa hàng] [👤 Tên  Vai trò] │
├──────────────┬───────────────────────────────────────────────────────────────────────┤
│ AppSidebar   │ <main class="app-main">  (chỉ vùng này cuộn, padding 16px)             │
│ 220px/64px   │   DemoDataBanner (nếu đang dùng dữ liệu mock)                          │
│ nền primary  │   PageHeader: tiêu đề + #actions                                       │
│ mục active:  │   Thanh công cụ: SearchBar, bộ lọc, tab trạng thái                     │
│ nền trắng,   │   Nội dung: DataTable  |  InspectorPanel / panel chi tiết (360px)      │
│ chữ primary  │                                                                        │
│ ...          │                                                                        │
│ Đăng xuất    │                                                    ToastHost (góc dưới phải)
└──────────────┴───────────────────────────────────────────────────────────────────────┘
```

- `AppShell` khóa chiều cao `100vh`; header và sidebar cố định, chỉ `<main>` cuộn.
- `AppSidebar` render từ `config/screens.js`, lọc theo quyền của người dùng (`useAuth().allowed`). Trạng thái thu gọn dùng chung qua `useLayout()`.
- Storefront (`HomeView`, `SanPhamDetailView`, `GioHangView`) **không** dùng `AppShell`; có header riêng: thanh tiện ích xám, logo chữ xanh, ô tìm kiếm bo tròn, thanh danh mục nền primary, hero gradient `#0B895A → #086B45`.

## 4. Danh mục component

### 4.1. Layout (`components/layout/`)

| Component | Props / slot | Ghi chú |
|---|---|---|
| `AppShell` | slot mặc định = nội dung trang | Bọc 11 màn quản trị; gồm `AppHeader`, `AppSidebar`, `ToastHost` |
| `AppHeader` | — | Nút hamburger, brand, link "Xem cửa hàng", chip người dùng + vai trò |
| `AppSidebar` | — | Menu theo `SCREENS`, `router-link` với `active-class`, nút Đăng xuất ở đáy |

### 4.2. Primitive (`components/ui/`)

| Component | Props | Events / slots | Cách dùng |
|---|---|---|---|
| `PageHeader` | `title` (bắt buộc) | slot `actions` | Đầu mỗi màn; nút "Thêm…" đặt trong `#actions` |
| `AppButton` | `variant` (`primary`, `secondary`, `outline-secondary`, `outline-danger`, `danger`, `success`, `warning`, `info`), `size` (`''`/`sm`/`lg`), `icon` (tên bootstrap-icons không có tiền tố `bi-`), `type`, `loading`, `disabled` | slot mặc định = nhãn | `loading` hiện spinner và tự disable; hover giảm sáng 6%, active dịch 1px |
| `SearchBar` | `modelValue`, `placeholder` | `update:modelValue` (debounce 250ms) | Rộng tối đa 320px, icon kính lúp |
| `DataTable` | `columns: [{key, label, align}]`, `rows`, `rowKey='id'`, `emptyText` | slot `cell-<key>` (`{row, value}`), slot `actions` (`{row}`) | Card bo góc, tiêu đề cột uppercase muted, hover dòng = `--c-primary-subtle`; chưa có phân trang / sắp xếp |
| `AppModal` | `open`, `title`, `size` (`sm`/`lg`/`xl`) | `update:open`; slot mặc định, slot `footer` | Bọc Bootstrap Modal; dùng `v-model:open`; tự dọn backdrop khi unmount |
| `ConfirmDialog` | `open`, `title='Xác nhận'`, `message`, `confirmText='Xoá'`, `confirmVariant='danger'` | `update:open`, `confirm` | Xác nhận hành động nguy hiểm; truyền `confirmText` khi không phải "Xoá" |
| `FormField` | `label`, `error` | slot = ô nhập | Bọc nhãn + input + lỗi đỏ nhỏ (`mb-3`) |
| `AppSelect` | `modelValue`, `options` (`[{value,label}]` hoặc chuỗi) | `update:modelValue` | `form-select` của Bootstrap; giá trị trả về là chuỗi (dùng `v-model.number` khi cần số) |
| `StatusBadge` | `status` (`success`/`warning`/`danger`/`info`/`neutral`), hoặc `active` + `activeText`/`inactiveText`; `label` | slot mặc định ghi đè nhãn | Pill nền nhạt + chấm tròn màu đậm |
| `StatCard` | `label`, `value`, `icon`, `variant` (`primary`/`success`/`warning`/`info`/`danger`) | — | KPI ở Dashboard; viền trái 4px theo variant |
| `ToastHost` + `useToast()` | `notify(message, type='success')` với type `success`/`warning`/`danger`/`info` | — | Tự ẩn sau 3 giây, góc dưới phải; đã có sẵn trong `AppShell` |
| `DemoDataBanner` | `what` (mô tả dữ liệu) | `retry` | Banner đỏ bắt buộc hiển thị khi `isDemo` = true |
| `InspectorPanel` | `tabLabel='Chi tiết'`, `title` | slot mặc định (các `InspectorField`), `extra`, `actions` | Panel master–detail nền primary bên phải bảng (Sản phẩm, Khách hàng, Nhân viên); sticky, bỏ sticky dưới 992px |
| `InspectorField` | `label` (bắt buộc), `required` | slot = ô nhập | Một dòng nhãn 120px + ô nhập trong InspectorPanel |
| `ImagePicker` | `open`, `modelValue` (URL) | `update:open`, `update:modelValue` | Modal lưới chọn ảnh từ kho `public/images/shoes` |
| `QrScanner` | `open` | `update:open`, `detected(text)` | Modal camera (`@zxing/browser`); cần HTTPS hoặc localhost |
| `AddKhachHangModal` | `open` | `update:open`, `created(khachHang)` | Thêm nhanh khách hàng từ POS/Giao hàng |
| `DatTruocModal` | `product` (`{id, ten, gia, img, mauSize}`; `null` = đóng) | `close`, `done(phieu)` | Form đặt trước cho storefront |

### 4.3. Panel (`components/panels/`)

`DanhMucPanel`, `ThuocTinhPanel` (tab trong Sản phẩm), `PhanQuyenPanel`, `VaiTroPanel` (tab trong Nhân viên). Tab con **thừa hưởng quyền** của màn cha, không có screen key riêng.

## 5. Mẫu giao diện (patterns)

### 5.1. Màn CRUD chuẩn

Mẫu tham chiếu: `PhieuGiamGiaView.vue`.

```vue
<template>
  <AppShell>
    <DemoDataBanner v-if="isDemo" what="danh sách phiếu giảm giá" @retry="load" />
    <PageHeader title="Phiếu giảm giá">
      <template #actions>
        <AppButton icon="plus-lg" @click="openCreate">Thêm phiếu</AppButton>
      </template>
    </PageHeader>

    <SearchBar v-model="keyword" class="mb-3" placeholder="Tìm theo mã / tên..." />

    <DataTable :columns="columns" :rows="filtered">
      <template #cell-trangThai="{ value }"><StatusBadge :active="value" /></template>
      <template #actions="{ row }">
        <AppButton size="sm" variant="outline-secondary" icon="pencil" @click="openEdit(row)">Sửa</AppButton>
        <AppButton size="sm" variant="outline-danger" icon="trash" class="ms-1" @click="askDelete(row)">Xoá</AppButton>
      </template>
    </DataTable>

    <AppModal v-model:open="modalOpen" :title="form.id ? 'Sửa…' : 'Thêm…'">
      <FormField label="Tên"><input class="form-control" v-model="form.ten"></FormField>
      <template #footer>
        <AppButton variant="secondary" @click="modalOpen = false">Huỷ</AppButton>
        <AppButton @click="save">Lưu</AppButton>
      </template>
    </AppModal>
  </AppShell>
</template>
```

Dữ liệu lấy qua `useCrud(api, seed, { searchKeys })` → `{ rows, keyword, filtered, add, update, remove, load, isDemo }`. Lỗi ghi hiển thị bằng `notify(crudErrorMessage(e), 'danger')`.

### 5.2. Màn nghiệp vụ "bảng + panel chi tiết"

Dùng ở Giao hàng, Đặt trước, Bảo hành, Khách hàng, Nhân viên, Sản phẩm:

- Hàng **tab trạng thái** có bộ đếm (`.dt-tab` / `.bh-tab`: nền `#eef1f4`, active nền primary chữ trắng, số đếm dạng pill).
- **Lưới 2 cột** `grid-template-columns: minmax(0,1fr) 360px; gap: 16px` → 1 cột dưới 992px.
- **Bảng nghiệp vụ** có tiêu đề cột **nền primary, chữ trắng, 12px, sticky top** (khác `DataTable` dùng tiêu đề xám nhạt); dòng đang chọn nền `#E7F4EF`.
- Panel phải: danh sách `dt/dd` (nhãn 12px muted, giá trị 13px đậm), tiêu đề nhóm 13px UPPERCASE màu primary, nút hành động `flex-fill` ở đáy.

### 5.3. Form

- Dùng lớp Bootstrap `form-control`, `form-select`, `form-check`; cỡ nhỏ `form-control-sm` trong modal nhanh và panel.
- Focus: viền `--c-primary` + `--focus-ring` (khai báo toàn cục trong `app.scss`).
- Bố cục 2 cột bằng `row` / `col`; nhãn bắt buộc thêm `*` (InspectorField hiển thị dấu * đỏ nhạt).
- Kiểm tra phía client tối thiểu (bắt buộc, regex SĐT `^0\d{8,10}$` ở DatTruocModal); thông điệp nghiệp vụ cuối cùng lấy từ backend (`err.response.data.message`).
- Tiền tệ hiển thị bằng `vnd()` trong `utils/format.js`.

### 5.4. Nút

| Trường hợp | Variant |
|---|---|
| Hành động chính (Lưu, Thêm, Thanh toán) | `primary` (mặc định) hoặc `success` |
| Hành động phụ / Huỷ | `secondary` hoặc `outline-secondary` |
| Sửa trong bảng | `outline-secondary` + icon `pencil`, `size="sm"` |
| Xoá / Huỷ đơn / Trả hàng | `outline-danger` (trong bảng) hoặc `danger` (trong ConfirmDialog) |
| Đang xử lý | `:loading="true"` |

### 5.5. Huy hiệu trạng thái

**Bật/tắt chung**: `<StatusBadge :active="row.trangThai" />` → "Hoạt động" (success) / "Ngừng" (neutral).

**Trạng thái hóa đơn** (`hoa_don.trang_thai`) — đề xuất ánh xạ thống nhất **[Đề xuất]**; hiện `LichSuView` chỉ phân 3 màu (Thành công = success, Chờ = warning, còn lại = danger):

| Mã | Nhãn | `status` |
|---|---|---|
| 0 | Chờ | `warning` |
| 1 | Thành công | `success` |
| 2 | Huỷ | `neutral` |
| 3 | Chờ giao | `info` |
| 4 | Đã giao | `success` |
| 5 | Trả hàng | `danger` |

**Trạng thái quy trình** (Đặt trước, Bảo hành) đang dùng lớp cục bộ `.badge-soft` + `.b-wait / .b-proc / .b-done / .b-fail / .b-exp` với cùng bảng màu semantic:

| Lớp | Màu | Ví dụ |
|---|---|---|
| `b-wait` | warning-subtle / warning-text | Chờ hàng, Chưa xử lý |
| `b-proc` | info-subtle / info-text | Đã có hàng, Đang xử lý |
| `b-done` | success-subtle / success-text | Đã chuyển đơn, Đã xử lý |
| `b-fail` | danger-subtle / danger-text | Đã hủy, Hỏng / Hoàn trả |
| `b-exp` | `#eceff3` / `#556` | Hết hạn |

Hai lớp này nên được gom về `StatusBadge` **[Đề xuất]**.

### 5.6. Thông báo và trạng thái rỗng

- Thành công / lỗi thao tác: toast (`notify`). Không dùng `alert()`; một số view còn dùng `confirm()` của trình duyệt cho Trả hàng — nên thay bằng `ConfirmDialog` **[Đề xuất]**.
- Bảng rỗng: `DataTable` hiển thị `emptyText` ("Không có dữ liệu").
- API lỗi khi đọc: `DemoDataBanner` + nút Thử lại.

### 5.7. Icon

- Lớp `bi bi-<tên>`; trong `AppButton`/`StatCard` chỉ truyền `<tên>`, trong `SCREENS` truyền đủ `bi-<tên>`.
- Icon menu: `graph-up` Doanh thu, `box-seam` Sản phẩm, `cart` Bán hàng, `truck` Giao hàng, `bookmark-star` Đặt trước, `people` Nhân viên, `person-badge` Khách hàng, `clock-history` Lịch sử, `shield-check` Bảo hành, `ticket-perforated` Khuyến mãi, `gear` Hệ thống.
- Hành động: `plus-lg` thêm, `pencil` sửa, `trash` xoá, `search` tìm, `save` lưu, `printer` in, `upload`/`download` import/export, `arrow-return-left` trả hàng, `arrow-counterclockwise` khôi phục, `x-lg` đóng.

### 5.8. In ấn

Hóa đơn (`utils/receipt.js`) và phiếu bảo hành (`utils/warranty.js`) sinh HTML khổ 320px, font Segoe UI, nhấn màu `#0B895A`, đường kẻ nét đứt — mở cửa sổ in của trình duyệt.

## 6. Accessibility

Hiện trạng:

- `<html lang="vi">`; banner demo có `role="alert"`; toast có `role="alert"`; nhóm chip POS có `role="tablist"` + `aria-selected`; spinner trong `AppButton` có `aria-hidden`.
- Focus ring rõ ràng cho input và nút (`--focus-ring`).
- Sidebar thu gọn dùng thuộc tính `title` làm tooltip.

Khoảng trống cần khắc phục **[Đề xuất]**:

- `FormField` không gắn `for`/`id` giữa nhãn và ô nhập → trình đọc màn hình không đọc được nhãn. Thêm prop `id` và truyền xuống slot.
- Nút chỉ có icon (đóng modal tùy biến, hành động trong bảng của Giao hàng/Đặt trước) cần `aria-label`.
- Một số màu chữ trên nền nhạt nên kiểm tra tương phản (vd. `--c-warning` `#E8A317` trên trắng không đạt 4.5:1 — chỉ dùng làm chấm/viền, chữ dùng `--c-warning-text`).
- Trạng thái không nên chỉ phân biệt bằng màu: luôn kèm nhãn chữ (StatusBadge đã làm).
- Các modal tự viết (`AddKhachHangModal`, `DatTruocModal`) chưa có focus trap / đóng bằng Esc như `AppModal`.

## 7. Quy ước đặt tên

- Component: `PascalCase.vue`; primitive dùng chung tiền tố `App` hoặc tên chức năng (`StatusBadge`, `DataTable`); modal kết thúc bằng `Modal`; panel tab kết thúc bằng `Panel`; màn hình kết thúc bằng `View`.
- Lớp CSS cục bộ trong `<style scoped>`: tiền tố viết tắt của màn (`.dh-table` Giao hàng, `.bh-tab` Bảo hành, `.nv-table`, `.kh-table`, `.sp-table`, `.pos-table`); component dùng kiểu BEM nhẹ (`stat-card__label`, `status-badge--success`).
- Token CSS: `--c-*` màu, `--sp-*` khoảng cách, `--radius*`, `--shadow*`.
- Nhãn UI tiếng Việt có dấu, viết hoa chữ đầu mỗi từ trong menu ("Bán Hàng"), viết hoa chữ đầu câu trong nút ("Thêm phiếu").

## 8. Hướng dẫn xây màn hình cho chức năng mới

Áp dụng cho các chức năng **Kế hoạch** trong ERD/sơ đồ chức năng mới.

### 8.1. Quy trình chung

1. Thêm mục vào `src/config/screens.js` (`key`, `label`, `icon`, `to`) → tự có trên sidebar và trong lưới phân quyền.
2. Thêm route lazy-load trong `src/router/index.js` với `name` trùng `key`.
3. Backend: thêm `Map.entry("/api/<path>", "<key>")` vào `ScreenPermissions.SCREEN_BY_PREFIX`; cập nhật `vai_tro.quyen` trong seed.
4. Tạo `src/api/<mien>.js` theo mẫu `khachHangApi`; nếu là CRUD đơn giản dùng `useCrud`, nếu là quy trình nhiều bước viết composable riêng.
5. Bọc trong `AppShell`, bắt đầu bằng `DemoDataBanner` + `PageHeader`.
6. Chỉ dùng token (`var(--c-primary)`…) thay vì mã màu cứng — hiện có khoảng 70 chỗ hard-code `#0B895A` trong view/component cần dần thay thế.
7. Viết test vitest cho logic thuần (`utils/*.test.js`, `composables/*.test.js`).

### 8.2. Gợi ý cụ thể [Đề xuất]

| Chức năng mới | Màn / route gợi ý | Bố cục |
|---|---|---|
| Phiếu trả hàng / bảo hành (`phieu_tra_hang`) | `/tra-hang` (key `tra-hang`) hoặc thay thế `/bao-hanh` | Mẫu "bảng + panel chi tiết": tab theo trạng thái (Chờ kiểm tra / Chờ duyệt / Đã duyệt / Từ chối / Đã xử lý); panel phải chia 3 nhóm **Kiểm tra** (dat_dieu_kien, trong_han, ghi chú) → **Duyệt** (kết quả, ghi chú) → **Xử lý** (đổi mới: chọn biến thể; hoàn tiền: số tiền). Nút của bước sau chỉ bật khi bước trước xong. Hiển thị "Còn hạn bảo hành đến …" tính từ ngày hóa đơn + `thoi_han_bao_hanh` |
| Tạo yêu cầu từ hóa đơn | Nút "Yêu cầu trả/đổi" trên từng dòng trong chi tiết hóa đơn (`LichSuView`, `DonHangView`) | `AppModal` chọn dòng HĐCT, số lượng (≤ số đã mua), lý do, loại phiếu |
| Sản phẩm trả về (`san_pham_tra_ve`) | Tab trong màn trả hàng | `DataTable` + StatusBadge (Nhập lại kho = success, Hỏng = danger) |
| Thời hạn bảo hành, ngày dự kiến về hàng | Thêm trường vào form Sản phẩm / Biến thể (`InspectorField`) | `input type="number"` (tháng) và `input type="date"` |
| Tài khoản khách hàng (đăng nhập, đăng ký, thông tin, địa chỉ) | `/tai-khoan`, `/dang-nhap`, `/dang-ky` — **public layout** của storefront, không dùng `AppShell` | Card trắng giữa trang, rộng tối đa ~420px, nút primary full-width; trang tài khoản có tab Thông tin / Địa chỉ / Đơn hàng / Yêu cầu đổi trả |
| Theo dõi yêu cầu đổi trả (khách) | Tab trong `/tai-khoan` hoặc trong "Tra cứu đơn" của giỏ hàng | Timeline dọc các bước Yêu cầu → Kiểm tra → Duyệt → Xử lý, dùng màu semantic |
| Báo cáo tồn kho | Tab mới trong `DashboardView` | `StatCard` (tổng tồn, sắp hết, hết hàng) + `DataTable` biến thể tồn thấp |
