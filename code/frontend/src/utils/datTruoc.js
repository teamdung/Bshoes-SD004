// Bộ mã dat_truoc.trang_thai trong CSDL mới (khớp TrangThaiDatTruoc ở backend).
export const DT_DANG_CHO = 0
export const DT_DA_THONG_BAO = 1
export const DT_DA_CHUYEN_DON = 2
export const DT_HUY = 3

// Tên hiển thị cho người dùng (UC-AD-31): nói rõ phiếu đang ở bước nào.
export const TRANG_THAI_DAT_TRUOC = [
  { value: DT_DANG_CHO, label: 'Chờ hàng về', badge: 'b-wait' },
  { value: DT_DA_THONG_BAO, label: 'Đã báo khách', badge: 'b-proc' },
  { value: DT_DA_CHUYEN_DON, label: 'Đã tạo đơn', badge: 'b-done' },
  { value: DT_HUY, label: 'Đã hủy', badge: 'b-fail' },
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

/** Phiếu còn mở (chưa tạo đơn, chưa hủy) thì mới tạo đơn / báo hàng được. */
export function conMo(t) {
  return Number(t) === DT_DANG_CHO || Number(t) === DT_DA_THONG_BAO
}

/** Trạng thái người dùng tự chọn được; Đã tạo đơn chỉ đạt được qua nút Tạo đơn. */
export const TRANG_THAI_CHON_DUOC = TRANG_THAI_DAT_TRUOC.filter(x => x.value !== DT_DA_CHUYEN_DON)

// ---- tiền cọc (UC-AD-31): dat_truoc.trang_thai_coc, khớp DatCocRules ở backend ----
export const COC_CHUA_NHAN = 0
export const COC_DA_NHAN = 1
export const COC_DA_HOAN = 2
export const TY_LE_COC = 0.15

const TRANG_THAI_COC = [
  { value: COC_CHUA_NHAN, label: 'Chưa nhận cọc', badge: 'b-wait' },
  { value: COC_DA_NHAN, label: 'Đã nhận cọc', badge: 'b-done' },
  { value: COC_DA_HOAN, label: 'Đã hoàn cọc', badge: 'b-exp' },
]
export function nhanCoc(t) {
  return TRANG_THAI_COC.find(x => x.value === Number(t))?.label || '—'
}
export function badgeCoc(t) {
  return TRANG_THAI_COC.find(x => x.value === Number(t))?.badge || 'b-exp'
}

/** Cọc tối thiểu: 15% (đơn giá × số lượng), làm tròn LÊN tới 1.000đ — như DatCocRules.toiThieu. */
export function tienCocToiThieu(donGia, soLuong = 1) {
  const tong = (Number(donGia) || 0) * Math.max(1, Number(soLuong) || 1)
  if (tong <= 0) return 0
  return Math.ceil((tong * TY_LE_COC) / 1000) * 1000
}
