import { describe, it, expect } from 'vitest'
import { tuServer, lenServer, cachDongBo } from './gioServer'

describe('giỏ hàng trên server (UC-AD-57)', () => {
  it('dòng server → dòng giỏ trên máy', () => {
    expect(tuServer({ id: 5, idSanPham: 2, maSanPham: 'SP002', ten: 'Nike Dunk', mauSize: 'Đen / 40', img: '/a.png', gia: '3190000.00', ton: 15, trangThai: 1, soLuong: 2 }))
      .toEqual({ id: 5, ten: 'Nike Dunk', gia: 3190000, img: '/a.png', mauSize: 'Đen / 40', ton: 15, trangThai: 1, soLuong: 2, idSanPham: 2, maSanPham: 'SP002' })
    expect(tuServer({ id: 1, gia: null, soLuong: 1 }).img).toMatch(/img_shoe_10001/)
  })
  it('gửi lên server chỉ id + số lượng, bỏ dòng số lượng 0', () => {
    expect(lenServer([{ id: 1, soLuong: 2, ten: 'x' }, { id: 2, soLuong: 0 }])).toEqual([{ idSanPhamChiTiet: 1, soLuong: 2 }])
  })
  it('giỏ trên máy của chính khách → đọc; của khách vãng lai / người khác → gộp', () => {
    expect(cachDongBo('7', 7)).toBe('doc')
    expect(cachDongBo(null, 7)).toBe('gop')
    expect(cachDongBo('8', 7)).toBe('gop')
  })
})
