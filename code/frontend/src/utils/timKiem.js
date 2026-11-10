// Tìm kiếm ở storefront (UC-AD-53): không dấu, không phân biệt hoa thường; gợi ý khi gõ do server làm (UC-AD-78),
// file này giữ phần dùng chung: bỏ dấu, lịch sử tìm kiếm, debounce, tô đậm chữ khớp.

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
