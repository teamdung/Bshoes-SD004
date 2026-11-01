// Đối chiếu giỏ (localStorage) với tồn / giá hiện tại trên server (UC-AD-43).
// Kết quả server: [{ id, ton, gia, giaBan, muaDuoc, lyDo, datTruocDuoc, ten, mau, size, idSanPham, maSanPham }]

const so = n => Math.round(Number(n) || 0).toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.')

export const NHAN_LY_DO = {
  HET_HANG: 'Hết hàng',
  NGUNG_BAN: 'Ngừng bán',
  DAT_TRUOC: 'Chỉ nhận đặt trước',
}

/**
 * @returns {{
 *   tinhTrang: Object<number, {muaDuoc:boolean, lyDo:string|null, nhan:string, datTruocDuoc:boolean, idSanPham, maSanPham, ten}>,
 *   capNhat: Array<{id:number, ton?:number, gia?:number, soLuong?:number}>,
 *   thongBao: string[],
 *   soDongKhongMua: number,
 * }}
 */
export function doiChieu(items, ketQua) {
  const theoId = new Map((ketQua || []).map(k => [k.id, k]))
  const tinhTrang = {}
  const capNhat = []
  const thongBao = []
  let soDongKhongMua = 0
  for (const i of items || []) {
    const k = theoId.get(i.id)
    const ten = [i.ten, i.mauSize].filter(Boolean).join(' – ')
    if (!k) continue                     // server chưa trả (lỗi mạng): giữ nguyên dòng
    const patch = { id: i.id }
    let doi = false
    if (k.ton != null && k.ton !== i.ton) { patch.ton = k.ton; doi = true }
    if (k.gia != null && Number(k.gia) !== Number(i.gia)) {
      patch.gia = Number(k.gia); doi = true
      thongBao.push(`Giá ${ten} đã đổi từ ${so(i.gia)} ₫ thành ${so(k.gia)} ₫.`)
    }
    if (k.muaDuoc && k.ton != null && i.soLuong > k.ton) {
      patch.soLuong = k.ton; doi = true
      thongBao.push(`${ten} chỉ còn ${k.ton} sản phẩm — đã giảm số lượng trong giỏ.`)
    }
    if (!k.muaDuoc) {
      soDongKhongMua++
      thongBao.push(`${ten}: ${NHAN_LY_DO[k.lyDo] || 'Không mua được'}.`)
    }
    if (doi) capNhat.push(patch)
    tinhTrang[i.id] = {
      muaDuoc: !!k.muaDuoc, lyDo: k.lyDo || null, nhan: k.muaDuoc ? '' : (NHAN_LY_DO[k.lyDo] || 'Không mua được'),
      datTruocDuoc: !!k.datTruocDuoc, idSanPham: k.idSanPham, maSanPham: k.maSanPham, ten: k.ten,
    }
  }
  return { tinhTrang, capNhat, thongBao, soDongKhongMua }
}
