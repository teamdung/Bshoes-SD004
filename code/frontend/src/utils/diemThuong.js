// Tính toán điểm thưởng phía giao diện (UC-AD-60) — cùng luật với DiemThuongService ở backend
// (server vẫn kiểm tra lại khi đặt / thanh toán).

/**
 * Số điểm tối đa được dùng cho đơn: không quá số đang có, không quá toiDaPhanTram% tiền hàng.
 * @param {number} tienHang tiền hàng sau voucher, chưa ship
 * @param {{diem:number, giaTriDiem:number, toiDaPhanTramDon:number}|null} dt tổng quan điểm từ API
 */
export function toiDaDung(tienHang, dt) {
  if (!dt || !(dt.giaTriDiem > 0)) return 0
  const theoDon = Math.floor(((Number(tienHang) || 0) * (dt.toiDaPhanTramDon || 0)) / (100 * dt.giaTriDiem))
  return Math.max(0, Math.min(Number(dt.diem) || 0, theoDon))
}

/** Số khách gõ → số nguyên trong 0…toiDa. */
export function kepDiem(raw, toiDa) {
  const n = Math.floor(Number(raw))
  if (!Number.isFinite(n) || n < 0) return 0
  return Math.min(n, Math.max(0, toiDa))
}

/** Tiền được giảm khi dùng `diem` điểm. */
export function tienGiamDiem(diem, dt) {
  return (Number(diem) || 0) * (dt?.giaTriDiem || 0)
}

const LOAI = {
  TICH: 'Tích điểm',
  DUNG: 'Dùng điểm',
  HOAN_DUNG: 'Hoàn điểm đã dùng',
  TRU_TICH: 'Thu hồi điểm',
}
export const tenLoaiDiem = (loai) => LOAI[loai] || loai

/** % tiến tới hạng kế tiếp (0–100); đã hạng cao nhất thì 100. */
export function phanTramLenHang(dt) {
  if (!dt || !dt.hangKe) return 100
  const ke = (dt.cacHang || []).find(h => h.ten === dt.hangKe)
  const hienTai = (dt.cacHang || []).find(h => h.ma === dt.maHang)
  if (!ke) return 100
  const tu = hienTai ? hienTai.tuChiTieu : 0
  const pct = ((Number(dt.chiTieu12Thang) || 0) - tu) / (ke.tuChiTieu - tu) * 100
  return Math.max(0, Math.min(100, Math.round(pct)))
}
