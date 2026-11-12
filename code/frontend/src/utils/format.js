// Money formatter used by every screen that shows a price.
//
// Number(n) is not optional: a numeric STRING (money values arriving as strings
// from JSON) has its own toLocaleString that ignores the locale, so vnd('250000')
// used to render "250000 ₫" with no thousands separators while vnd(250000)
// rendered "250.000 ₫". Coercing first makes both paths agree.
export const vnd = (n) => {
  const v = Number(n)
  return (Number.isFinite(v) ? v : 0).toLocaleString('vi-VN') + ' ₫'
}

// #158: ô nhập tiền — hiện "2.000.000" khi gõ, giá trị gửi đi vẫn là số.
/** Số → "2.000.000" (nhóm 3 chữ số bằng dấu chấm); trống / không phải số → ''. */
export const nhomSo = (n) => {
  if (n === '' || n == null) return ''
  const v = Number(n)
  return Number.isFinite(v) ? String(Math.trunc(Math.abs(v))).replace(/\B(?=(\d{3})+(?!\d))/g, '.') : ''
}

/** Chuỗi người dùng gõ ("2.000.000", lẫn chữ) → số; không có chữ số nào → ''. */
export const docSo = (s) => {
  const so = String(s ?? '').replace(/\D/g, '')
  return so ? Number(so) : ''
}

/** Vị trí con trỏ đứng sau `n` chữ số đầu tiên trong chuỗi đã định dạng (giữ con trỏ khi chèn dấu chấm). */
export const viTriSauSo = (chuoi, n) => {
  if (n <= 0) return 0
  let dem = 0
  for (let i = 0; i < chuoi.length; i++) {
    if (/\d/.test(chuoi[i]) && ++dem === n) return i + 1
  }
  return chuoi.length
}

// Ngày giờ từ API (Instant ISO, giờ UTC) → giờ Việt Nam "HH:mm dd/MM/yyyy" cho phiếu in /
// chi tiết hoá đơn. Chuỗi không phải ngày hợp lệ thì trả nguyên văn, rỗng thì ''.
export const ngayGio = (s) => {
  if (!s) return ''
  const d = new Date(s)
  if (Number.isNaN(d.getTime())) return String(s)
  return d.toLocaleString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh', hour: '2-digit', minute: '2-digit', day: '2-digit', month: '2-digit', year: 'numeric' })
}
