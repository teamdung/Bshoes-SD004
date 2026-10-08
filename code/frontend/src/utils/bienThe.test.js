import { describe, it, expect } from 'vitest'
import { trangThaiSo, nhanTrangThai, conBayBan, ngayVN, ngayInput, choPhepDatTruoc, choPhepMua } from './bienThe'

describe('trạng thái biến thể (CSDL mới 0–3)', () => {
  it('nhận mã số 0–3', () => {
    expect(trangThaiSo(0)).toBe(0)
    expect(trangThaiSo(2)).toBe(2)
    expect(trangThaiSo('3')).toBe(3)
  })

  it('vẫn hiểu boolean của dữ liệu cũ / mock', () => {
    expect(trangThaiSo(true)).toBe(1)
    expect(trangThaiSo(false)).toBe(0)
    expect(trangThaiSo(undefined)).toBe(1)
  })

  it('đặt nhãn đúng', () => {
    expect(nhanTrangThai(0)).toBe('Ngừng bán')
    expect(nhanTrangThai(1)).toBe('Đang bán')
    expect(nhanTrangThai(2)).toBe('Hết hàng')
    expect(nhanTrangThai(3)).toBe('Đặt trước')
  })

  it('chỉ Ngừng bán là không còn bày bán', () => {
    expect(conBayBan(0)).toBe(false)
    expect([1, 2, 3].every(conBayBan)).toBe(true)
  })
})

describe('điều kiện đặt trước / mua (UC-SP-06)', () => {
  it('Đặt trước (3) luôn cho đặt trước, không cho mua', () => {
    expect(choPhepDatTruoc({ trangThai: 3, ton: 5 })).toBe(true)
    expect(choPhepMua({ trangThai: 3, ton: 5 })).toBe(false)
  })

  it('hết tồn thì cho đặt trước', () => {
    expect(choPhepDatTruoc({ trangThai: 2, ton: 0 })).toBe(true)
    expect(choPhepDatTruoc({ trangThai: 1, ton: 0 })).toBe(true)
  })

  it('còn hàng đang bán thì mua, không đặt trước', () => {
    expect(choPhepDatTruoc({ trangThai: 1, ton: 4 })).toBe(false)
    expect(choPhepMua({ trangThai: 1, ton: 4 })).toBe(true)
  })

  it('ngừng bán thì không mua, không đặt trước', () => {
    expect(choPhepDatTruoc({ trangThai: 0, ton: 0 })).toBe(false)
    expect(choPhepMua({ trangThai: 0, ton: 4 })).toBe(false)
  })
})

describe('định dạng ngày dự kiến', () => {
  it('đổi sang dd/mm/yyyy', () => {
    expect(ngayVN('2026-11-05')).toBe('05/11/2026')
    expect(ngayVN('2026-11-05T00:00:00')).toBe('05/11/2026')
    expect(ngayVN(null)).toBe('')
  })

  it('đổi sang giá trị input date', () => {
    expect(ngayInput('2026-11-05T00:00:00')).toBe('2026-11-05')
    expect(ngayInput('')).toBe('')
  })
})
