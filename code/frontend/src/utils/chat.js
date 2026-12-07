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

// ------------------------------------------------------------------ #211 giao diện kiểu Messenger

export const ANH_TOI_DA = 5 * 1024 * 1024
export const ANH_CHO_PHEP = ['image/jpeg', 'image/png', 'image/webp']

/** Kiểm tra ảnh trước khi gửi; hợp lệ → null, không thì câu báo lỗi. */
export function loiAnh(file) {
  if (!file) return 'Chưa chọn ảnh'
  if (!ANH_CHO_PHEP.includes(file.type)) return 'Chỉ gửi được ảnh JPG, PNG hoặc WEBP'
  if (file.size > ANH_TOI_DA) return 'Ảnh tối đa 5 MB'
  return null
}

export const EMOJI = Object.freeze(['😀', '😁', '😂', '🤣', '😊', '😍', '🥰', '😘', '😉', '😎', '🤩', '🥳', '🙂', '🤔', '😅', '😢',
  '😭', '😡', '😮', '😴', '👍', '👎', '👌', '🙏', '👏', '🙌', '💪', '🤝', '❤️', '🧡', '💛', '💚', '💙', '💜', '🔥', '✨',
  '🎉', '🎁', '👟', '👠', '🛒', '📦', '🚚', '💳', '✅', '❌', '⭐', '💯'])

/** Chữ cái đầu cho ảnh đại diện: "Nguyễn Văn An" → "NA", "Khách #12" → "K". */
export function chuCaiDau(ten) {
  const tu = String(ten || '').replace(/[#\d]+/g, ' ').trim().split(/\s+/).filter(Boolean)
  if (!tu.length) return '?'
  const dau = tu[0][0], cuoi = tu.length > 1 ? tu[tu.length - 1][0] : ''
  return (dau + cuoi).toUpperCase()
}

const MAU_AVATAR = ['#0F52BA', '#E8590C', '#2B8A3E', '#AE3EC9', '#C2255C', '#1098AD', '#5F3DC4', '#D9480F']
/** Màu ảnh đại diện cố định theo khóa (id cuộc chat / tên). */
export function mauAvatar(khoa) {
  const s = String(khoa ?? '')
  let h = 0
  for (const c of s) h = (h * 31 + c.charCodeAt(0)) >>> 0
  return MAU_AVATAR[h % MAU_AVATAR.length]
}

const ngay = (iso) => (iso ? new Date(iso.length > 19 ? iso : iso + (iso.length === 16 ? ':00' : '')) : null)

/** Giờ ngắn ở danh sách: hôm nay "14:05", hôm qua "Hôm qua", trong 7 ngày "T3", còn lại "27/11". */
export function thoiGianNgan(iso, bayGio = new Date()) {
  const d = ngay(iso)
  if (!d || isNaN(d)) return ''
  const dau = (x) => new Date(x.getFullYear(), x.getMonth(), x.getDate()).getTime()
  const lech = Math.round((dau(bayGio) - dau(d)) / 86400000)
  if (lech <= 0) return gioPhut(iso)
  if (lech === 1) return 'Hôm qua'
  if (lech < 7) return ['CN', 'T2', 'T3', 'T4', 'T5', 'T6', 'T7'][d.getDay()]
  return `${String(d.getDate()).padStart(2, '0')}/${String(d.getMonth() + 1).padStart(2, '0')}`
}

/** Phía của tin trong khung chat: tin "của mình" nằm bên phải. Màn nhân viên: AI + nhân viên; khung khách: khách. */
export function laCuaMinh(t, phia) {
  return phia === 'khach' ? t.nguoiGui === 'KHACH' : (t.nguoiGui === 'AI' || t.nguoiGui === 'NHAN_VIEN')
}

/**
 * Gom tin như Messenger: tin liền nhau cùng người gửi (cách nhau < 5 phút) thành một nhóm — chỉ hiện tên ở tin đầu,
 * ảnh đại diện ở tin cuối. Cách nhau ≥ 15 phút thì chèn mốc thời gian.
 * @returns {{t, dauNhom: boolean, cuoiNhom: boolean, moc: string|null}[]}
 */
export function nhomTin(tin, bayGio = new Date()) {
  const ra = []
  const ms = (t) => (ngay(t.thoiGian)?.getTime() ?? 0)
  for (let i = 0; i < tin.length; i++) {
    const t = tin[i], truoc = tin[i - 1], sau = tin[i + 1]
    const moc = !truoc || ms(t) - ms(truoc) >= 15 * 60000 ? mocThoiGian(t.thoiGian, bayGio) : null
    const cungNhom = (a, b) => a && b && a.nguoiGui === b.nguoiGui && a.nguoiGui !== 'HE_THONG'
      && (a.tenNhanVien || '') === (b.tenNhanVien || '') && Math.abs(ms(b) - ms(a)) < 5 * 60000
    ra.push({ t, moc, dauNhom: moc != null || !cungNhom(truoc, t), cuoiNhom: !cungNhom(t, sau) || (sau && ms(sau) - ms(t) >= 15 * 60000) })
  }
  return ra
}

/** Mốc thời gian giữa khung chat: hôm nay "14:05", ngày khác "14:05, 27/11". */
export function mocThoiGian(iso, bayGio = new Date()) {
  const d = ngay(iso)
  if (!d || isNaN(d)) return ''
  const cungNgay = d.toDateString() === bayGio.toDateString()
  return cungNgay ? gioPhut(iso) : `${gioPhut(iso)}, ${String(d.getDate()).padStart(2, '0')}/${String(d.getMonth() + 1).padStart(2, '0')}`
}

export const TAB_CHAT = Object.freeze([
  { ma: 'tat-ca', nhan: 'Tất cả' }, { ma: 'chua-doc', nhan: 'Chưa đọc' },
  { ma: 'can-nv', nhan: 'Cần nhân viên' }, { ma: 'da-dong', nhan: 'Đã đóng' }])

/** Lọc danh sách cuộc chat theo tab + ô tìm (tên khách / tin cuối, không phân biệt dấu). */
export function locCuocChat(ds, tab, tuKhoa) {
  const bo = (s) => String(s || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/đ/g, 'd').replace(/Đ/g, 'D').toLowerCase()
  const q = bo(tuKhoa).trim()
  return ds.filter(c => {
    if (tab === 'chua-doc' && !(c.soChuaDoc > 0)) return false
    if (tab === 'can-nv' && !c.canNhanVien) return false
    // cuộc đã đóng chỉ hiện ở tab Đã đóng
    if (tab === 'da-dong' ? c.trangThai !== 'DONG' : c.trangThai === 'DONG') return false
    return !q || bo(c.tenKhach).includes(q) || bo(c.tinCuoi).includes(q)
  })
}
