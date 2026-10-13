// Mã đơn khách đã đặt trên máy này (UC-MH-02). Tra cứu đơn cần SĐT + mã đơn, nên
// nhớ sẵn các mã để khách không phải gõ lại. Lưu localStorage; lỗi lưu trữ thì bỏ qua.
const KEY = 'bshoes_ma_don'
const TOI_DA = 20

export function danhSachMaDon() {
  try {
    const v = JSON.parse(localStorage.getItem(KEY) || '[]')
    return Array.isArray(v) ? v.filter(x => typeof x === 'string' && x) : []
  } catch {
    return []
  }
}

export function nhoMaDon(ma) {
  const m = chuanHoaMa(ma)
  if (!m) return
  const ds = [m, ...danhSachMaDon().filter(x => x !== m)].slice(0, TOI_DA)
  try { localStorage.setItem(KEY, JSON.stringify(ds)) } catch { /* private mode */ }
}

export function chuanHoaMa(ma) {
  return String(ma ?? '').trim().toUpperCase()
}

/** "HD7, hd9  HD7" → ['HD7', 'HD9'] — ô nhập cho phép nhiều mã. */
export function tachMaDon(text) {
  return [...new Set(String(text ?? '').split(/[\s,;]+/).map(chuanHoaMa).filter(Boolean))]
}

/**
 * Khách đã đăng nhập (UC-MH-01): điền sẵn người nhận / SĐT từ hồ sơ, không ghi đè ô
 * khách đã gõ; địa chỉ lấy địa chỉ mặc định, không có thì địa chỉ đầu tiên của sổ.
 */
export function chonDiaChiMacDinh(diaChis) {
  const ds = Array.isArray(diaChis) ? diaChis : []
  return ds.find(a => a?.diaChiMacDinh) || ds[0] || null
}

export function dienTuHoSo(form, hoSo) {
  return {
    ...form,
    tenNguoiNhan: form.tenNguoiNhan?.trim() ? form.tenNguoiNhan : (hoSo?.ten || ''),
    soDienThoai: form.soDienThoai?.trim() ? form.soDienThoai : (hoSo?.sdt || ''),
  }
}
