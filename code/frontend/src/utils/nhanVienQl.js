// #182: màn Nhân viên theo mẫu — lọc danh sách, chữ viết tắt ảnh, ghép / tách địa chỉ, đọc QR CCCD, CSV.

/** 2 chữ cái viết tắt cho ô ảnh: chữ đầu của từ đầu + từ cuối (Admin TBT → AT). */
export function viTat(ten) {
  const tu = String(ten || '').trim().split(/\s+/).filter(Boolean)
  if (!tu.length) return 'NV'
  const dau = tu[0][0], cuoi = tu.length > 1 ? tu[tu.length - 1][0] : (tu[0][1] || '')
  return (dau + cuoi).toUpperCase()
}

/** loc: { tuKhoa, idVaiTro, trangThai: '' | 'lam' | 'nghi' }. Tìm theo mã / tên / email / SĐT, không dấu. */
export function locNhanVien(ds, loc = {}) {
  const bo = s => String(s ?? '').normalize('NFD').replace(/[̀-ͯ]/g, '').replace(/đ/g, 'd').replace(/Đ/g, 'D').toLowerCase()
  const k = bo(loc.tuKhoa).trim()
  return (ds || []).filter(n => {
    if (k && ![n.ma, n.ten, n.email, n.sdt].some(x => bo(x).includes(k))) return false
    if (loc.idVaiTro && Number(n.idVaiTro) !== Number(loc.idVaiTro)) return false
    if (loc.trangThai === 'lam' && n.trangThai === false) return false
    if (loc.trangThai === 'nghi' && n.trangThai !== false) return false
    return true
  })
}

/** Địa chỉ lưu 1 chuỗi: "số nhà đường, phường / xã, tỉnh / thành" (phần trống bỏ qua). */
export function ghepDiaChi(duong, phuong, tinh) {
  return [duong, phuong, tinh].map(x => String(x || '').trim()).filter(Boolean).join(', ')
}

const chuan = s => String(s || '').toLowerCase().replace(/^(thành phố|tỉnh|tp\.?)\s+/, '').trim()

/**
 * Tách địa chỉ đã lưu thành mã tỉnh / phường + tên đường theo danh mục ds ([{ ma, ten, phuong: [{ ma, ten }] }]).
 * Tỉnh không khớp danh mục (địa chỉ cũ nhập tay) → { maTinh: null, maPhuong: null, duong: toàn bộ chuỗi }.
 */
export function tachDiaChi(diaChi, ds) {
  const phan = String(diaChi || '').split(',').map(s => s.trim()).filter(Boolean)
  if (!phan.length) return { maTinh: null, maPhuong: null, duong: '' }
  const tinh = (ds || []).find(t => chuan(t.ten) === chuan(phan[phan.length - 1]))
  if (!tinh) return { maTinh: null, maPhuong: null, duong: phan.join(', ') }
  const truoc = phan.slice(0, -1)
  const phuong = truoc.length ? (tinh.phuong || []).find(p => chuan(p.ten) === chuan(truoc[truoc.length - 1])) : null
  return { maTinh: tinh.ma, maPhuong: phuong ? phuong.ma : null, duong: (phuong ? truoc.slice(0, -1) : truoc).join(', ') }
}

/**
 * Mã QR mặt trước CCCD gắn chip: "Số CCCD|Số CMND cũ|Họ và tên|ngày sinh ddMMyyyy|Giới tính|Nơi thường trú|ngày cấp".
 * Trả { cccd, ten, ngaySinh: 'yyyy-MM-dd', gioiTinh, diaChi } hoặc null nếu không đúng dạng.
 */
export function docQrCccd(text) {
  const p = String(text || '').trim().split('|')
  if (p.length < 6 || !/^\d{9,12}$/.test(p[0])) return null
  const ns = /^(\d{2})(\d{2})(\d{4})$/.exec(p[3] || '')
  const gt = (p[4] || '').trim()
  return {
    cccd: p[0],
    ten: (p[2] || '').trim(),
    ngaySinh: ns ? `${ns[3]}-${ns[2]}-${ns[1]}` : '',
    gioiTinh: gt === 'Nam' || gt === 'Nữ' ? gt : '',
    diaChi: (p[5] || '').trim(),
  }
}

/** CSV (BOM, Excel mở được) của danh sách đang lọc. */
export function csvNhanVien(ds, tenVaiTro = n => n.vaiTro) {
  const o = v => `"${(v ?? '').toString().replace(/"/g, '""')}"`
  const dau = ['STT', 'Mã NV', 'Họ tên', 'Email', 'SĐT', 'Địa chỉ', 'Chức vụ', 'Trạng thái']
  const dong = (ds || []).map((n, i) => [i + 1, n.ma, n.ten, n.email, n.sdt, n.diaChi, tenVaiTro(n), n.trangThai === false ? 'Đã nghỉ' : 'Đang làm'].map(o).join(','))
  return '﻿' + [dau.map(o).join(',')].concat(dong).join('\r\n')
}
