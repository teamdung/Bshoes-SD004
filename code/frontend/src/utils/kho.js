// Nghiệp vụ kho phía giao diện (UC-AD-58): soạn phiếu nhập, nhãn loại biến động tồn.
import { boDau } from './timKiem'

export const TOI_DA_DONG = 100
export const TOI_DA_SO_LUONG = 100000

/**
 * Thêm một biến thể vào phiếu đang soạn. Đã có thì cộng số lượng thay vì thêm dòng trùng.
 * @param {Array} dong các dòng đang có ({ idSanPhamChiTiet, soLuong, giaNhap, nhan })
 * @param {{ idSpct: number, ma?: string, tenSP?: string, mau?: string, size?: string, giaNhap?: any }} v
 * @param {number} soLuong mặc định 1
 */
export function themDong(dong, v, soLuong = 1) {
  if (!v || v.idSpct == null) return [...(dong || [])]
  const sl = Math.max(1, Math.floor(Number(soLuong) || 1))
  const ds = [...(dong || [])]
  const i = ds.findIndex(d => d.idSanPhamChiTiet === v.idSpct)
  if (i >= 0) {
    ds[i] = { ...ds[i], soLuong: (Number(ds[i].soLuong) || 0) + sl }
    return ds
  }
  return [...ds, {
    idSanPhamChiTiet: v.idSpct,
    soLuong: sl,
    giaNhap: v.giaNhap === '' || v.giaNhap == null ? '' : Number(v.giaNhap),
    nhan: nhanBienThe(v),
  }]
}

export function nhanBienThe(v) {
  return [v.ma, v.tenSP, [v.mau, v.size && 'size ' + v.size].filter(Boolean).join(' · ')].filter(Boolean).join(' — ')
}

/** Tổng số lượng và tổng tiền (chỉ tính dòng có giá nhập). */
export function tongPhieu(dong) {
  let tongSl = 0, tongTien = 0
  for (const d of dong || []) {
    const sl = Number(d.soLuong) || 0
    tongSl += sl
    if (d.giaNhap !== '' && d.giaNhap != null) tongTien += sl * (Number(d.giaNhap) || 0)
  }
  return { tongSl, tongTien }
}

/** Lỗi đầu tiên của phiếu đang soạn, rỗng nếu hợp lệ — cùng luật với server. */
export function loiPhieu(dong, ghiChu = '') {
  if (!dong || !dong.length) return 'Thêm ít nhất một biến thể vào phiếu'
  if (dong.length > TOI_DA_DONG) return `Tối đa ${TOI_DA_DONG} dòng mỗi phiếu`
  for (const d of dong) {
    const sl = Number(d.soLuong)
    if (!Number.isInteger(sl) || sl <= 0) return `Số lượng của ${d.nhan || 'một dòng'} phải là số nguyên lớn hơn 0`
    if (sl > TOI_DA_SO_LUONG) return `Số lượng tối đa ${TOI_DA_SO_LUONG} mỗi biến thể`
    if (d.giaNhap !== '' && d.giaNhap != null && !(Number(d.giaNhap) >= 0)) return `Giá nhập của ${d.nhan || 'một dòng'} không hợp lệ`
  }
  if (String(ghiChu || '').length > 255) return 'Ghi chú tối đa 255 ký tự'
  return ''
}

/** Dữ liệu gửi server: bỏ nhãn, giá nhập trống → null. */
export function yeuCauPhieu(dong, ghiChu) {
  return {
    ghiChu: String(ghiChu || '').trim() || null,
    dong: (dong || []).map(d => ({
      idSanPhamChiTiet: d.idSanPhamChiTiet,
      soLuong: Number(d.soLuong),
      giaNhap: d.giaNhap === '' || d.giaNhap == null ? null : Number(d.giaNhap),
    })),
  }
}

/** Tìm biến thể để thêm vào phiếu: không dấu, theo từng từ trên mã / tên / màu / size. */
export function timBienThe(ds, keyword, gioiHan = 8) {
  const tu = boDau(keyword).split(' ').filter(Boolean)
  if (!tu.length) return []
  return (ds || []).filter(v => {
    const t = boDau([v.ma, v.tenSP, v.mau, v.size].join(' '))
    return tu.every(w => t.includes(w))
  }).slice(0, gioiHan)
}

export const LOAI_BIEN_DONG = {
  KHOI_TAO: { nhan: 'Tồn ban đầu', mau: 'secondary' },
  NHAP: { nhan: 'Nhập kho', mau: 'success' },
  DIEU_CHINH: { nhan: 'Điều chỉnh', mau: 'warning' },
  XUAT: { nhan: 'Xuất (bán / giữ hàng)', mau: 'danger' },
  HOAN: { nhan: 'Hoàn kho', mau: 'info' },
}

/** "+5" / "-2" / "0". */
export function soCoDau(n) {
  const x = Number(n) || 0
  return x > 0 ? `+${x}` : String(x)
}
