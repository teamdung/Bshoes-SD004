import { describe, it, expect } from 'vitest'
import { kiemTraAnhDanhGia, kichThuocThuNho, oSao, diemVN, phanTram } from './danhGia'

describe('đánh giá sản phẩm (UC-AD-44)', () => {
  it('ảnh: chỉ JPG / PNG / WebP, tối đa 10MB trước khi thu nhỏ', () => {
    expect(kiemTraAnhDanhGia({ type: 'image/jpeg', size: 3_000_000 })).toBe('')
    expect(kiemTraAnhDanhGia({ type: 'image/webp', size: 100 })).toBe('')
    expect(kiemTraAnhDanhGia({ type: 'image/gif', size: 100 })).toMatch(/JPG, PNG hoặc WebP/)
    expect(kiemTraAnhDanhGia({ type: 'image/svg+xml', size: 100 })).toMatch(/JPG/)
    expect(kiemTraAnhDanhGia({ type: 'image/png', size: 11 * 1024 * 1024 })).toMatch(/quá lớn/)
    expect(kiemTraAnhDanhGia(null)).toMatch(/Chưa chọn/)
  })
  it('thu nhỏ ảnh: cạnh dài ≤ 1280, giữ tỉ lệ, không phóng to', () => {
    expect(kichThuocThuNho(4000, 3000)).toEqual({ rong: 1280, cao: 960 })
    expect(kichThuocThuNho(1000, 3000)).toEqual({ rong: 427, cao: 1280 })
    expect(kichThuocThuNho(800, 600)).toEqual({ rong: 800, cao: 600 })
  })
  it('ô sao theo điểm trung bình (nửa sao)', () => {
    expect(oSao(4.5)).toEqual(['day', 'day', 'day', 'day', 'nua'])
    expect(oSao(3.2)).toEqual(['day', 'day', 'day', 'rong', 'rong'])
    expect(oSao(0)).toEqual(['rong', 'rong', 'rong', 'rong', 'rong'])
    expect(diemVN(4.5)).toBe('4,5')
    expect(phanTram(1, 4)).toBe(25)
    expect(phanTram(1, 0)).toBe(0)
  })
})
