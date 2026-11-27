// #203: hàm thuần cho box chat (khách + màn Chat của nhân viên).

const KHOA_KEY = 'bshoes_chat_khoa'

/** Khóa chat của trình duyệt (khách vãng lai): đọc lại hoặc sinh mới. */
export function khoaChat(storage = globalThis.localStorage) {
  try {
    const k = storage?.getItem(KHOA_KEY)
    if (k && /^[A-Za-z0-9-]{16,64}$/.test(k)) return k
  } catch { /* bỏ qua */ }
  const moi = globalThis.crypto?.randomUUID?.() ||
    'k' + Date.now().toString(36) + Math.random().toString(36).slice(2) + Math.random().toString(36).slice(2)
  luuKhoaChat(moi, storage)
  return moi
}

export function luuKhoaChat(k, storage = globalThis.localStorage) {
  try { storage?.setItem(KHOA_KEY, k) } catch { /* bỏ qua */ }
}

/** Gộp tin mới vào danh sách (bỏ trùng theo id, giữ thứ tự id). */
export function gopTin(cu, moi) {
  if (!moi?.length) return cu
  const co = new Set(cu.map(t => t.id))
  const them = moi.filter(t => !co.has(t.id))
  if (!them.length) return cu
  return [...cu, ...them].sort((a, b) => a.id - b.id)
}

export const idCuoi = (tin) => (tin.length ? tin[tin.length - 1].id : 0)

/** Dòng trạng thái ở đầu khung chat của khách. */
export function moTaTrangThai(c) {
  if (!c) return ''
  if (c.trangThai === 'NHAN_VIEN') return `Nhân viên ${c.tenNhanVien || ''} đang hỗ trợ bạn`.replace('  ', ' ')
  if (c.canNhanVien) return c.nhanVienOnline ? 'Đang chờ nhân viên — trợ lý AI hỗ trợ trong lúc chờ' : 'Trợ lý AI đang hỗ trợ (nhân viên chưa trực tuyến)'
  return 'Trợ lý AI đang hỗ trợ'
}

/** Tên người gửi hiển thị trên bong bóng. */
export function tenNguoiGui(t, phiaNhanVien = false) {
  if (t.nguoiGui === 'KHACH') return phiaNhanVien ? 'Khách' : 'Bạn'
  if (t.nguoiGui === 'AI') return 'Trợ lý AI'
  if (t.nguoiGui === 'NHAN_VIEN') return t.tenNhanVien || 'Nhân viên'
  return ''
}

/** "HH:mm" từ LocalDateTime ISO ("2026-11-27T10:05:00"). */
export function gioPhut(iso) {
  const m = /T(\d{2}):(\d{2})/.exec(iso || '')
  return m ? `${m[1]}:${m[2]}` : ''
}

export const NHAN_TRANG_THAI = Object.freeze({ AI: 'AI đang trả lời', NHAN_VIEN: 'Nhân viên', DONG: 'Đã đóng' })
