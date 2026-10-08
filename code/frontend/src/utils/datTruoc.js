// Bộ mã dat_truoc.trang_thai trong CSDL mới (khớp TrangThaiDatTruoc ở backend).
export const DT_DANG_CHO = 0
export const DT_DA_THONG_BAO = 1
export const DT_DA_CHUYEN_DON = 2
export const DT_HUY = 3

export const TRANG_THAI_DAT_TRUOC = [
  { value: DT_DANG_CHO, label: 'Đang chờ', badge: 'b-wait' },
  { value: DT_DA_THONG_BAO, label: 'Đã thông báo', badge: 'b-proc' },
  { value: DT_DA_CHUYEN_DON, label: 'Đã chuyển đơn', badge: 'b-done' },
  { value: DT_HUY, label: 'Hủy', badge: 'b-fail' },
]

function tim(t) {
  return TRANG_THAI_DAT_TRUOC.find(x => x.value === Number(t))
}

export function nhanDatTruoc(t) {
  return tim(t)?.label || '—'
}

export function badgeDatTruoc(t) {
  return tim(t)?.badge || 'b-exp'
}

/** Phiếu còn mở (chưa chuyển đơn, chưa hủy) thì mới chuyển đơn / báo hàng được. */
export function conMo(t) {
  return Number(t) === DT_DANG_CHO || Number(t) === DT_DA_THONG_BAO
}

/** Trạng thái người dùng tự chọn được; Đã chuyển đơn chỉ đạt được qua nút Chuyển đơn. */
export const TRANG_THAI_CHON_DUOC = TRANG_THAI_DAT_TRUOC.filter(x => x.value !== DT_DA_CHUYEN_DON)
