import { describe, it, expect } from 'vitest'
import { loiDatTruoc } from './bienTheQl'

describe('#275 validate hàng Đặt trước (form sửa biến thể)', () => {
  const HN = '2026-12-10'
  const ban = { trangThai: 1, ngayDuKienRaMat: '' }
  it('chuyển sang Đặt trước: bắt buộc ngày ra mắt sau hôm nay', () => {
    expect(loiDatTruoc({ trangThai: 3, ngayDuKienRaMat: '' }, ban, HN)).toMatch(/phải có ngày dự kiến ra mắt/)
    expect(loiDatTruoc({ trangThai: 3, ngayDuKienRaMat: '2026-12-10' }, ban, HN)).toMatch(/sau hôm nay \(10\/12\/2026\)/)
    expect(loiDatTruoc({ trangThai: 3, ngayDuKienRaMat: '2026-11-30' }, ban, HN)).toMatch(/sau hôm nay/)
    expect(loiDatTruoc({ trangThai: 3, ngayDuKienRaMat: '2026-12-11' }, ban, HN)).toBe('')
  })
  it('Đặt trước cũ đã quá ngày: sửa giá / tồn (không đổi ngày) thì không chặn; đổi ngày về quá khứ thì chặn', () => {
    const cu = { trangThai: 3, ngayDuKienRaMat: '2026-11-25' }
    expect(loiDatTruoc({ ...cu, gia: 1 }, cu, HN)).toBe('')
    expect(loiDatTruoc({ ...cu, ngayDuKienRaMat: '2026-12-01' }, cu, HN)).toMatch(/sau hôm nay/)
  })
  it('ngày có hàng trước ngày ra mắt → lỗi; hàng thường không bắt buộc ngày', () => {
    expect(loiDatTruoc({ trangThai: 1, ngayDuKienRaMat: '2026-12-20', ngayDuKienCoHang: '2026-12-15' }, ban, HN)).toMatch(/có hàng không được trước/)
    expect(loiDatTruoc({ trangThai: 1, ngayDuKienRaMat: '' }, ban, HN)).toBe('')
  })
})
