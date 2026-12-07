import { describe, it, expect } from 'vitest'
import { bienTheMuaDuoc, themThangDuoc, timBienThe, doiMau } from './themNhanh'

const bt = [
  { id: 1, mau: 'Đen', size: '40', ton: 5, trangThai: 1 },
  { id: 2, mau: 'Đen', size: '41', ton: 0, trangThai: 2 },
  { id: 3, mau: 'Trắng', size: '41', ton: 3, trangThai: 1 },
  { id: 4, mau: 'Trắng', size: '42', ton: 9, trangThai: 0 },
  { id: 5, mau: 'Đỏ', size: '40', ton: 0, trangThai: 3 },
]

describe('#178 thêm giỏ nhanh', () => {
  it('chỉ biến thể còn hàng, đang bán', () => {
    expect(bienTheMuaDuoc(bt).map(b => b.id)).toEqual([1, 3])
  })
  it('thêm thẳng khi chỉ 1 biến thể mua được', () => {
    expect(themThangDuoc(bt)).toBeNull()
    expect(themThangDuoc([bt[0], bt[1]]).id).toBe(1)
    expect(themThangDuoc([bt[1]])).toBeNull()
  })
  it('tìm theo màu + size', () => {
    expect(timBienThe(bt, 'Đen', '40').id).toBe(1)
    expect(timBienThe(bt, 'Đen', '41')).toBeNull()
    expect(timBienThe(bt, 'Trắng', null).id).toBe(3)
  })
  it('đổi màu giữ size nếu còn, không thì size mua được đầu tiên', () => {
    expect(doiMau(bt, 'Trắng', '41')).toEqual({ mau: 'Trắng', size: '41' })
    expect(doiMau(bt, 'Trắng', '40')).toEqual({ mau: 'Trắng', size: '41' })
    expect(doiMau(bt, 'Đỏ', '40')).toEqual({ mau: 'Đỏ', size: null })
  })
})
