/**
 * Tiện ích hiển thị thông báo (UC-AD-45).
 */

export function thoiGianHienThi(iso, now = Date.now()) {
  if (!iso) return ''
  const t = Date.parse(iso)
  if (isNaN(t)) return ''
  const diffMs = Math.max(0, (typeof now === 'number' ? now : Date.parse(now)) - t)
  const sec = Math.floor(diffMs / 1000)
  if (sec < 60) return 'Vừa xong'
  const min = Math.floor(sec / 60)
  if (min < 60) return `${min} phút trước`
  const hr = Math.floor(min / 60)
  if (hr < 24) return `${hr} giờ trước`
  const day = Math.floor(hr / 24)
  if (day < 7) return `${day} ngày trước`

  const d = new Date(t)
  const pad = (n) => String(n).padStart(2, '0')
  return `${pad(d.getDate())}/${pad(d.getMonth() + 1)}/${d.getFullYear()} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

export function iconThongBao(tieuDe) {
  const s = String(tieuDe || '').toLowerCase()
  if (s.includes('hủy')) return 'bi-x-circle-fill text-danger'
  if (s.includes('thành công') || s.includes('đã giao')) return 'bi-check-circle-fill text-success'
  if (s.includes('đang được giao') || s.includes('giao cho đơn vị')) return 'bi-truck text-info'
  if (s.includes('xác nhận')) return 'bi-check2-circle text-primary'
  if (s.includes('chuyển khoản')) return 'bi-credit-card-2-front text-success'
  if (s.includes('đổi trả')) return 'bi-arrow-left-right text-warning'
  return 'bi-bell-fill text-secondary'
}
