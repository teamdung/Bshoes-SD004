import { describe, it, expect } from 'vitest'
import { xuHuong, theKhuyenMai, oCamKet, slideTrangChu } from './trangChu'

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
