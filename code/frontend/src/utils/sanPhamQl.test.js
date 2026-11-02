import { describe, it, expect } from 'vitest'
import { rollup, khoangGia } from './sanPhamQl'

describe('rollup / khoangGia (màn quản lý sản phẩm)', () => {
  it('dùng số tổng hợp của server khi có', () => {
    const p = { soBienThe: 3, giaTu: 100000, giaDen: 200000, tongTon: 9, dangBan: true, bienThe: [] }
    expect(rollup(p)).toEqual({ soBienThe: 3, giaTu: 100000, giaDen: 200000, tongTon: 9, dangBan: true })
    expect(khoangGia(p)).toMatch(/100\.000.*–.*200\.000/)
  })
  it('dữ liệu demo không có tổng hợp → tự tính từ biến thể', () => {
    const p = { bienThe: [{ gia: 300000, ton: 2, trangThai: 1 }, { gia: 300000, ton: 0, trangThai: 2 }] }
    expect(rollup(p)).toMatchObject({ soBienThe: 2, giaTu: 300000, giaDen: 300000, tongTon: 2 })
    expect(khoangGia(p)).not.toContain('–')
  })
  it('chưa có biến thể', () => {
    expect(khoangGia({ bienThe: [] })).toBe('Chưa có biến thể')
    expect(rollup(null).soBienThe).toBe(0)
  })
})
