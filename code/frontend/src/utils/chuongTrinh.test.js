import { describe, it, expect } from 'vitest'
import { toLocalInput, fromLocalInput, mucGiam, apGiaKhuyenMai } from './chuongTrinh'

const vnd = (v) => `${Number(v).toLocaleString('vi-VN')} ₫`

describe('chuongTrinh utils (UC-AD-25)', () => {
  it('datetime-local đi về ISO và quay lại không lệch', () => {
    const local = '2026-10-01T08:30'
    expect(toLocalInput(fromLocalInput(local))).toBe(local)
    expect(toLocalInput('')).toBe('')
    expect(fromLocalInput('')).toBeNull()
  })

  it('nhãn mức giảm', () => {
    expect(mucGiam({ loai: 0, giaTri: 10, giamToiDa: 500000 }, vnd)).toContain('10%')
    expect(mucGiam({ loai: 0, giaTri: 10, giamToiDa: 500000 }, vnd)).toContain('tối đa')
    expect(mucGiam({ loai: 1, giaTri: 300000 }, vnd)).toBe(vnd(300000))
  })

  it('giỏ hàng dùng giá sau giảm cho biến thể có chương trình', () => {
    const items = [{ id: 5, gia: 3190000, soLuong: 2 }, { id: 9, gia: 1000000, soLuong: 1 }]
    const { dong, tong } = apGiaKhuyenMai(items, { 5: { giaGoc: 3190000, giaSauGiam: 2871000, tenChuongTrinh: 'Giảm 10%' } })
    expect(dong[0].giaBan).toBe(2871000)
    expect(dong[0].km.tenChuongTrinh).toBe('Giảm 10%')
    expect(dong[1].giaBan).toBe(1000000)
    expect(dong[1].km).toBeNull()
    expect(tong).toBe(2871000 * 2 + 1000000)
  })

  it('không có dữ liệu khuyến mãi thì giữ giá thường', () => {
    expect(apGiaKhuyenMai([{ id: 1, gia: 500, soLuong: 3 }], null).tong).toBe(1500)
  })
})
