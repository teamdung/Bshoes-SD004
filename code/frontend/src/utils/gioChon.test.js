import { describe, it, expect } from 'vitest'
import { docChon, ghiChon, gonChon, trangThaiChonHet, CHON_KEY } from './gioChon'

const kho = () => { const m = new Map(); return { getItem: k => m.get(k) ?? null, setItem: (k, v) => m.set(k, v) } }

describe('#176 chọn dòng giỏ hàng', () => {
  it('ghi / đọc lại, bỏ trùng; dữ liệu hỏng → rỗng', () => {
    const s = kho()
    expect(docChon(s)).toEqual([])
    ghiChon([3, 5, 3], s)
    expect(docChon(s)).toEqual([3, 5])
    s.setItem(CHON_KEY, '{hỏng')
    expect(docChon(s)).toEqual([])
    s.setItem(CHON_KEY, '{"a":1}')
    expect(docChon(s)).toEqual([])
  })
  it('gọn theo giỏ hiện tại', () => {
    expect(gonChon([1, 2, 9], [{ id: 1 }, { id: 2 }, { id: 3 }])).toEqual([1, 2])
  })
  it('trạng thái ô Chọn tất cả', () => {
    expect(trangThaiChonHet([1, 2], [])).toBe('khong')
    expect(trangThaiChonHet([1, 2], [2])).toBe('mot-phan')
    expect(trangThaiChonHet([1, 2], [1, 2, 7])).toBe('het')
    expect(trangThaiChonHet([], [1])).toBe('khong')
  })
})
