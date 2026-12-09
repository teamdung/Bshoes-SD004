// Màn quản lý sản phẩm: tóm tắt sản phẩm cha từ các biến thể.
import { vnd } from './format'
import { conBayBan } from './bienThe'

// Giá của sản phẩm cha là KHOẢNG giá của các biến thể (backend trả giaTu/giaDen).
// Trước đây cột giá lấy bienThe[0] nên sản phẩm nhiều biến thể hiển thị sai.
//
// Khi backend offline, useCrud rơi về mock data vốn không có các trường tổng hợp —
// nên tự tính lại từ bienThe để màn demo vẫn hiển thị đúng thay vì "chưa có biến thể".
export function rollup(p) {
  const bt = p?.bienThe || []
  if (p?.soBienThe != null) {
    return { soBienThe: p.soBienThe, giaTu: p.giaTu, giaDen: p.giaDen, tongTon: p.tongTon, dangBan: p.dangBan }
  }
  const gias = bt.map(v => v.gia).filter(g => g != null)
  return {
    soBienThe: bt.length,
    giaTu: gias.length ? Math.min(...gias) : null,
    giaDen: gias.length ? Math.max(...gias) : null,
    tongTon: bt.reduce((s, v) => s + (Number(v.ton) || 0), 0),
    dangBan: bt.some(v => conBayBan(v.trangThai)),
  }
}

export function khoangGia(p) {
  const r = rollup(p)
  if (!r.soBienThe) return 'Chưa có biến thể'
  if (r.giaTu == null) return '—'
  return r.giaTu === r.giaDen ? vnd(r.giaTu) : `${vnd(r.giaTu)} – ${vnd(r.giaDen)}`
}

// ---- #170: bộ lọc "Danh sách sản phẩm" (theo mẫu) ----
export const LOC_SO_LUONG = [
  { value: 'het', label: 'Hết hàng (0)', khop: t => t <= 0 },
  { value: '1-10', label: 'Từ 1 đến 10', khop: t => t >= 1 && t <= 10 },
  { value: '11-50', label: 'Từ 11 đến 50', khop: t => t >= 11 && t <= 50 },
  { value: '>50', label: 'Trên 50', khop: t => t > 50 },
]

/** Giá cao nhất trong các sản phẩm (đầu mút phải của thanh khoảng giá). */
export function giaToiDa(ds) {
  return (ds || []).reduce((m, p) => Math.max(m, Number(rollup(p).giaDen) || 0), 0)
}

/**
 * loc: { tuKhoa, thuongHieu, loai, soLuong, giaTu, giaDen, giaMax, trangThai: '' | 'con' | 'het' }.
 * Khoảng giá: sản phẩm có biến thể nằm trong khoảng (giao nhau); để nguyên 0 → giaMax thì không lọc giá.
 */
export function locSanPham(ds, loc = {}) {
  const k = (loc.tuKhoa || '').trim().toLowerCase()
  const sl = LOC_SO_LUONG.find(x => x.value === loc.soLuong)
  const locGia = loc.giaMax != null && (Number(loc.giaTu) > 0 || Number(loc.giaDen) < Number(loc.giaMax))
  return (ds || []).filter(p => {
    const r = rollup(p)
    const ton = Number(r.tongTon) || 0
    if (k && !(p.ma || '').toLowerCase().includes(k) && !(p.ten || '').toLowerCase().includes(k)) return false
    if (loc.thuongHieu && p.thuongHieu !== loc.thuongHieu) return false
    if (loc.loai && p.loaiSP !== loc.loai) return false
    if (sl && !sl.khop(ton)) return false
    if (loc.trangThai === 'con' && ton <= 0) return false
    if (loc.trangThai === 'het' && ton > 0) return false
    if (locGia) {
      if (r.giaTu == null) return false
      if (Number(r.giaDen) < Number(loc.giaTu) || Number(r.giaTu) > Number(loc.giaDen)) return false
    }
    return true
  })
}

/** Mã quét được (mã sản phẩm hoặc mã biến thể, không phân biệt hoa thường) → sản phẩm. */
export function timTheoMaQuet(ds, ma) {
  const m = (ma || '').trim().toLowerCase()
  if (!m) return null
  return (ds || []).find(p => (p.ma || '').toLowerCase() === m)
    || (ds || []).find(p => (p.bienThe || []).some(v => (v.ma || '').toLowerCase() === m))
    || null
}

/** CSV (BOM, Excel mở được) của danh sách đang lọc. */
export function csvSanPham(ds) {
  const o = v => `"${(v ?? '').toString().replace(/"/g, '""')}"`
  const dau = ['STT', 'Mã sản phẩm', 'Tên sản phẩm', 'Loại sản phẩm', 'Thương hiệu', 'Hàng tồn', 'Khoảng giá', 'Trạng thái']
  const dong = (ds || []).map((p, i) => {
    const r = rollup(p)
    return [i + 1, p.ma, p.ten, p.loaiSP, p.thuongHieu, r.tongTon, khoangGia(p), (Number(r.tongTon) || 0) > 0 ? 'Còn hàng' : 'Hết hàng'].map(o).join(',')
  })
  return '﻿' + [dau.map(o).join(',')].concat(dong).join('\r\n')
}

/**
 * #265: lựa chọn cho ô lọc ở màn quản lý = mọi giá trị ĐANG HOẠT ĐỘNG (kể cả chưa có sản phẩm, vd loại mới thêm)
 * ∪ giá trị dữ liệu đang dùng (thuộc tính đã tắt nhưng sản phẩm cũ còn dùng vẫn lọc được). Bỏ trống / trùng, xếp theo tiếng Việt
 * (số theo giá trị: size 39 < 40 < 41.5).
 */
export function luaChonLoc(dangHoatDong = [], dangDung = []) {
  return [...new Set([...dangHoatDong, ...dangDung].filter(x => x != null && String(x).trim() !== ''))]
    .sort((a, b) => String(a).localeCompare(String(b), 'vi', { numeric: true }))
}
