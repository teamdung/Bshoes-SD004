// Tiện ích cho chương trình giảm giá theo sản phẩm (UC-AD-25).

const pad = (n) => String(n).padStart(2, '0')

/** ISO Instant từ server → giá trị ô <input type="datetime-local"> theo giờ máy. */
export function toLocalInput(iso) {
  if (!iso) return ''
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) return ''
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`
}

/** Giá trị ô datetime-local (giờ máy) → ISO Instant gửi server. */
export function fromLocalInput(v) {
  if (!v) return null
  const d = new Date(v)
  return Number.isNaN(d.getTime()) ? null : d.toISOString()
}

/** Nhãn mức giảm: "10%" (có trần) hoặc số tiền. `vnd` truyền vào để không phụ thuộc vòng. */
export function mucGiam(ct, vnd) {
  if (!ct) return ''
  if (Number(ct.loai) === 0) {
    return `${Number(ct.giaTri) || 0}%` + (Number(ct.giamToiDa) > 0 ? ` (tối đa ${vnd(ct.giamToiDa)})` : '')
  }
  return vnd(ct.giaTri)
}

/**
 * Áp giá khuyến mãi vào giỏ hàng của khách: kmTheoId = { [idSanPhamChiTiet]: {giaGoc, giaSauGiam, tenChuongTrinh} }.
 * Trả mỗi dòng kèm giaBan (giá sẽ tính) và tổng sau khuyến mãi. Server tính lại khi đặt.
 */
export function apGiaKhuyenMai(items, kmTheoId) {
  const dong = (items || []).map(i => {
    const km = kmTheoId?.[i.id]
    const giaBan = km && Number(km.giaSauGiam) < Number(i.gia) ? Number(km.giaSauGiam) : Number(i.gia) || 0
    return { ...i, giaBan, km: giaBan < (Number(i.gia) || 0) ? km : null }
  })
  const tong = dong.reduce((s, i) => s + i.giaBan * (Number(i.soLuong) || 0), 0)
  return { dong, tong }
}
