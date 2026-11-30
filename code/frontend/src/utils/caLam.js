// #226: ca bán hàng (mô hình chốt ca) — hàm thuần cho các màn Lịch làm việc. Server kiểm tra lại mọi luật.

const pad = (n) => String(n).padStart(2, '0')

/** Date → 'yyyy-MM-dd' theo giờ máy (người dùng ở VN). */
export function isoNgay(d) {
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

/** 'yyyy-MM-dd' → Date (00:00 giờ máy). */
export function tuIso(s) {
  const [y, m, d] = String(s).split('-').map(Number)
  return new Date(y, m - 1, d)
}

export function congNgay(iso, n) {
  const d = tuIso(iso)
  d.setDate(d.getDate() + n)
  return isoNgay(d)
}

/** 'yyyy-MM-dd' → 'dd/MM/yyyy'. */
export function ngayVN(iso) {
  if (!iso) return ''
  const [y, m, d] = String(iso).slice(0, 10).split('-')
  return `${d}/${m}/${y}`
}

const THU = ['CN', 'Thứ 2', 'Thứ 3', 'Thứ 4', 'Thứ 5', 'Thứ 6', 'Thứ 7']
export const tenThu = (iso) => THU[tuIso(iso).getDay()]

/** 7 ngày (thứ 2 → CN) của tuần chứa ngày iso. */
export function tuanCua(iso) {
  const d = tuIso(iso)
  const lech = (d.getDay() + 6) % 7          // thứ 2 = 0
  const thu2 = isoNgay(new Date(d.getFullYear(), d.getMonth(), d.getDate() - lech))
  return Array.from({ length: 7 }, (_, i) => congNgay(thu2, i))
}

/** Mọi ngày của tháng chứa ngày iso. */
export function thangCua(iso) {
  const d = tuIso(iso)
  const soNgay = new Date(d.getFullYear(), d.getMonth() + 1, 0).getDate()
  return Array.from({ length: soNgay }, (_, i) => isoNgay(new Date(d.getFullYear(), d.getMonth(), i + 1)))
}

/** Hai khung giờ 'HH:mm' chồng nhau (nửa mở [bd, kt)). */
export function chongGio(a, b) {
  return a.gioBatDau < b.gioKetThuc && b.gioBatDau < a.gioKetThuc
}

export const TRANG_THAI_LICH = {
  SAP_TOI: { nhan: 'Sắp tới', mau: 'secondary' },
  CO_THE_MO: { nhan: 'Có thể mở ca', mau: 'primary' },
  DANG_LAM: { nhan: 'Đang làm', mau: 'success' },
  CHUA_CHOT: { nhan: 'Chưa chốt ca', mau: 'danger' },
  DA_CHOT: { nhan: 'Đã chốt', mau: 'dark' },
  CHO_XAC_NHAN: { nhan: 'Lệch — chờ QL xác nhận', mau: 'warning' },
  DA_XAC_NHAN: { nhan: 'Lệch — QL đã xác nhận', mau: 'info' },
  VANG: { nhan: 'Vắng', mau: 'danger' },
}
export const nhanTrangThaiLich = (ma) => TRANG_THAI_LICH[ma]?.nhan || ma

/** Phiên ca: 0 mở, 1 đã chốt, 2 chờ xác nhận, 3 đã xác nhận; quaGio = đang mở quá giờ kết thúc. */
export function nhanPhien(p) {
  if (!p) return ''
  if (p.trangThai === 0) return p.quaGio ? 'Quá giờ — chưa chốt' : 'Đang mở'
  return ['Đang mở', 'Đã chốt', 'Lệch — chờ xác nhận', 'Lệch — đã xác nhận'][p.trangThai] || ''
}

/** Mệnh giá tiền Việt để đếm két khi chốt ca. */
export const MENH_GIA = [500000, 200000, 100000, 50000, 20000, 10000, 5000, 2000, 1000]

/** { 500000: 3, ... } → tổng tiền. */
export function tongMenhGia(dem) {
  return MENH_GIA.reduce((t, m) => t + m * Math.max(0, Math.floor(Number(dem?.[m]) || 0)), 0)
}

/** Kiểm tra form ca mẫu trước khi gửi. */
export function loiCa(f) {
  if (!f?.tenCa?.trim()) return 'Nhập tên ca'
  if (!/^\d{2}:\d{2}/.test(f.gioBatDau || '')) return 'Chọn giờ bắt đầu'
  if (!/^\d{2}:\d{2}/.test(f.gioKetThuc || '')) return 'Chọn giờ kết thúc'
  if (f.gioKetThuc.slice(0, 5) <= f.gioBatDau.slice(0, 5)) return 'Giờ kết thúc phải sau giờ bắt đầu (ca không qua đêm)'
  return null
}

const o = (v) => `"${(v ?? '').toString().replace(/"/g, '""')}"`
const csv = (dau, dong) => '﻿' + [dau.map(o).join(',')].concat(dong.map(r => r.map(o).join(','))).join('\r\n')

export function csvCa(ds) {
  return csv(['STT', 'Tên ca', 'Giờ bắt đầu', 'Giờ kết thúc', 'Mô tả', 'Trạng thái'],
    (ds || []).map((c, i) => [i + 1, c.tenCa, c.gioBatDau, c.gioKetThuc, c.moTa, c.trangThai ? 'Hoạt động' : 'Ngừng']))
}

export function csvLich(ds) {
  return csv(['STT', 'Ngày làm', 'Thứ', 'Mã NV', 'Tên nhân viên', 'Ca', 'Khung giờ', 'Trạng thái', 'Ghi chú'],
    (ds || []).map((l, i) => [i + 1, ngayVN(l.ngayLam), tenThu(l.ngayLam), l.maNhanVien, l.tenNhanVien, l.tenCa,
      `${l.gioBatDau} - ${l.gioKetThuc}`, nhanTrangThaiLich(l.trangThai), l.ghiChu]))
}

export function csvPhien(ds) {
  const gio = (iso) => (iso ? new Date(iso).toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit', timeZone: 'Asia/Ho_Chi_Minh' }) : '')
  const so = (n) => (n == null ? '' : Math.round(Number(n)))
  return csv(['STT', 'Ngày', 'Mã NV', 'Nhân viên', 'Ca', 'Mở ca', 'Muộn (phút)', 'Chốt ca', 'Số đơn', 'Tiền mặt', 'Chuyển khoản', 'Khác',
    'Doanh thu', 'Tiền đầu ca', 'Tiền mặt dự kiến', 'Tiền mặt thực tế', 'Chênh lệch', 'Lý do lệch', 'Trạng thái', 'Người xác nhận'],
  (ds || []).map((p, i) => [i + 1, ngayVN(p.ngayLam), p.maNhanVien, p.tenNhanVien, `${p.tenCa} (${p.gioBatDau}-${p.gioKetThuc})`, gio(p.gioMo),
    p.phutMuon || '', gio(p.gioChot), p.soDon ?? '', so(p.tienMat), so(p.chuyenKhoan), so(p.khac), so(p.doanhThu), so(p.tienDauCa),
    so(p.tienMatDuKien), so(p.tienMatThucTe), so(p.chenhLech), p.lyDoLech, nhanPhien(p), p.nguoiXacNhan]))
}
