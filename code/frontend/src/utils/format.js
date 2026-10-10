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

// Ngày giờ từ API (Instant ISO, giờ UTC) → giờ Việt Nam "HH:mm dd/MM/yyyy" cho phiếu in /
// chi tiết hoá đơn. Chuỗi không phải ngày hợp lệ thì trả nguyên văn, rỗng thì ''.
export const ngayGio = (s) => {
  if (!s) return ''
  const d = new Date(s)
  if (Number.isNaN(d.getTime())) return String(s)
  return d.toLocaleString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh', hour: '2-digit', minute: '2-digit', day: '2-digit', month: '2-digit', year: 'numeric' })
}
