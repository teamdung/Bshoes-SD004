// #186: màn Phiếu giảm giá theo mẫu — trạng thái theo thời gian, lọc, CSV, kiểm tra form, sắp xếp bảng chọn khách.
import { vnd } from './format'

export const LOAI_GIAM = [
  { value: 0, label: 'Giảm %' },
  { value: 1, label: 'Giảm tiền' },
  { value: 2, label: 'Miễn phí vận chuyển' },
]

/** Trạng thái hiển thị: Kết thúc (quá hạn) / Tạm dừng (tắt) / Sắp diễn ra / Đang áp dụng. */
export function trangThaiPhieu(p, bayGio = Date.now()) {
  const bd = Date.parse(p.batDau), kt = Date.parse(p.ketThuc)
  if (!Number.isNaN(kt) && kt <= bayGio) return { ma: 'ket-thuc', nhan: 'Kết thúc' }
  if (p.trangThai === false) return { ma: 'tam-dung', nhan: 'Tạm dừng' }
  if (!Number.isNaN(bd) && bd > bayGio) return { ma: 'sap', nhan: 'Sắp diễn ra' }
  return { ma: 'dang', nhan: 'Đang áp dụng' }
}

export function giaTriPhieu(p) {
  return Number(p.loai) === 0 ? `${Number(p.giaTri)}%` : vnd(p.giaTri)
}

/** Ngày yyyy-MM-dd theo giờ VN (cho ô date / so sánh khoảng ngày). */
export function ngayVN(iso) {
  if (!iso) return ''
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) return String(iso).slice(0, 10)
  return new Date(d.getTime() + 7 * 3600000).toISOString().slice(0, 10)
}

/**
 * loc: { tuKhoa, loai: '' | 0 | 1 | 2, trangThai: '' | 'sap' | 'dang' | 'ket-thuc' | 'tam-dung', loaiPhieu: '' | 0 | 1, tu, den }.
 * Từ / đến ngày: phiếu có thời gian hiệu lực giao với khoảng đó.
 */
export function locPhieu(ds, loc = {}, bayGio = Date.now()) {
  const k = (loc.tuKhoa || '').trim().toLowerCase()
  return (ds || []).filter(p => {
    if (k && !(p.ma || '').toLowerCase().includes(k) && !(p.ten || '').toLowerCase().includes(k)) return false
    if (loc.loai !== '' && loc.loai != null && Number(p.loai) !== Number(loc.loai)) return false
    if (loc.loaiPhieu !== '' && loc.loaiPhieu != null && Number(p.loaiPhieu || 0) !== Number(loc.loaiPhieu)) return false
    if (loc.trangThai && trangThaiPhieu(p, bayGio).ma !== loc.trangThai) return false
    if (loc.tu && ngayVN(p.ketThuc) < loc.tu) return false
    if (loc.den && ngayVN(p.batDau) > loc.den) return false
    return true
  })
}

/** Lỗi đầu tiên của form phiếu, '' nếu hợp lệ. Phiếu cá nhân: số lượng = số khách chọn (không kiểm tra ô số lượng). */
export function loiPhieu(f) {
  if (!(f.ten || '').trim()) return 'Nhập tên phiếu giảm giá'
  if (f.ma && !/^[A-Za-z0-9][A-Za-z0-9_-]{2,19}$/.test(f.ma.trim())) return 'Mã giảm giá 3–20 ký tự, chỉ gồm chữ không dấu, số, - và _'
  if (Number(f.loaiPhieu) === 1) {
    if (!(f.idKhachHangs || []).length) return 'Chọn ít nhất 1 khách hàng nhận phiếu'
  } else if (!(Number(f.soLuong) > 0)) return 'Số lượng phải lớn hơn 0'
  if (!f.batDau || !f.ketThuc) return 'Chọn ngày bắt đầu và ngày kết thúc'
  if (f.ketThuc <= f.batDau) return 'Ngày kết thúc phải sau ngày bắt đầu'
  if (!(Number(f.giaTri) > 0)) return 'Giá trị giảm phải lớn hơn 0'
  if (Number(f.loai) === 0 && Number(f.giaTri) > 100) return 'Giảm theo % không được quá 100%'
  if (Number(f.loai) === 0 && !(Number(f.giamToiDa) > 0)) return 'Nhập giảm tối đa cho phiếu giảm %'
  return ''
}

/** Sắp xếp bảng chọn khách theo cột (soDon / soTien), chieu 'giam' | 'tang'. */
export function xepKhach(ds, cot, chieu) {
  if (!cot) return ds
  const h = chieu === 'tang' ? 1 : -1
  return [...ds].sort((a, b) => (Number(a[cot]) - Number(b[cot])) * h || a.id - b.id)
}

/** Khoảng ngày [tu, den] (yyyy-MM-dd) của kỳ: 'tat-ca' → null; 'thang' (giaTri 'yyyy-MM'); 'nam' (giaTri 'yyyy'). */
export function khoangKy(ky, giaTri) {
  if (ky === 'thang' && /^\d{4}-\d{2}$/.test(giaTri || '')) {
    const [y, m] = giaTri.split('-').map(Number)
    const cuoi = new Date(Date.UTC(y, m, 0)).getUTCDate()
    return { tu: `${giaTri}-01`, den: `${giaTri}-${String(cuoi).padStart(2, '0')}` }
  }
  if (ky === 'nam' && /^\d{4}$/.test(String(giaTri || ''))) return { tu: `${giaTri}-01-01`, den: `${giaTri}-12-31` }
  return null
}

export function csvPhieu(ds, bayGio = Date.now()) {
  const o = v => `"${(v ?? '').toString().replace(/"/g, '""')}"`
  const dau = ['STT', 'Mã giảm giá', 'Tên giảm giá', 'Loại phiếu', 'Giá trị giảm', 'Đơn hàng tối thiểu', 'Số lượng', 'Ngày bắt đầu', 'Ngày kết thúc', 'Trạng thái']
  const dong = (ds || []).map((p, i) => [i + 1, p.ma, p.ten, Number(p.loaiPhieu) === 1 ? 'Cá nhân' : 'Công khai', giaTriPhieu(p),
    p.donToiThieu ? vnd(p.donToiThieu) : '', p.soLuong ?? '', ngayVN(p.batDau), ngayVN(p.ketThuc), trangThaiPhieu(p, bayGio).nhan].map(o).join(','))
  return '﻿' + [dau.map(o).join(',')].concat(dong).join('\r\n')
}

// ---- #199: chọn khách nhận phiếu cá nhân theo nhóm ----
// Hạng (hang) do server tính cùng quy tắc trang điểm thưởng; hanCheCod = khách đạt ngưỡng bom hàng.
export const NHOM_KHACH = [
  { value: 'VANG', label: 'Hạng Vàng' },
  { value: 'BAC', label: 'Hạng Bạc' },
  { value: 'DONG', label: 'Hạng Đồng' },
  { value: 'KHACH_MOI', label: 'Khách mới (chưa mua)', soNgay: 30 },
  { value: 'LAU_KHONG_MUA', label: 'Lâu không mua', soNgay: 90 },
  { value: 'SINH_NHAT', label: 'Sinh nhật trong tháng' },
]

const soNgayGiua = (a, b) => Math.round((Date.parse(b) - Date.parse(a)) / 86400000)

/**
 * Lọc khách theo nhóm, luôn loại khách đang bị hạn chế COD. nhom rỗng = giữ nguyên danh sách.
 * opt: { homNay: 'yyyy-mm-dd' (giờ VN), soNgay } — soNgay mặc định theo NHOM_KHACH.
 */
export function locNhomKhach(ds, nhom, opt = {}) {
  const n = NHOM_KHACH.find(x => x.value === nhom)
  if (!n) return ds
  const homNay = opt.homNay || new Date(Date.now() + 7 * 3600000).toISOString().slice(0, 10)
  const soNgay = Number(opt.soNgay) > 0 ? Number(opt.soNgay) : n.soNgay
  const thuoc = {
    KHACH_MOI: k => !k.ngayMuaGanNhat && k.ngayDangKy && soNgayGiua(k.ngayDangKy, homNay) <= soNgay,
    LAU_KHONG_MUA: k => k.ngayMuaGanNhat && soNgayGiua(k.ngayMuaGanNhat, homNay) > soNgay,
    SINH_NHAT: k => k.ngaySinh && k.ngaySinh.slice(5, 7) === homNay.slice(5, 7),
  }[nhom] || (k => k.hang === nhom)
  return ds.filter(k => !k.hanCheCod && thuoc(k))
}
