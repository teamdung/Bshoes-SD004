import { describe, it, expect } from 'vitest'
import { tienCocCod } from './cocCod'

const cs = { cocCodNguong: 8000000, cocCodTyLe: 20 }

describe('#190 cọc đơn COD', () => {
  it('trên 8 triệu cọc 20%, làm tròn lên 1.000đ', () => {
    expect(tienCocCod(8000000, cs)).toBe(0)
    expect(tienCocCod(8000001, cs)).toBe(1601000)
    expect(tienCocCod(9000000, cs)).toBe(1800000)
    expect(tienCocCod(10450000, cs)).toBe(2090000)
  })
  it('chưa tải được chính sách / tắt thì không cọc', () => {
    expect(tienCocCod(9000000, null)).toBe(0)
    expect(tienCocCod(9000000, { cocCodNguong: 8000000, cocCodTyLe: 0 })).toBe(0)
  })
})
