// Tìm kiếm ở storefront (UC-AD-53): không dấu, không phân biệt hoa thường, khớp theo
// TỪNG TỪ — "giay nike" tìm ra "Giày thể thao Nike" dù hai từ không đứng cạnh nhau.

/** Chữ thường, bỏ dấu tiếng Việt, gộp khoảng trắng. đ/Đ không có dạng tổ hợp nên thay riêng. */
export function boDau(value) {
  return String(value ?? '')
    .toLowerCase()
    .normalize('NFD')
    .replace(/\p{Diacritic}/gu, '')
    .replace(/đ/g, 'd')
    .replace(/\s+/g, ' ')
    .trim()
}

/** Các trường được tìm: tên, thương hiệu, mã (SKU / mã SP), màu, size, danh mục. */
function vanBan(p) {
  return boDau([p?.ten, p?.brand, p?.thuongHieu, p?.ma, p?.maSanPham, p?.mau, p?.size, p?.mauSize, p?.loaiSP]
    .filter(v => v != null && v !== '').join(' '))
}

/** Mọi từ trong từ khóa đều phải xuất hiện (AND). Từ khóa rỗng thì khớp tất cả. */
export function khopTuKhoa(p, keyword) {
  const tu = boDau(keyword).split(' ').filter(Boolean)
  if (!tu.length) return true
  const t = vanBan(p)
  return tu.every(w => t.includes(w))
}

/**
 * Gợi ý khi gõ: tối đa `gioiHan` mẫu, mỗi mẫu một dòng (gom biến thể theo idSanPham),
 * giá hiện là giá thấp nhất. Tên bắt đầu bằng từ khóa xếp trước. Cần ít nhất 2 ký tự.
 */
export function goiY(products, keyword, gioiHan = 6) {
  const k = boDau(keyword)
  if (k.length < 2) return []
  const theoSp = new Map()
  for (const p of products || []) {
    if (!khopTuKhoa(p, k)) continue
    const key = p.idSanPham ?? p.id
    const gia = Number(p.giaBan ?? p.gia) || 0
    const cu = theoSp.get(key)
    if (!cu) theoSp.set(key, { idSanPham: key, maSanPham: p.maSanPham, ten: p.ten, brand: p.brand, img: p.img, gia })
    else if (gia > 0 && (cu.gia === 0 || gia < cu.gia)) cu.gia = gia
  }
  const dauTien = r => (boDau(r.ten).startsWith(k) ? 0 : 1)
  return [...theoSp.values()]
    .sort((a, b) => dauTien(a) - dauTien(b) || String(a.ten).localeCompare(String(b.ten), 'vi'))
    .slice(0, gioiHan)
}

// ---- lịch sử tìm kiếm (lưu trên máy khách, tối đa 5) ----
export const LICH_SU_KEY = 'bshoes_search_history'
export const LICH_SU_TOI_DA = 5

/** Từ khóa mới lên đầu; trùng (không dấu) thì bỏ bản cũ; giữ tối đa 5. */
export function themLichSu(ds, keyword) {
  const kw = String(keyword ?? '').trim()
  if (!kw) return [...(ds || [])]
  const k = boDau(kw)
  return [kw, ...(ds || []).filter(x => boDau(x) !== k)].slice(0, LICH_SU_TOI_DA)
}

export function docLichSu(storage = globalThis.localStorage) {
  try {
    const v = JSON.parse(storage?.getItem(LICH_SU_KEY) || '[]')
    return Array.isArray(v) ? v.filter(x => typeof x === 'string' && x.trim()).slice(0, LICH_SU_TOI_DA) : []
  } catch {
    return []
  }
}

export function ghiLichSu(ds, storage = globalThis.localStorage) {
  try { storage?.setItem(LICH_SU_KEY, JSON.stringify(ds || [])) } catch { /* private mode / hết quota */ }
}

/** Gọi `fn` sau khi ngừng gọi `ms` mili giây — gõ nhanh chỉ tính lần cuối. */
export function debounce(fn, ms = 250) {
  let t = null
  const wrapped = (...args) => {
    clearTimeout(t)
    t = setTimeout(() => { t = null; fn(...args) }, ms)
  }
  wrapped.cancel = () => { clearTimeout(t); t = null }
  return wrapped
}

/**
 * Tách `text` thành các đoạn để tô đậm phần khớp từ khóa (UC-AD-81): [{ chu, khop }].
 * So khớp không dấu nhưng giữ nguyên chữ có dấu khi hiển thị. Mỗi từ của từ khóa tô mọi chỗ xuất hiện.
 */
export function doanKhop(text, keyword) {
  const goc = String(text ?? '')
  // bỏ dấu TỪNG ký tự để vị trí trong chuỗi bỏ dấu trùng vị trí trong chuỗi gốc
  const thuong = [...goc].map(c => boDau(c) || c).join('')
  if (thuong.length !== goc.length) return [{ chu: goc, khop: false }]
  const tu = boDau(keyword).split(' ').filter(Boolean)
  const dam = new Array(goc.length).fill(false)
  for (const w of tu) {
    for (let i = thuong.indexOf(w); i >= 0; i = thuong.indexOf(w, i + 1)) dam.fill(true, i, i + w.length)
  }
  const kq = []
  for (let i = 0; i < goc.length; i++) {
    const cuoi = kq[kq.length - 1]
    if (cuoi && cuoi.khop === dam[i]) cuoi.chu += goc[i]
    else kq.push({ chu: goc[i], khop: dam[i] })
  }
  return kq
}
