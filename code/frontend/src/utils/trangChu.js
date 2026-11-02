// Dữ liệu cho trang chủ kiểu trang chiến dịch (UC-AD-72): xu hướng mua sắm, thẻ khuyến mãi,
// các slide banner trượt, ô cam kết — đều suy ra từ dữ liệu thật đã tải (sản phẩm, chính sách, flash sale).
import { giaHienThi } from './catalog'
import { choPhepMua, choPhepDatTruoc } from './bienThe'

const khoaSp = p => p.idSanPham ?? p.id

/** Gom biến thể theo sản phẩm: giữ biến thể đại diện + giá thấp nhất + % giảm lớn nhất. */
function gomTheoSanPham(ds) {
  const m = new Map()
  for (const p of ds || []) {
    const k = khoaSp(p)
    const gia = giaHienThi(p)
    const cu = m.get(k)
    if (!cu) { m.set(k, { p, giaTu: gia, sale: p.sale || 0, ban: p.ban || 0 }); continue }
    cu.giaTu = Math.min(cu.giaTu, gia)
    cu.ban = Math.max(cu.ban, p.ban || 0)
    if ((p.sale || 0) > cu.sale) { cu.sale = p.sale; cu.p = p }
  }
  return [...m.values()]
}

/** Top `n` sản phẩm bán chạy (một dòng / mẫu) cho cột "Xu hướng mua sắm". */
export function xuHuong(ds, n = 8) {
  return gomTheoSanPham(ds).sort((a, b) => b.ban - a.ban).slice(0, n)
    .map((g, i) => ({ hang: i + 1, khoa: khoaSp(g.p), ten: g.p.ten, brand: g.p.brand, giaTu: g.giaTu, sale: g.sale, p: g.p }))
}

/** `n` thẻ khuyến mãi: ưu tiên mẫu đang giảm sâu nhất, thiếu thì bù bằng mẫu bán chạy. */
export function theKhuyenMai(ds, n = 3) {
  const nhom = gomTheoSanPham(ds)
  const giam = nhom.filter(g => g.sale > 0).sort((a, b) => b.sale - a.sale)
  const bu = nhom.filter(g => !(g.sale > 0)).sort((a, b) => b.ban - a.ban)
  return [...giam, ...bu].slice(0, n)
    .map(g => ({ khoa: khoaSp(g.p), ten: g.p.ten, img: g.p.img, giaTu: g.giaTu, sale: g.sale, p: g.p }))
}

/** 3 ô cam kết trên header — số lấy từ chính sách (UC-AD-48), thiếu thì dùng mặc định cửa hàng. */
export function oCamKet(cs) {
  return [
    { so: String(cs?.hanTraHangNgay || 30).padStart(2, '0'), don: 'NGÀY', nhan: 'đổi trả dễ dàng' },
    { so: String(cs?.baoHanhMacDinhThang || 12).padStart(2, '0'), don: 'THÁNG', nhan: 'bảo hành' },
    { so: '100', don: '%', nhan: 'chính hãng' },
  ]
}

/**
 * Slide banner trượt. `datTruoc`: vài thẻ hàng đặt trước (lấy ảnh), `soDatTruoc`: tổng số mẫu sắp về. Mỗi slide: { ma, mau, nhan, dong1, dong2, nhanManh, moTa, nut, den, img, tab: { ten, phu } }
 * `den`: { hash } cuộn trong trang, { danhMuc } lọc danh mục, { path } sang trang khác.
 */
export function slideTrangChu({ flash, danhMuc = [], soMau = () => 0, anhDanhMuc = () => null, datTruoc = [], soDatTruoc = datTruoc.length, cs, camKet = '', anhMacDinh }) {
  const s = []
  s.push(flash
    ? { ma: 'flash', mau: 'sapphire', nhan: `FLASH SALE · ${flash.ten}`, dong1: 'Giày chính hãng', dong2: 'giảm đến', nhanManh: `${flash.phanTramToiDa}%`,
        moTa: camKet, nut: 'Săn sale ngay', den: { hash: 'flash-sale' }, img: anhMacDinh, tab: { ten: 'Flash sale', phu: `Giảm đến ${flash.phanTramToiDa}%` } }
    : { ma: 'chinh-hang', mau: 'sapphire', nhan: 'HÀNG CHÍNH HÃNG', dong1: 'Giày chính hãng', dong2: 'giá tốt', nhanManh: 'mỗi ngày',
        moTa: camKet, nut: 'Mua ngay', den: { hash: 'products' }, img: anhMacDinh, tab: { ten: 'Chính hãng', phu: 'Giá tốt mỗi ngày' } })
  const top = [...danhMuc].map(c => ({ c, n: soMau(c.id) })).filter(x => x.n > 0).sort((a, b) => b.n - a.n).slice(0, 2)
  top.forEach(({ c, n }, i) => s.push({
    ma: `dm-${c.id}`, mau: i ? 'troi' : 'vang', nhan: 'BỘ SƯU TẬP', dong1: c.name, dong2: 'êm chân,', nhanManh: 'bền dáng',
    moTa: `${n} mẫu đang bán tại BShoes`, nut: 'Xem bộ sưu tập', den: { danhMuc: c.id }, img: anhDanhMuc(c.id) || c.img,
    tab: { ten: c.name, phu: `${n} mẫu` },
  }))
  if (soDatTruoc > 0) {
    s.push({ ma: 'dat-truoc', mau: 'dem', nhan: 'SẮP RA MẮT', dong1: 'Đặt trước mẫu mới', dong2: 'chỉ cọc', nhanManh: `${cs?.tyLeCocPhanTram || 15}%`,
      moTa: `${soDatTruoc} mẫu sắp về — giữ hàng trước khi mở bán`, nut: 'Đặt trước', den: { hash: 'dat-truoc' }, img: datTruoc[0]?.img || anhMacDinh,
      tab: { ten: 'Đặt trước', phu: `Cọc ${cs?.tyLeCocPhanTram || 15}%` } })
  }
  const ngay = cs?.hanTraHangNgay || 30, thang = cs?.baoHanhMacDinhThang || 12
  s.push({ ma: 'cam-ket', mau: 'dem', nhan: 'CAM KẾT BSHOES', dong1: `Đổi trả ${ngay} ngày`, dong2: 'bảo hành', nhanManh: `${thang} tháng`,
    moTa: 'Hàng chính hãng, hoàn tiền nếu phát hiện hàng giả', nut: 'Xem chính sách', den: { path: '/chinh-sach/doi-tra' }, img: anhMacDinh,
    tab: { ten: 'Cam kết', phu: `Đổi trả ${ngay} ngày` } })
  return s
}

const khongTrung = ds => [...new Set(ds.filter(x => x != null && x !== ''))]
const soTruoc = (a, b) => (Number(a) - Number(b)) || String(a).localeCompare(String(b), 'vi')

/**
 * Lưới sản phẩm cửa hàng: mỗi mẫu một thẻ (UC-AD-76) thay vì mỗi biến thể (màu × size).
 * `khop`: biến thể đã qua bộ lọc — quyết định mẫu nào hiện, giá "Từ" và % giảm.
 * `tatCa`: mọi biến thể — để thẻ liệt kê đủ màu / size của mẫu. Thứ tự theo lần xuất hiện đầu trong `khop`.
 * Giá / giảm giá ưu tiên biến thể mua được; mẫu không còn biến thể nào mua được thì xét tất cả.
 */
export function gomMau(khop, tatCa = khop) {
  const theo = ds => ds.reduce((m, v) => { const k = khoaSp(v); (m.get(k) || m.set(k, []).get(k)).push(v); return m }, new Map())
  const moiBienThe = theo(tatCa || [])
  return [...theo(khop || [])].map(([k, ds]) => {
    const muaDuoc = ds.filter(choPhepMua)
    const xet = muaDuoc.length ? muaDuoc : ds
    const re = xet.reduce((a, b) => (giaHienThi(b) < giaHienThi(a) ? b : a))
    const du = moiBienThe.get(k) || ds
    return {
      ...re, khoa: k, idSanPham: k,
      giaTu: giaHienThi(re),
      nhieuGia: new Set(xet.map(giaHienThi)).size > 1,
      saleToiDa: Math.max(0, ...xet.map(v => v.sale || 0)),
      ban: Math.max(0, ...ds.map(v => v.ban || 0)),
      coTheMua: muaDuoc.length > 0,
      datTruoc: !muaDuoc.length && ds.some(choPhepDatTruoc),
      ngayDuKienCoHang: ds.map(v => v.ngayDuKienCoHang).filter(Boolean).sort()[0] || null,
      maus: khongTrung(du.map(v => v.mau)),
      sizes: khongTrung(du.map(v => v.size)).sort(soTruoc),
      soBienThe: ds.length,
    }
  })
}

/** Số mẫu (không phải số biến thể) của một danh mục. */
export function demMau(ds, idLoai) {
  return new Set((ds || []).filter(p => p.idLoaiSanPham === idLoai).map(khoaSp)).size
}

/** Nhóm hiển thị: 0 = đang bán, 1 = đặt trước (sắp bán), 2 = hết hàng. */
export const nhomBan = m => (m.coTheMua ? 0 : m.datTruoc ? 1 : 2)

/**
 * Sắp xếp thẻ mẫu (UC-AD-77): mẫu đang bán luôn đứng trước, rồi mẫu đặt trước, cuối cùng hết hàng;
 * trong từng nhóm theo lựa chọn của khách — 'asc' / 'desc' theo giá "Từ", mặc định bán chạy.
 */
export function sapXepMau(ds, kieu = 'hot') {
  const tieuChi = kieu === 'asc' ? (x, y) => x.giaTu - y.giaTu
    : kieu === 'desc' ? (x, y) => y.giaTu - x.giaTu
      : (x, y) => y.ban - x.ban
  return [...ds].sort((x, y) => nhomBan(x) - nhomBan(y) || tieuChi(x, y))
}
