import { describe, it, expect } from 'vitest'
import { xuHuong, theKhuyenMai, oCamKet, slideTrangChu, gomMau, demMau, sapXepMau } from './trangChu'

const bt = (id, idSanPham, gia, ban, extra = {}) => ({ id, idSanPham, ten: 'SP' + idSanPham, brand: 'Nike', gia, ban, sale: 0, img: `/a${id}.png`, ...extra })

describe('xuHuong', () => {
  it('một dòng / mẫu, xếp theo bán chạy, giá "từ" thấp nhất, đánh số từ 1', () => {
    const ds = [bt(1, 10, 500, 20), bt(2, 10, 400, 90), bt(3, 11, 300, 50), bt(4, 12, 200, 70)]
    const r = xuHuong(ds, 2)
    expect(r.map(x => x.khoa)).toEqual([10, 12])
    expect(r[0]).toMatchObject({ hang: 1, giaTu: 400 })
    expect(r[1].hang).toBe(2)
  })
  it('dùng giá sau giảm khi có khuyến mãi', () => {
    expect(xuHuong([bt(1, 10, 500, 5, { giaBan: 450, km: {} })])[0].giaTu).toBe(450)
  })
})

describe('theKhuyenMai', () => {
  it('ưu tiên mẫu giảm sâu nhất, bù bằng mẫu bán chạy', () => {
    const ds = [bt(1, 10, 500, 5, { sale: 10 }), bt(2, 11, 500, 99), bt(3, 12, 500, 1, { sale: 30 }), bt(4, 13, 500, 50)]
    expect(theKhuyenMai(ds, 3).map(x => x.khoa)).toEqual([12, 10, 11])
  })
  it('danh sách rỗng → rỗng', () => { expect(theKhuyenMai([], 3)).toEqual([]) })
})

describe('oCamKet', () => {
  it('lấy số ngày đổi trả / tháng bảo hành từ chính sách, có mặc định', () => {
    expect(oCamKet({ hanTraHangNgay: 7, baoHanhMacDinhThang: 6 }).map(o => o.so)).toEqual(['07', '06', '100'])
    expect(oCamKet(null).map(o => o.so)).toEqual(['30', '12', '100'])
  })
})

describe('slideTrangChu', () => {
  const dm = [{ id: 1, name: 'Sneaker', img: '/s.png' }, { id: 2, name: 'Running', img: '/r.png' }, { id: 3, name: 'Boot', img: '/b.png' }]
  const soMau = id => ({ 1: 3, 2: 9, 3: 0 })[id]
  it('có flash sale: slide đầu là flash, kèm 2 danh mục nhiều mẫu nhất và slide cam kết', () => {
    const s = slideTrangChu({ flash: { ten: 'Hè', phanTramToiDa: 40 }, danhMuc: dm, soMau, cs: { hanTraHangNgay: 30 } })
    expect(s.map(x => x.ma)).toEqual(['flash', 'dm-2', 'dm-1', 'cam-ket'])
    expect(s[0].nhanManh).toBe('40%')
    expect(s[1].den).toEqual({ danhMuc: 2 })
  })
  it('không flash: slide chính hãng; có hàng đặt trước thì thêm slide đặt trước với tỷ lệ cọc', () => {
    const s = slideTrangChu({ flash: null, danhMuc: [], datTruoc: [{ img: '/p.png' }], cs: { tyLeCocPhanTram: 20 } })
    expect(s.map(x => x.ma)).toEqual(['chinh-hang', 'dat-truoc', 'cam-ket'])
    expect(s[1]).toMatchObject({ nhanManh: '20%', img: '/p.png', den: { hash: 'dat-truoc' } })
  })
})

describe('gomMau — mỗi mẫu một thẻ (UC-AD-76)', () => {
  const v = (id, idSanPham, extra) => ({ id, idSanPham, ten: 'SP' + idSanPham, gia: 1000, ban: 1, sale: 0, ton: 5, trangThai: 1, ...extra })
  const ds = [
    v(1, 10, { mau: 'Đen', size: 42, gia: 1200, ban: 9 }), v(2, 10, { mau: 'Đen', size: 40, gia: 900 }), v(3, 10, { mau: 'Trắng', size: 41, gia: 900 }),
    v(4, 20, { mau: 'Xanh', size: 39, ton: 0, trangThai: 3, ngayDuKienCoHang: '2026-12-10' }), v(5, 20, { mau: 'Xanh', size: 40, ton: 0, trangThai: 3, ngayDuKienCoHang: '2026-12-01' }),
    v(6, 30, { mau: 'Đỏ', size: 40, ton: 0, trangThai: 2 }),
  ]
  it('gom theo sản phẩm: giá "Từ", màu / size đủ, giữ thứ tự', () => {
    const g = gomMau(ds)
    expect(g.map(x => x.khoa)).toEqual([10, 20, 30])
    expect(g[0]).toMatchObject({ giaTu: 900, nhieuGia: true, maus: ['Đen', 'Trắng'], sizes: [40, 41, 42], ban: 9, coTheMua: true, datTruoc: false, soBienThe: 3 })
  })
  it('mẫu chỉ nhận đặt trước / hết hàng', () => {
    const g = gomMau(ds)
    expect(g[1]).toMatchObject({ coTheMua: false, datTruoc: true, ngayDuKienCoHang: '2026-12-01', nhieuGia: false })
    expect(g[2]).toMatchObject({ coTheMua: false })
  })
  it('lọc theo biến thể: mẫu hiện khi có biến thể khớp, giá tính trên biến thể khớp, màu / size vẫn đủ', () => {
    const g = gomMau(ds.filter(x => x.size === 42), ds)
    expect(g).toHaveLength(1)
    expect(g[0]).toMatchObject({ khoa: 10, giaTu: 1200, nhieuGia: false, sizes: [40, 41, 42], soBienThe: 1 })
  })
  it('giảm giá: ưu tiên biến thể mua được, % giảm lớn nhất', () => {
    const g = gomMau([v(1, 10, { giaBan: 800, km: {}, sale: 20 }), v(2, 10, { sale: 50, ton: 0, trangThai: 2 })])
    expect(g[0]).toMatchObject({ giaTu: 800, saleToiDa: 20 })
  })
  it('đếm số mẫu của danh mục', () => {
    expect(demMau([v(1, 10, { idLoaiSanPham: 1 }), v(2, 10, { idLoaiSanPham: 1 }), v(3, 11, { idLoaiSanPham: 1 }), v(4, 12, { idLoaiSanPham: 2 })], 1)).toBe(2)
  })
})

describe('sapXepMau — đang bán trước, đặt trước sau (UC-AD-77)', () => {
  const m = (khoa, giaTu, ban, nhom) => ({ khoa, giaTu, ban, coTheMua: nhom === 'ban', datTruoc: nhom === 'dat' })
  const ds = [m('A', 500, 99, 'dat'), m('B', 300, 10, 'ban'), m('C', 100, 50, 'het'), m('D', 900, 80, 'ban'), m('E', 200, 5, 'dat')]
  it('mặc định bán chạy: đang bán → đặt trước → hết hàng', () => {
    expect(sapXepMau(ds).map(x => x.khoa)).toEqual(['D', 'B', 'A', 'E', 'C'])
  })
  it('giá tăng / giảm dần vẫn giữ đang bán đứng trước', () => {
    expect(sapXepMau(ds, 'asc').map(x => x.khoa)).toEqual(['B', 'D', 'E', 'A', 'C'])
    expect(sapXepMau(ds, 'desc').map(x => x.khoa)).toEqual(['D', 'B', 'A', 'E', 'C'])
  })
  it('không đổi mảng gốc', () => {
    const ban = ds.map(x => x.khoa); sapXepMau(ds, 'asc'); expect(ds.map(x => x.khoa)).toEqual(ban)
  })
})
