// Thêm nhiều biến thể một lúc (UC-AD-93): ma trận màu × size như "phân loại hàng" của Shopee.
import { TT_DANG_BAN } from './bienThe'

const khoa = (mau, size) => `${mau}|${size}`.toLowerCase()

/**
 * Bảng tổ hợp màu × size. Giữ giá trị đã chỉnh của dòng cũ (theo màu + size) khi thu ngân tích thêm /
 * bỏ màu, size; tổ hợp sản phẩm đã có thì đánh dấu `daCo` và không chọn.
 * @param {string[]} maus  @param {string[]} sizes
 * @param {Array<{mau, size}>} daCo biến thể hiện có của sản phẩm
 * @param {object} macDinh { gia, giaNhap, ton, tonToiThieu, trangThai } cho dòng mới
 * @param {Array} cu bảng hiện tại (để giữ chỉnh sửa)
 */
export function toHop(maus, sizes, daCo = [], macDinh = {}, cu = []) {
  const coSan = new Set((daCo || []).map(v => khoa(v.mau, v.size)))
  const theoKhoa = new Map((cu || []).map(r => [khoa(r.mau, r.size), r]))
  const ds = []
  for (const mau of maus || []) {
    for (const size of sizes || []) {
      const k = khoa(mau, size)
      if (coSan.has(k)) { ds.push({ mau, size, daCo: true, chon: false }); continue }
      const r = theoKhoa.get(k)
      ds.push(r && !r.daCo ? r : { mau, size, daCo: false, chon: true, ...macDinh })
    }
  }
  return ds
}

/** Áp giá trị chung cho mọi dòng đang chọn (ô trống thì giữ giá trị dòng). */
export function apChung(ds, chung) {
  const co = v => v !== '' && v != null
  return (ds || []).map(r => (r.daCo || !r.chon ? r : {
    ...r,
    ...(co(chung.gia) ? { gia: chung.gia } : {}),
    ...(co(chung.giaNhap) ? { giaNhap: chung.giaNhap } : {}),
    ...(co(chung.ton) ? { ton: chung.ton } : {}),
    ...(co(chung.tonToiThieu) ? { tonToiThieu: chung.tonToiThieu } : {}),
    ...(co(chung.trangThai) ? { trangThai: chung.trangThai } : {}),
  }))
}

/** Lỗi của một dòng (cùng luật với thêm từng biến thể ở màn Sản phẩm chi tiết), '' = hợp lệ. */
export function loiDong(r) {
  if (!(Number(r.gia) > 0)) return 'Giá bán phải lớn hơn 0'
  if (r.giaNhap !== '' && r.giaNhap != null && Number(r.giaNhap) < 0) return 'Giá nhập không được âm'
  if (r.ton === '' || r.ton == null || !(Number(r.ton) >= 0) || !Number.isInteger(Number(r.ton))) return 'Tồn phải là số nguyên ≥ 0'
  if (!(Number(r.tonToiThieu) >= 0)) return 'Tồn tối thiểu phải ≥ 0'
  if (Number(r.trangThai) === TT_DANG_BAN && !(Number(r.ton) > 0)) return 'Đang bán phải có tồn > 0 (chọn Đặt trước nếu chưa có hàng)'
  return ''
}

/** Dòng gửi lên server: chỉ dòng đang chọn, chưa có; giá nhập trống → null. */
export function dongGui(ds) {
  return (ds || []).filter(r => r.chon && !r.daCo).map(r => ({
    mau: r.mau, size: r.size, gia: Number(r.gia), ton: Number(r.ton),
    giaNhap: r.giaNhap === '' || r.giaNhap == null ? null : Number(r.giaNhap),
    tonToiThieu: Number(r.tonToiThieu), trangThai: Number(r.trangThai),
  }))
}
