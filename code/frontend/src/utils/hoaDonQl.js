// #187: màn "Quản lý hoá đơn" theo mẫu — loại hóa đơn, lọc (tìm / loại / khoảng ngày / trạng thái), đếm theo trạng thái, CSV.
import { vnd, ngayGio } from './format'
import { TT_LABEL } from './hoaDonTrangThai'
import { ngayVN } from './phieuGiamGiaQl'

export const LOAI_HOA_DON = [
  { value: 'quay', label: 'Tại quầy' },
  { value: 'quay-giao', label: 'Tại quầy - giao hàng' },
  { value: 'online', label: 'Online' },
]

/** Online; tại quầy có địa chỉ giao = "Tại quầy - giao hàng"; còn lại "Tại quầy". */
export function loaiHoaDon(r) {
  if (r?.online === true) return LOAI_HOA_DON[2]
  return (r?.diaChi || '').trim() ? LOAI_HOA_DON[1] : LOAI_HOA_DON[0]
}

export const tenKhach = (r) => (r?.khach || '').trim() || 'Khách lẻ'

/** loc: { tuKhoa, loai: '' | 'quay' | 'quay-giao' | 'online', tu, den } (ngày yyyy-MM-dd theo giờ VN). Không xét trạng thái. */
export function locHoaDon(ds, loc = {}) {
  const k = (loc.tuKhoa || '').trim().toLowerCase()
  return (ds || []).filter(r => {
    if (k && ![r.ma, tenKhach(r), r.soDienThoai].some(v => (v || '').toLowerCase().includes(k))) return false
    if (loc.loai && loaiHoaDon(r).value !== loc.loai) return false
    const ngay = ngayVN(r.ngayTao)
    if (loc.tu && (!ngay || ngay < loc.tu)) return false
    if (loc.den && (!ngay || ngay > loc.den)) return false
    return true
  })
}

/** Tab trạng thái: [{ value: '' | mã, label, so }] — "Tất cả" trước, rồi theo thứ tự mã trạng thái. */
export function tabTrangThai(ds) {
  const dem = {}
  for (const r of ds || []) dem[r.trangThaiCode] = (dem[r.trangThaiCode] || 0) + 1
  return [{ value: '', label: 'Tất cả', so: (ds || []).length }]
    .concat(Object.entries(TT_LABEL).map(([ma, label]) => ({ value: Number(ma), label, so: dem[ma] || 0 })))
}

export function csvHoaDon(ds) {
  const o = v => `"${(v ?? '').toString().replace(/"/g, '""')}"`
  const dau = ['STT', 'Mã hóa đơn', 'Tên nhân viên', 'Mã nhân viên', 'Khách hàng', 'Số điện thoại', 'Loại hóa đơn', 'Tổng tiền', 'Ngày tạo', 'Trạng thái']
  const dong = (ds || []).map((r, i) => [i + 1, r.ma, r.nhanVien, r.maNhanVien, tenKhach(r), r.soDienThoai, loaiHoaDon(r).label,
    vnd(r.tongTien), r.ngayTao ? ngayGio(r.ngayTao) : '', r.trangThai || TT_LABEL[r.trangThaiCode]].map(o).join(','))
  return '﻿' + [dau.map(o).join(',')].concat(dong).join('\r\n')
}
