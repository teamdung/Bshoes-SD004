import { describe, it, expect } from 'vitest'
import { ngayInput, ngayHienThi, loiPhieu } from './phieuGiamGia'

const ok = { ten: 'Giảm 10%', loai: 0, giaTri: 10, soLuong: 5, batDau: '2026-01-01', ketThuc: '2026-12-31' }

describe('phieuGiamGia — ngày', () => {
  it('Instant từ API → yyyy-MM-dd cho ô date và dd/MM/yyyy cho bảng', () => {
    expect(ngayInput('2026-01-01T00:00:00Z')).toBe('2026-01-01')
    expect(ngayInput('2026-12-31')).toBe('2026-12-31')
    expect(ngayInput(null)).toBe('')
    expect(ngayHienThi('2026-12-31T00:00:00Z')).toBe('31/12/2026')
  })
})

describe('phieuGiamGia — kiểm tra form', () => {
  it('form hợp lệ → không lỗi', () => expect(loiPhieu(ok)).toBe(''))
  it('ngày kết thúc không sau ngày bắt đầu → chặn', () => {
    expect(loiPhieu({ ...ok, batDau: '2026-12-31', ketThuc: '2026-01-01' })).toMatch('kết thúc')
    expect(loiPhieu({ ...ok, ketThuc: '2026-01-01' })).toMatch('kết thúc')
  })
  it('thiếu ngày / tên, giá trị 0, phần trăm > 100 → chặn', () => {
    expect(loiPhieu({ ...ok, batDau: '' })).toMatch('ngày')
    expect(loiPhieu({ ...ok, ten: '  ' })).toMatch('tên')
    expect(loiPhieu({ ...ok, giaTri: 0 })).toMatch('lớn hơn 0')
    expect(loiPhieu({ ...ok, giaTri: 120 })).toMatch('100%')
    expect(loiPhieu({ ...ok, loai: 1, giaTri: 120000 })).toBe('')
  })
})
