// #168: mục "Thuộc tính" trên menu trái (gộp Danh mục + các thuộc tính sản phẩm) — mỗi loại một trang
// /thuoc-tinh/<slug>. `api` = đường dẫn REST của loại đó, `moTa` = loại có thêm ô mô tả.
export const LOAI_THUOC_TINH = [
  { slug: 'danh-muc', api: 'loai-san-pham', label: 'Danh mục', icon: 'bi-tags', moTa: true },
  { slug: 'thuong-hieu', api: 'thuong-hieu', label: 'Thương hiệu', icon: 'bi-award', moTa: true },
  { slug: 'chat-lieu', api: 'chat-lieu', label: 'Chất liệu', icon: 'bi-layers', moTa: false },
  { slug: 'mau-sac', api: 'mau-sac', label: 'Màu sắc', icon: 'bi-palette', moTa: false },
  { slug: 'kich-co', api: 'kich-co', label: 'Kích cỡ', icon: 'bi-rulers', moTa: false },
  { slug: 'kieu-dang', api: 'kieu-dang', label: 'Kiểu dáng', icon: 'bi-bounding-box', moTa: false },
  { slug: 'kieu-co-giay', api: 'kieu-co-giay', label: 'Kiểu cổ giày', icon: 'bi-bootstrap-reboot', moTa: false },
  { slug: 'kieu-day-giay', api: 'kieu-day-giay', label: 'Kiểu dây giày', icon: 'bi-link-45deg', moTa: false },
  { slug: 'xuat-xu', api: 'xuat-su', label: 'Xuất xứ', icon: 'bi-globe2', moTa: true },
]

export const SO_DONG_TUY_CHON = [10, 15, 20, 50]

export function loaiTheoSlug(slug) {
  return LOAI_THUOC_TINH.find(l => l.slug === slug) || null
}

/** Lọc theo mã / tên (không phân biệt hoa thường), mới nhất (id lớn) lên đầu. */
export function locThuocTinh(ds, tuKhoa) {
  const k = (tuKhoa || '').trim().toLowerCase()
  return (ds || [])
    .filter(r => !k || (r.ma || '').toLowerCase().includes(k) || (r.ten || '').toLowerCase().includes(k))
    .sort((a, b) => (b.id || 0) - (a.id || 0))
}

/** Nội dung file tải về (CSV có BOM — Excel mở được tiếng Việt). */
export function csvThuocTinh(ds, loai) {
  const o = v => `"${(v ?? '').toString().replace(/"/g, '""')}"`
  const dau = ['STT', 'Mã', loai.label].concat(loai.moTa ? ['Mô tả'] : [], ['Trạng thái'])
  const dong = ds.map((r, i) => [i + 1, r.ma, r.ten].concat(loai.moTa ? [r.moTa] : [], [r.trangThai !== false ? 'Hoạt động' : 'Ngừng hoạt động']).map(o).join(','))
  return '﻿' + [dau.map(o).join(',')].concat(dong).join('\r\n')
}
