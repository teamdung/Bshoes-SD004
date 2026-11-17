// #176: các dòng giỏ hàng khách đã tích để thanh toán (như Shopee) — mặc định không tích, nhớ ở trình duyệt.

export const CHON_KEY = 'bshoes_cart_chon'

/** Đọc danh sách id đã tích; dữ liệu hỏng → rỗng (không được làm sập trang). */
export function docChon(storage = globalThis.localStorage) {
  try {
    const v = JSON.parse(storage?.getItem(CHON_KEY) || '[]')
    return Array.isArray(v) ? v.filter(x => x != null) : []
  } catch {
    return []
  }
}

export function ghiChon(ids, storage = globalThis.localStorage) {
  try { storage?.setItem(CHON_KEY, JSON.stringify([...new Set(ids)])) } catch { /* private mode / đầy */ }
}

/** Bỏ các id không còn trong giỏ (dòng đã xóa / đã mua). */
export function gonChon(ids, items) {
  const co = new Set((items || []).map(i => i.id))
  return (ids || []).filter(id => co.has(id))
}

/** Trạng thái ô "Chọn tất cả" theo các dòng tích được: 'het' | 'mot-phan' | 'khong'. */
export function trangThaiChonHet(idsDuocChon, chon) {
  const ds = idsDuocChon || []
  const n = ds.filter(id => (chon || []).includes(id)).length
  if (!ds.length || n === 0) return 'khong'
  return n === ds.length ? 'het' : 'mot-phan'
}
