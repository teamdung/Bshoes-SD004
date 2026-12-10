// #173: Danh sách biến thể (trang người bán) — trải phẳng, lọc, CSV, bật / tắt.
import { trangThaiSo, TT_NGUNG_BAN, TT_DANG_BAN, TT_HET_HANG, TT_DAT_TRUOC, ngayInput } from './bienThe'
import { anhTheoMau } from './anhSanPham'
import { LOC_SO_LUONG } from './sanPhamQl'
import { vnd } from './format'

/** Mọi biến thể của các sản phẩm thành một danh sách dòng (giữ idSpct của server). */
export function traiPhang(sanPhams) {
  const rows = []
  ;(sanPhams || []).forEach(p => (p.bienThe || []).forEach(v => {
    rows.push({
      key: v.id != null ? 'v' + v.id : (p.id + '-' + v.ma), idSpct: v.id, idSanPham: p.id, maSP: p.ma,
      ma: v.ma, tenSP: p.ten, mau: v.mau, size: v.size, gia: v.gia, giaNhap: v.giaNhap ?? '',
      ton: v.ton, tonToiThieu: v.tonToiThieu ?? 5, trangThai: trangThaiSo(v.trangThai),
      imageUrl: v.imageUrl || '', anh: anhTheoMau(p.anh, v.mau, [v.imageUrl, p.imageUrl])[0] || '',
      ngayDuKienRaMat: ngayInput(v.ngayDuKienRaMat), ngayDuKienCoHang: ngayInput(v.ngayDuKienCoHang),
    })
  }))
  return rows
}

/** Nhãn trạng thái ở bảng: Ngừng bán / Đặt trước giữ nguyên, còn lại theo tồn (Còn hàng / Hết hàng). */
export function nhanBang(r) {
  if (r.trangThai === TT_NGUNG_BAN) return { nhan: 'Ngừng bán', loai: 'ngung' }
  if (r.trangThai === TT_DAT_TRUOC) return { nhan: 'Đặt trước', loai: 'dat' }
  return (Number(r.ton) || 0) > 0 ? { nhan: 'Còn hàng', loai: 'con' } : { nhan: 'Hết hàng', loai: 'het' }
}

/** Bật công tắc: có tồn → Đang bán, không → Hết hàng (Đang bán bắt buộc tồn > 0). Tắt → Ngừng bán. */
export function trangThaiKhiBat(r, bat) {
  if (!bat) return TT_NGUNG_BAN
  return (Number(r.ton) || 0) > 0 ? TT_DANG_BAN : TT_HET_HANG
}

/**
 * loc: { tuKhoa, mau, size, soLuong, giaTu, giaDen, giaMax, trangThai: ''|'con'|'het', idSanPham, dayDu }.
 * dayDu = false thì ẩn biến thể Ngừng bán ("Hiển thị đầy đủ biến thể" để hiện cả).
 */
export function locBienThe(ds, loc = {}) {
  const k = (loc.tuKhoa || '').trim().toLowerCase()
  const sl = LOC_SO_LUONG.find(x => x.value === loc.soLuong)
  const locGia = loc.giaMax != null && (Number(loc.giaTu) > 0 || Number(loc.giaDen) < Number(loc.giaMax))
  return (ds || []).filter(r => {
    const ton = Number(r.ton) || 0
    if (!loc.dayDu && r.trangThai === TT_NGUNG_BAN) return false
    if (loc.idSanPham != null && r.idSanPham !== loc.idSanPham) return false
    if (k && ![r.ma, r.maSP, r.tenSP, r.mau, r.size].some(x => (x || '').toString().toLowerCase().includes(k))) return false
    if (loc.mau && r.mau !== loc.mau) return false
    if (loc.size && r.size !== loc.size) return false
    if (sl && !sl.khop(ton)) return false
    if (loc.trangThai === 'con' && ton <= 0) return false
    if (loc.trangThai === 'het' && ton > 0) return false
    if (locGia && (Number(r.gia) < Number(loc.giaTu) || Number(r.gia) > Number(loc.giaDen))) return false
    return true
  })
}

export function csvBienThe(ds) {
  const o = v => `"${(v ?? '').toString().replace(/"/g, '""')}"`
  const dau = ['STT', 'Mã sản phẩm', 'Tên sản phẩm', 'Mã biến thể', 'Màu sắc', 'Kích cỡ', 'Số lượng tồn', 'Giá bán', 'Trạng thái']
  const dong = (ds || []).map((r, i) => [i + 1, r.maSP, r.tenSP, r.ma, r.mau, r.size, r.ton, vnd(r.gia), nhanBang(r).nhan].map(o).join(','))
  return '﻿' + [dau.map(o).join(',')].concat(dong).join('\r\n')
}

/**
 * #275: validate hàng Đặt trước ở form sửa biến thể (khớp SanPhamChiTietServiceImpl.kiemTraDatTruoc). Khi CHUYỂN SANG Đặt trước
 * hoặc đổi ngày ra mắt: bắt buộc ngày ra mắt, phải SAU hôm nay (tới ngày đó sản phẩm tự rời khối Đặt trước của cửa hàng).
 * x / goc: { trangThai, ngayDuKienRaMat 'yyyy-MM-dd', ngayDuKienCoHang }; homNay 'yyyy-MM-dd'. Trả '' nếu hợp lệ.
 */
export function loiDatTruoc(x, goc, homNay) {
  if (x.ngayDuKienRaMat && x.ngayDuKienCoHang && x.ngayDuKienCoHang < x.ngayDuKienRaMat) return 'Ngày dự kiến có hàng không được trước ngày dự kiến ra mắt'
  if (trangThaiSo(x.trangThai) !== TT_DAT_TRUOC) return ''
  const doi = !goc || trangThaiSo(goc.trangThai) !== TT_DAT_TRUOC || (goc.ngayDuKienRaMat || '') !== (x.ngayDuKienRaMat || '')
  if (!doi) return ''
  if (!x.ngayDuKienRaMat) return 'Hàng Đặt trước phải có ngày dự kiến ra mắt'
  if (x.ngayDuKienRaMat <= homNay) {
    const [y, m, d] = homNay.split('-')
    return `Ngày dự kiến ra mắt của hàng Đặt trước phải sau hôm nay (${d}/${m}/${y}) — tới ngày ra mắt sản phẩm tự rời khối Đặt trước của cửa hàng`
  }
  return ''
}
