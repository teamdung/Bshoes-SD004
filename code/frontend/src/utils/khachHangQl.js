// #184: màn Khách hàng theo mẫu — lọc danh sách, kiểm tra hộp "Thêm địa chỉ", CSV.

export const TOI_DA_DIA_CHI = 5

const bo = s => String(s ?? '').normalize('NFD').replace(/[̀-ͯ]/g, '').replace(/đ/g, 'd').replace(/Đ/g, 'D').toLowerCase()

/** loc: { tuKhoa, gioiTinh: '' | 'Nam' | 'Nữ', trangThai: '' | 'hd' | 'khd' }. Tìm theo mã / tên / SĐT / email, không dấu. */
export function locKhachHang(ds, loc = {}) {
  const k = bo(loc.tuKhoa).trim()
  return (ds || []).filter(x => {
    if (k && ![x.ma, x.ten, x.sdt, x.email].some(v => bo(v).includes(k))) return false
    if (loc.gioiTinh && x.gioiTinh !== loc.gioiTinh) return false
    if (loc.trangThai === 'hd' && x.trangThai === false) return false
    if (loc.trangThai === 'khd' && x.trangThai !== false) return false
    return true
  })
}

/** Lỗi đầu tiên của hộp "Thêm địa chỉ" (mẫu: mọi ô đều bắt buộc), '' nếu hợp lệ. */
export function loiDiaChiKhach(d) {
  const ten = (d.tenNguoiNhan || '').trim()
  if (!ten) return 'Nhập tên người nhận'
  if (!/^[\p{L}\p{M}][\p{L}\p{M} .'-]*$/u.test(ten) || ten.length > 100) return 'Tên người nhận chỉ gồm chữ cái, tối đa 100 ký tự'
  if (!/^0\d{9,10}$/.test((d.sdtNguoiNhan || '').trim())) return 'SĐT người nhận không hợp lệ (bắt đầu bằng 0, 10–11 số)'
  if (d.maTinh == null) return 'Chọn tỉnh / thành phố'
  if (d.maPhuong == null) return 'Chọn phường / xã'
  if (!(d.diaChiThem || '').trim()) return 'Nhập địa chỉ chi tiết'
  return ''
}

/** Một dòng địa chỉ để hiện: "12 Cầu Giấy, Phường …, Thành phố …". */
export function dongDiaChiKhach(d) {
  return [d.diaChiThem, d.phuong, d.thanhPho].map(x => String(x || '').trim()).filter(Boolean).join(', ')
}

/** Đặt 1 địa chỉ làm mặc định trong danh sách đang soạn (trang Thêm): đúng 1 mặc định, cái đầu tiên nếu chưa chọn. */
export function chuanMacDinh(ds) {
  const co = ds.findIndex(d => d.diaChiMacDinh)
  return ds.map((d, i) => ({ ...d, diaChiMacDinh: co < 0 ? i === 0 : i === co }))
}

export function csvKhachHang(ds) {
  const o = v => `"${(v ?? '').toString().replace(/"/g, '""')}"`
  const dau = ['STT', 'Mã KH', 'Họ tên', 'Giới tính', 'SĐT', 'Email', 'Ngày sinh', 'Địa chỉ', 'Trạng thái']
  const dong = (ds || []).map((x, i) => [i + 1, x.ma, x.ten, x.gioiTinh, x.sdt, x.email, x.ngaySinh, x.diaChi, x.trangThai === false ? 'Không hoạt động' : 'Hoạt động'].map(o).join(','))
  return '﻿' + [dau.map(o).join(',')].concat(dong).join('\r\n')
}
