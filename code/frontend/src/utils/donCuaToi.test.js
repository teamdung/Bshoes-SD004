import { describe, it, expect, beforeEach } from 'vitest'
import { danhSachMaDon, nhoMaDon, tachMaDon } from './donCuaToi'

describe('donCuaToi — mã đơn nhớ trên máy', () => {
  beforeEach(() => localStorage.clear())

  it('nhớ mã mới nhất lên đầu, không trùng, chuẩn hóa chữ hoa', () => {
    nhoMaDon('hd7')
    nhoMaDon('HD9')
    nhoMaDon('HD7')
    expect(danhSachMaDon()).toEqual(['HD7', 'HD9'])
  })

  it('bỏ qua mã rỗng', () => {
    nhoMaDon('  ')
    expect(danhSachMaDon()).toEqual([])
  })

  it('dữ liệu hỏng trong localStorage không làm lỗi', () => {
    localStorage.setItem('bshoes_ma_don', '{hỏng')
    expect(danhSachMaDon()).toEqual([])
  })

  it('tách nhiều mã từ ô nhập', () => {
    expect(tachMaDon('HD7, hd9  HD7;HD10')).toEqual(['HD7', 'HD9', 'HD10'])
    expect(tachMaDon('')).toEqual([])
  })
})
