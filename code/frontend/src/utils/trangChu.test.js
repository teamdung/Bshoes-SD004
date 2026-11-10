import { describe, it, expect } from 'vitest'
import { oCamKet, slideTrangChu } from './trangChu'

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

