// #187: màn "Quản lý hoá đơn" theo mẫu — loại hóa đơn, lọc (tìm / loại / khoảng ngày / trạng thái), đếm theo trạng thái, CSV.
import { vnd, ngayGio } from './format'
import { TT, TT_LABEL, THU_TU_TT, trangThaiTone } from './hoaDonTrangThai'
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
    .concat(THU_TU_TT.map(ma => ({ value: ma, label: TT_LABEL[ma], so: dem[ma] || 0 })))
}

export function csvHoaDon(ds) {
  const o = v => `"${(v ?? '').toString().replace(/"/g, '""')}"`
  const dau = ['STT', 'Mã hóa đơn', 'Tên nhân viên', 'Mã nhân viên', 'Khách hàng', 'Số điện thoại', 'Loại hóa đơn', 'Tổng tiền', 'Ngày tạo', 'Trạng thái']
  const dong = (ds || []).map((r, i) => [i + 1, r.ma, r.nhanVien, r.maNhanVien, tenKhach(r), r.soDienThoai, loaiHoaDon(r).label,
    vnd(r.tongTien), r.ngayTao ? ngayGio(r.ngayTao) : '', r.trangThai || TT_LABEL[r.trangThaiCode]].map(o).join(','))
  return '﻿' + [dau.map(o).join(',')].concat(dong).join('\r\n')
}

/**
 * #188: bước tiếp theo của luồng giao (nút "Đổi trạng thái"): { moi, nhan, api } hoặc null.
 * api = tên hàm trong hoaDonApi. Chờ xác nhận chỉ đơn online (đơn quầy chờ là giỏ tạm).
 */
export function buocTiep(r) {
  const c = r?.trangThaiCode
  const b = c === TT.CHO_XAC_NHAN && r?.online === true ? [TT.DA_XAC_NHAN, 'xacNhan']
    : c === TT.DA_XAC_NHAN ? [TT.DANG_XU_LY, 'xuLy']
    : c === TT.DANG_XU_LY ? [TT.DANG_GIAO, 'dangGiao']
    : c === TT.DANG_GIAO ? [TT.DA_GIAO, 'daGiao']
    : c === TT.DA_GIAO ? [TT.HOAN_THANH, 'hoanThanh'] : null
  return b ? { moi: b[0], nhan: TT_LABEL[b[0]], api: b[1] } : null
}

/** Ghi chú mặc định ở hộp xác nhận đổi trạng thái. */
export const ghiChuMacDinh = (cu, moi) => `Chuyển trạng thái: ${TT_LABEL[cu]} -> ${TT_LABEL[moi]}`

/**
 * #188: thanh tiến trình — các bước đơn đã đi qua theo lịch sử (cũ → mới), bước đầu là lúc tạo.
 * Dòng lịch sử không đổi trạng thái (vd. ghi giao thất bại) bỏ qua; bước lặp lại (giao lại) giữ lần cuối.
 * Mỗi bước: { code, nhan, thoiGian, tone }.
 */
export function tienTrinh(hd, lichSu) {
  const buoc = [{ code: TT.CHO_XAC_NHAN, nhan: hd?.online === true || loaiHoaDon(hd).value !== 'quay' ? TT_LABEL[0] : 'Tạo hóa đơn', thoiGian: hd?.ngayTao }]
  for (const l of lichSu || []) {
    if (l.trangThaiMoi == null || l.trangThaiMoi === l.trangThaiCu) continue
    const cu = buoc.findIndex(b => b.code === l.trangThaiMoi)
    if (cu >= 0) buoc.splice(cu, 1)
    buoc.push({ code: l.trangThaiMoi, nhan: TT_LABEL[l.trangThaiMoi] || l.trangThai, thoiGian: l.thoiGian })
  }
  return buoc.map(b => ({ ...b, tone: trangThaiTone(b.code) }))
}
