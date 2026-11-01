// Sản phẩm yêu thích (UC-AD-56) — các hàm thuần cho useYeuThich. Trên máy chỉ lưu danh sách id
// sản phẩm, mới bấm tim đứng đầu.

export const YEU_THICH_KEY = 'bshoes_yeu_thich'
export const YEU_THICH_TOI_DA = 200

export function docYeuThich(storage = globalThis.localStorage) {
  try {
    const v = JSON.parse(storage?.getItem(YEU_THICH_KEY) || '[]')
    return Array.isArray(v) ? [...new Set(v.map(Number).filter(n => Number.isInteger(n) && n > 0))].slice(0, YEU_THICH_TOI_DA) : []
  } catch {
    return []
  }
}

export function ghiYeuThich(ids, storage = globalThis.localStorage) {
  try { storage?.setItem(YEU_THICH_KEY, JSON.stringify(ids || [])) } catch { /* private mode / hết quota */ }
}

/** Bấm tim: chưa có thì thêm lên đầu, có rồi thì bỏ. */
export function batTat(ids, id) {
  const ds = ids || []
  return ds.includes(id) ? ds.filter(x => x !== id) : [id, ...ds].slice(0, YEU_THICH_TOI_DA)
}

/** "1,2 nghìn người yêu thích" kiểu Shopee cho số lớn; 0 thì không hiện. */
export function nhanSoNguoi(n) {
  const so = Number(n) || 0
  if (so <= 0) return ''
  if (so < 1000) return `${so} người yêu thích`
  return `${(so / 1000).toFixed(1).replace('.', ',').replace(/,0$/, '')} nghìn người yêu thích`
}
