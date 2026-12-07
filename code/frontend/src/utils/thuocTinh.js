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

/**
 * #261 (TC-DM-05, TC-TT-03): đọc file CSV nhập thuộc tính — cùng định dạng file "Tải Excel" (cột tên là nhãn loại,
 * ví dụ "Màu sắc", hoặc "Tên"; tùy chọn "Mô tả", "Trạng thái"). Tên đã có (không phân biệt hoa thường, bỏ khoảng
 * trắng thừa) hoặc lặp trong file thì bỏ qua → xuất rồi nhập lại chính file đó không sinh dữ liệu rác.
 * Trả { them: [payload], boQua, loi }; loi khác null thì không nhập gì.
 */
export function docCsvThuocTinh(rows, loai, dsHienCo) {
  if (!Array.isArray(rows) || !rows.length) return { them: [], boQua: 0, loi: 'File rỗng hoặc không đúng định dạng CSV.' }
  const cotTen = [loai.label, 'Tên', 'Ten', 'ten'].find(c => Object.prototype.hasOwnProperty.call(rows[0], c))
  if (!cotTen) return { them: [], boQua: 0, loi: `File không đúng mẫu: thiếu cột "${loai.label}" (hoặc "Tên"). Hãy dùng file tải từ nút Tải Excel.` }
  const chuan = s => (s ?? '').toString().trim().replace(/\s+/g, ' ')
  const daCo = new Set((dsHienCo || []).map(r => chuan(r.ten).toLowerCase()))
  const them = []; let boQua = 0
  for (const r of rows) {
    const ten = chuan(r[cotTen])
    if (!ten) { boQua++; continue }
    if (ten.length > 100) return { them: [], boQua: 0, loi: `Tên "${ten.slice(0, 30)}…" dài quá 100 ký tự.` }
    if (daCo.has(ten.toLowerCase())) { boQua++; continue }
    daCo.add(ten.toLowerCase())
    const tt = chuan(r['Trạng thái']).toLowerCase()
    const p = { id: null, ten, trangThai: !(tt.startsWith('ngừng') || tt === 'false' || tt === '0') }
    if (loai.moTa) p.moTa = chuan(r['Mô tả'])
    them.push(p)
  }
  return { them, boQua, loi: null }
}
