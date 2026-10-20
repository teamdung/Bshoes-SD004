import { describe, it, expect } from 'vitest'
import { trangThaiSo, nhanTrangThai, conBayBan, ngayVN, ngayInput, choPhepDatTruoc, choPhepMua, muaDuocTheo, chonDuocTheo } from './bienThe'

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

describe('đánh dấu ô màu / size (UC-SP-04)', () => {
  const ds = [
    { mau: 'Đen', size: '40', ton: 3, trangThai: 1 },
    { mau: 'Đen', size: '42', ton: 0, trangThai: 2 },
    { mau: 'Trắng', size: '42', ton: 5, trangThai: 1 },
    { mau: 'Đỏ', size: '40', ton: 9, trangThai: 0 },
  ]

  it('xét theo màu đang chọn', () => {
    expect(muaDuocTheo(ds, { mau: 'Đen', size: '40' })).toBe(true)
    expect(muaDuocTheo(ds, { mau: 'Đen', size: '42' })).toBe(false)
    expect(muaDuocTheo(ds, { mau: 'Trắng', size: '42' })).toBe(true)
  })

  it('ngừng bán bị đánh dấu dù còn tồn', () => {
    expect(muaDuocTheo(ds, { mau: 'Đỏ' })).toBe(false)
  })

  it('một chiều thì xét mọi biến thể của chiều đó', () => {
    expect(muaDuocTheo(ds, { size: '42' })).toBe(true)
    expect(muaDuocTheo([], { mau: 'Đen' })).toBe(false)
  })
})

describe('ô chọn được cho hàng đặt trước (UC-AD-33)', () => {
  const ds = [
    { mau: 'Đen', size: '40', ton: 0, trangThai: 3 },   // chỉ đặt trước
    { mau: 'Đen', size: '41', ton: 4, trangThai: 3 },   // chỉ đặt trước dù có tồn
    { mau: 'Đỏ', size: '40', ton: 9, trangThai: 0 },   // ngừng bán
  ]

  it('size chỉ nhận đặt trước vẫn chọn được, dù không mua thẳng được', () => {
    expect(chonDuocTheo(ds, { mau: 'Đen', size: '40' })).toBe(true)
    expect(chonDuocTheo(ds, { mau: 'Đen', size: '41' })).toBe(true)
    expect(muaDuocTheo(ds, { mau: 'Đen', size: '41' })).toBe(false)
  })

  it('ngừng bán thì không chọn được', () => {
    expect(chonDuocTheo(ds, { mau: 'Đỏ' })).toBe(false)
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
