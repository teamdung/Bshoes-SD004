// Tiện ích cho chương trình giảm giá theo sản phẩm (UC-AD-25).
import { boDau } from './diaChiHanhChinh'

const pad = (n) => String(n).padStart(2, '0')

/** ISO Instant từ server → giá trị ô <input type="datetime-local"> theo giờ máy. */
export function toLocalInput(iso) {
  if (!iso) return ''
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) return ''
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`
}

/** Giá trị ô datetime-local (giờ máy) → ISO Instant gửi server. */
export function fromLocalInput(v) {
  if (!v) return null
  const d = new Date(v)
  return Number.isNaN(d.getTime()) ? null : d.toISOString()
}

/** Nhãn mức giảm: "10%" (có trần) hoặc số tiền. `vnd` truyền vào để không phụ thuộc vòng. */
export function mucGiam(ct, vnd) {
  if (!ct) return ''
  if (Number(ct.loai) === 0) {
    return `${Number(ct.giaTri) || 0}%` + (Number(ct.giamToiDa) > 0 ? ` (tối đa ${vnd(ct.giamToiDa)})` : '')
  }
  return vnd(ct.giaTri)
}

/**
 * Áp giá khuyến mãi vào giỏ hàng của khách: kmTheoId = { [idSanPhamChiTiet]: {giaGoc, giaSauGiam, tenChuongTrinh} }.
 * Trả mỗi dòng kèm giaBan (giá sẽ tính) và tổng sau khuyến mãi. Server tính lại khi đặt.
 */
export function apGiaKhuyenMai(items, kmTheoId) {
  const dong = (items || []).map(i => {
    const km = kmTheoId?.[i.id]
    const giaBan = km && Number(km.giaSauGiam) < Number(i.gia) ? Number(km.giaSauGiam) : Number(i.gia) || 0
    return { ...i, giaBan, km: giaBan < (Number(i.gia) || 0) ? km : null }
  })
  const tong = dong.reduce((s, i) => s + i.giaBan * (Number(i.soLuong) || 0), 0)
  return { dong, tong }
}

// ---------------------------------------------------------------- #284 hộp "Gán sản phẩm"

/**
 * Nhóm biến thể (pos-products) theo sản phẩm cho hộp gán, lọc theo từ khóa không dấu: mọi từ phải có trong
 * mã SP / tên / hãng / SKU / màu / size. Từ khóa khớp phần sản phẩm (mã, tên, hãng) → lấy hết biến thể; khớp màu /
 * size / SKU → chỉ biến thể khớp. daGan: Set id biến thể đã có trong chương trình (hiện "Đã gán", không chọn được).
 */
export function nhomSanPham(rows, tuKhoa = '', daGan = new Set()) {
  const tu = boDau(tuKhoa).split(' ').filter(Boolean)
  const khop = (chu) => tu.every(t => chu.includes(t))
  const nhom = new Map()
  for (const r of rows || []) {
    const key = r.idSanPham ?? r.maSanPham ?? r.ten
    if (!nhom.has(key)) {
      nhom.set(key, { idSanPham: key, ma: r.maSanPham || '', ten: r.ten || '', thuongHieu: r.thuongHieu || '', anh: r.imageUrl || '', bienThes: [] })
    }
    nhom.get(key).bienThes.push({ id: r.id, sku: r.ma || '', mau: r.mau || '', size: r.size || '', ton: Number(r.ton) || 0,
      giaGoc: Number(r.giaGoc ?? r.gia) || 0, daGan: daGan.has(r.id), chuongTrinhKhac: r.chuongTrinh || '' })
  }
  const kq = []
  for (const g of nhom.values()) {
    const chuSp = boDau(`${g.ma} ${g.ten} ${g.thuongHieu}`)
    const bt = !tu.length ? g.bienThes : g.bienThes.filter(b => khop(`${chuSp} ${boDau(`${b.sku} ${b.mau} ${b.size}`)}`))
    if (bt.length) kq.push({ ...g, bienThes: bt })
  }
  return kq
}

/** Biến thể chọn được (chưa gán) của 1 nhóm / nhiều nhóm. */
export const chonDuoc = (nhoms) => [].concat(...[nhoms].flat().map(g => g.bienThes.filter(b => !b.daGan).map(b => b.id)))

/** Trạng thái ô tích của nhóm theo Set đã chọn: 'het' | 'mot-phan' | 'khong' (nhóm không còn gì chọn được → 'khong'). */
export function trangThaiNhom(nhom, chon) {
  const ids = chonDuoc(nhom)
  const n = ids.filter(id => chon.has(id)).length
  return !ids.length || n === 0 ? 'khong' : n === ids.length ? 'het' : 'mot-phan'
}
