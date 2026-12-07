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
  DIEU_CHINH: 'Điều chỉnh',      // #221
  SINH_NHAT: 'Quà sinh nhật',
  HET_HAN: 'Hết hạn',
}
export const LOAI_DIEM = Object.freeze(Object.keys(LOAI))
export const MAU_HANG = Object.freeze({ DONG: '#B87333', BAC: '#8A9BA8', VANG: '#D4A017' })

/** #221: số ngày còn lại tới hạn điểm (âm = đã quá hạn); null nếu không có hạn. */
export function soNgayConLai(hanIso, bayGio = new Date()) {
  if (!hanIso) return null
  return Math.ceil((new Date(hanIso).getTime() - bayGio.getTime()) / 86400000)
}

/** #221: % thay đổi so với tháng trước (làm tròn); tháng trước 0 → null. */
export function phanTramDoi(nay, truoc) {
  const a = Number(nay) || 0, b = Number(truoc) || 0
  if (b === 0) return null
  return Math.round(((a - b) / b) * 100)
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

/** #221: CSV danh sách thành viên (mở bằng Excel). */
export function csvThanhVien(ds) {
  const o = v => `"${(v ?? '').toString().replace(/"/g, '""')}"`
  const ngay = iso => (iso ? new Date(iso).toLocaleDateString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh' }) : '')
  const dau = ['STT', 'Mã KH', 'Họ tên', 'SĐT', 'Email', 'Hạng', 'Chi tiêu 12 tháng', 'Điểm', 'Còn thiếu lên hạng', 'Hạn điểm']
  const dong = (ds || []).map((x, i) => [i + 1, x.ma, x.ten, x.soDienThoai, x.email, x.tenHang, Math.round(Number(x.chiTieu12Thang) || 0),
    x.diem, x.hangKe ? Math.round(Number(x.conThieuLenHang) || 0) : '', ngay(x.hanDiem)].map(o).join(','))
  return '﻿' + [dau.map(o).join(',')].concat(dong).join('\r\n')
}

/** #221: kiểm tra form cấu hình trước khi gửi (server kiểm tra lại). */
export function loiCauHinhDiem(c) {
  if (!c) return 'Thiếu cấu hình'
  const so = (v) => Number(v)
  if (!(so(c.phanTramTich) >= 0 && so(c.phanTramTich) <= 20)) return 'Tỉ lệ tích điểm từ 0 đến 20%'
  if (!(so(c.giaTriDiem) >= 100 && so(c.giaTriDiem) <= 100000)) return 'Giá trị 1 điểm từ 100 đến 100.000 ₫'
  if (!(so(c.toiDaPhanTramDon) >= 0 && so(c.toiDaPhanTramDon) <= 100)) return 'Dùng điểm tối đa từ 0 đến 100% đơn'
  if (!(so(c.nguongBac) > 0 && so(c.nguongVang) > so(c.nguongBac))) return 'Mốc hạng Vàng phải lớn hơn mốc hạng Bạc (và lớn hơn 0)'
  if (!(so(c.heSoDong) <= so(c.heSoBac) && so(c.heSoBac) <= so(c.heSoVang))) return 'Hệ số hạng cao phải lớn hơn hoặc bằng hạng thấp'
  if (!(so(c.thangHetHan) >= 1 && so(c.thangHetHan) <= 60)) return 'Thời hạn điểm từ 1 đến 60 tháng'
  if (!(so(c.ngayBaoTruoc) >= 0 && so(c.ngayBaoTruoc) <= 90)) return 'Báo trước từ 0 đến 90 ngày'
  return null
}
