// "Đã xem gần đây" (UC-AD-59): lưu trên máy khách, tối đa 12 sản phẩm, mới xem đứng đầu.

export const DA_XEM_KEY = 'bshoes_da_xem'
export const DA_XEM_TOI_DA = 12

/** Thêm sản phẩm vừa xem lên đầu; đã có thì chuyển lên đầu với dữ liệu mới; giữ tối đa 12. */
export function themDaXem(ds, sp) {
  if (!sp || sp.id == null) return [...(ds || [])]
  const moi = { id: sp.id, ma: sp.ma || '', ten: sp.ten, thuongHieu: sp.thuongHieu || '', imageUrl: sp.imageUrl || '', giaTu: sp.giaTu ?? null }
  return [moi, ...(ds || []).filter(x => x && x.id !== sp.id)].slice(0, DA_XEM_TOI_DA)
}

export function docDaXem(storage = globalThis.localStorage) {
  try {
    const v = JSON.parse(storage?.getItem(DA_XEM_KEY) || '[]')
    return Array.isArray(v) ? v.filter(x => x && x.id != null).slice(0, DA_XEM_TOI_DA) : []
  } catch {
    return []
  }
}

export function ghiDaXem(ds, storage = globalThis.localStorage) {
  try { storage?.setItem(DA_XEM_KEY, JSON.stringify(ds || [])) } catch { /* private mode / hết quota */ }
}

/**
 * Danh sách hiển thị: bỏ sản phẩm đang xem và sản phẩm không còn bán (đã ẩn / hết hàng — tức
 * là không có trong `conBan`); lấy giá / ảnh mới nhất từ `conBan` nếu có.
 * @param {Array} ds danh sách đã lưu
 * @param {Map<number, object>|null} conBan id → dữ liệu mới; null = chưa tải được, giữ nguyên
 * @param {number|null} boQuaId
 */
export function locDaXem(ds, conBan, boQuaId = null) {
  return (ds || [])
    .filter(x => x.id !== boQuaId && (!conBan || conBan.has(x.id)))
    .map(x => (conBan?.get(x.id) ? { ...x, ...conBan.get(x.id) } : x))
}
