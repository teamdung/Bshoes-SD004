// Ca làm việc (#226), chấm công + ca bán hàng (#253) — hàm thuần cho các màn. Server kiểm tra lại mọi luật.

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

// #253: trạng thái lịch theo chấm công
export const TRANG_THAI_LICH = {
  SAP_TOI: { nhan: 'Sắp tới', mau: 'secondary' },
  CO_THE_VAO: { nhan: 'Có thể vào ca', mau: 'primary' },
  DANG_LAM: { nhan: 'Đang làm', mau: 'success' },
  CHUA_RA: { nhan: 'Chưa tan ca', mau: 'warning' },
  DA_XONG: { nhan: 'Đã làm', mau: 'dark' },
  VANG: { nhan: 'Vắng', mau: 'danger' },
}
export const nhanTrangThaiLich = (ma) => TRANG_THAI_LICH[ma]?.nhan || ma

/** Số phút → '7 giờ 30 phút' (0 → '0 giờ'). */
export function gioPhut(phut) {
  const p = Math.max(0, Math.round(Number(phut) || 0))
  const h = Math.floor(p / 60), m = p % 60
  return m ? (h ? `${h} giờ ${m} phút` : `${m} phút`) : `${h} giờ`
}

/** ISO instant → 'HH:mm' giờ VN ('' nếu trống). */
export function gioVN(iso) {
  return iso ? new Date(iso).toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit', hour12: false, timeZone: 'Asia/Ho_Chi_Minh' }) : ''
}

/** Kiểm tra phiếu thu chi trước khi gửi. */
export function loiPhieu(f) {
  if (!f?.idLoai) return 'Chọn loại thu / chi'
  const n = Number(f.soTien)
  if (!Number.isFinite(n) || n <= 0) return 'Nhập số tiền lớn hơn 0'
  if (!Number.isInteger(n)) return 'Số tiền phải là số nguyên (đồng)'
  if (!['TIEN_MAT', 'CHUYEN_KHOAN'].includes(f.hinhThuc)) return 'Chọn tiền mặt hoặc chuyển khoản'
  return null
}

export const nhanCaBanHang = (c) => (!c ? '' : c.trangThai === 0 ? 'Đang mở' : Number(c.chenhLech || 0) !== 0 ? 'Đã chốt — lệch' : 'Đã chốt')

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

const so = (n) => (n == null ? '' : Math.round(Number(n)))

/** #253: bảng chấm công — tổng theo nhân viên. */
export function csvChamCong(ds) {
  return csv(['STT', 'Mã NV', 'Nhân viên', 'Số ca xếp', 'Số ca đi làm', 'Vắng', 'Đi muộn', 'Về sớm', 'Chưa tan ca', 'Giờ theo lịch', 'Giờ làm thực tế'],
    (ds || []).map((d, i) => [i + 1, d.maNhanVien, d.tenNhanVien, d.soCaXep, d.soCaLam, d.soVang, d.soMuon, d.soVeSom, d.soChuaRa,
      gioPhut(d.phutLich), gioPhut(d.phutLam)]))
}

/** #253: chi tiết chấm công từng ca. */
export function csvChiTietCong(ds) {
  return csv(['STT', 'Ngày', 'Mã NV', 'Nhân viên', 'Ca', 'Khung giờ', 'Giờ vào', 'Giờ ra', 'Muộn (phút)', 'Về sớm (phút)', 'Giờ làm', 'Trạng thái', 'Ghi chú sửa'],
    (ds || []).map((l, i) => [i + 1, ngayVN(l.ngayLam), l.maNhanVien, l.tenNhanVien, l.tenCa, `${l.gioBatDau} - ${l.gioKetThuc}`, gioVN(l.gioVao),
      gioVN(l.gioRa), l.phutMuon || '', l.phutVeSom || '', l.phutLam ? gioPhut(l.phutLam) : '', nhanTrangThaiLich(l.trangThai),
      l.lyDoSua ? `${l.lyDoSua} (${l.nguoiSua || ''})` : '']))
}

/** #253: lịch sử ca bán hàng. */
export function csvCaBanHang(ds) {
  return csv(['STT', 'Mã ca', 'Mở lúc', 'Người mở', 'Chốt lúc', 'Người chốt', 'Số đơn', 'Tiền mặt', 'Chuyển khoản', 'Khác', 'Doanh thu',
    'Tổng thu', 'Tổng chi', 'Tiền đầu ca', 'Tiền mặt phải có', 'Tiền mặt thực tế', 'Chênh lệch', 'Lý do lệch', 'Trạng thái'],
  (ds || []).map((c, i) => [i + 1, c.maCa, c.gioMo ? new Date(c.gioMo).toLocaleString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh' }) : '', c.tenNvMo,
    c.gioChot ? new Date(c.gioChot).toLocaleString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh' }) : '', c.tenNvChot, c.soDon, so(c.tienMat),
    so(c.chuyenKhoan), so(c.khac), so(c.doanhThu), so(c.tongThu), so(c.tongChi), so(c.tienDauCa), so(c.tienMatDuKien), so(c.tienMatThucTe),
    so(c.chenhLech), c.lyDoLech, nhanCaBanHang(c)]))
}
