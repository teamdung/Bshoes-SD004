// Trang chủ cửa hàng lấy thẻ mẫu đã lọc / gom / phân trang từ server (UC-AD-78).
// File này chuyển tham số bộ lọc ↔ query string và thẻ của server → dạng thẻ mà template đang dùng.

export const ANH_MAC_DINH = '/images/shoes/img_shoe_10001.png'

/** Sắp xếp trên giao diện → tham số `sapXep` của API. */
export const SAP_XEP_API = { hot: 'ban-chay', asc: 'gia-tang', desc: 'gia-giam' }

const coGiaTri = v => v !== '' && v != null

/**
 * Query string cho GET /cua-hang/mau — bỏ ô trống, giá không phải số không âm thì bỏ.
 * @param {{phamVi?: string, danhMuc?: number, tuKhoa?: string, loc?: object, sapXep?: string, trang?: number, moiTrang?: number}} o
 */
export function thamSoMau({ phamVi, danhMuc, tuKhoa, loc = {}, sapXep, trang = 1, moiTrang = 10 } = {}) {
  const gia = v => {
    if (!coGiaTri(v)) return undefined
    const n = Number(v)
    return Number.isFinite(n) && n >= 0 ? n : undefined
  }
  const p = {
    phamVi, danhMuc: danhMuc || undefined, tuKhoa: String(tuKhoa ?? '').trim() || undefined,
    thuongHieu: loc.thuongHieu || undefined, mau: loc.mau || undefined,
    size: coGiaTri(loc.size) ? String(loc.size) : undefined,
    giaTu: gia(loc.giaMin), giaDen: gia(loc.giaMax),
    sapXep: SAP_XEP_API[sapXep] || sapXep, trang, moiTrang,
  }
  return Object.fromEntries(Object.entries(p).filter(([, v]) => v !== undefined && v !== ''))
}

/** Thẻ mẫu của server → thẻ của lưới (cùng tên trường với gomMau trước đây). */
export function theTuServer(d) {
  const giaTu = Number(d?.giaTu) || 0
  return {
    khoa: d.idSanPham, idSanPham: d.idSanPham, maSanPham: d.maSanPham, ten: d.ten,
    brand: d.thuongHieu || '', loaiSP: d.loaiSanPham, idLoaiSanPham: d.idLoaiSanPham,
    img: d.anh || ANH_MAC_DINH,
    giaTu, giaDen: Number(d.giaDen) || giaTu, gia: Number(d.giaGoc) || giaTu, nhieuGia: !!d.nhieuGia,
    sale: d.phanTramGiam || 0, saleToiDa: d.phanTramGiamToiDa || 0,
    km: d.tenChuongTrinh ? { tenChuongTrinh: d.tenChuongTrinh } : null,
    coTheMua: !!d.coTheMua, datTruoc: !!d.datTruoc, ngayDuKienCoHang: d.ngayDuKienCoHang || null,
    ban: d.daBan || 0, maus: d.maus || [], sizes: d.sizes || [],
    diem: d.diemDanhGia ?? null, soDanhGia: d.soDanhGia || 0,
  }
}

/**
 * "Đã xem gần đây" (UC-AD-59): thẻ còn bán của server → id → dữ liệu mới nhất cho locDaXem
 * (giá, ảnh, tên). Mẫu không còn bán thì server không trả → vắng trong Map → bị ẩn.
 */
export function conBanTuServer(ds) {
  return new Map((ds || []).map(d => [d.idSanPham, {
    ten: d.ten, thuongHieu: d.thuongHieu || '', imageUrl: d.anh || '', giaTu: Number(d.giaTu) || 0, giaDen: Number(d.giaDen) || Number(d.giaTu) || 0,
    coTheMua: d.coTheMua !== false,   // #180: nút thêm giỏ nhanh chỉ cho mẫu còn hàng
  }]))
}

/** Trang kết quả của server → { the, tong, trang }. Lỗi / rỗng → trang trống. */
export function trangTuServer(r) {
  return { the: (r?.noiDung || []).map(theTuServer), tong: Number(r?.tong) || 0, trang: Number(r?.trang) || 1 }
}

/**
 * Chỉ nhận kết quả của lần gọi mới nhất — khách đổi bộ lọc nhanh thì phản hồi cũ về sau không đè lên.
 * `const lay = moiNhat(); const kq = await lay(api())` → `kq.cu === true` khi đã có lần gọi mới hơn.
 */
export function moiNhat() {
  let dem = 0
  return () => {
    const so = ++dem
    return async p => {
      const v = await p
      return so === dem ? { cu: false, v } : { cu: true, v }
    }
  }
}

/** `@error` của ảnh sản phẩm: đường dẫn ảnh hỏng → ảnh mặc định (chỉ 1 lần, tránh lặp vô hạn nếu ảnh mặc định cũng lỗi). */
export function anhDuPhong(e) {
  if (e.target.dataset.duPhong) return
  e.target.dataset.duPhong = '1'
  e.target.src = ANH_MAC_DINH
}
