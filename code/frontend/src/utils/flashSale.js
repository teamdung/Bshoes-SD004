// Khối Flash Sale trang chủ (UC-AD-55): đồng hồ đếm ngược, trạng thái chương trình, thanh suất.

/** Tách số mili-giây còn lại thành ngày / giờ / phút / giây (âm thì coi như 0). */
export function demNguoc(ms) {
  const t = Math.max(0, Math.floor((Number(ms) || 0) / 1000))
  return { ngay: Math.floor(t / 86400), gio: Math.floor((t % 86400) / 3600), phut: Math.floor((t % 3600) / 60), giay: t % 60 }
}

const hai = n => String(n).padStart(2, '0')

/** "05:03:09", hoặc "2 ngày 05:03:09" khi còn từ 1 ngày. */
export function nhanDemNguoc(ms) {
  const d = demNguoc(ms)
  const hms = `${hai(d.gio)}:${hai(d.phut)}:${hai(d.giay)}`
  return d.ngay > 0 ? `${d.ngay} ngày ${hms}` : hms
}

/**
 * Trạng thái chương trình theo giờ hiện tại (đã chỉnh lệch giờ server):
 * 'sap' chưa bắt đầu, 'chay' đang chạy, 'het' đã kết thúc.
 */
export function trangThaiCt(ct, nowMs) {
  const bd = Date.parse(ct?.batDau), kt = Date.parse(ct?.ketThuc)
  if (Number.isFinite(kt) && nowMs >= kt) return 'het'
  if (Number.isFinite(bd) && nowMs < bd) return 'sap'
  return 'chay'
}

/** Mili-giây tới mốc kế tiếp: tới lúc kết thúc nếu đang chạy, tới lúc bắt đầu nếu sắp chạy. */
export function conLaiMs(ct, nowMs) {
  const tt = trangThaiCt(ct, nowMs)
  if (tt === 'sap') return Date.parse(ct.batDau) - nowMs
  if (tt === 'chay') return Date.parse(ct.ketThuc) - nowMs
  return 0
}

/** Độ lệch giờ máy khách so với server (ms) để đồng hồ không phụ thuộc giờ máy sai. */
export function lechGio(gioServer, nowClientMs = Date.now()) {
  const s = Date.parse(gioServer)
  return Number.isFinite(s) ? s - nowClientMs : 0
}

/** % thanh "đã bán" (0–100); không giới hạn suất thì null. */
export function tienDo(daBan, gioiHan) {
  if (gioiHan == null) return null
  const g = Number(gioiHan)
  if (!(g > 0)) return 100
  return Math.min(100, Math.round(((Number(daBan) || 0) / g) * 100))
}

/** Hàng còn mua được theo giá flash sale: còn suất (hoặc không giới hạn) và còn tồn. */
export function conMuaDuoc(h) {
  return (h?.conLai == null || h.conLai > 0) && (Number(h?.ton) || 0) > 0
}
