import { describe, it, expect } from 'vitest'
import { TRANG_CHINH_SACH, MAC_DINH, soLieuChinhSach, moTaVungShip, nguongMienPhiShip } from './chinhSach'
import { TY_LE_COC } from './datTruoc'

describe('chính sách storefront (UC-AD-48)', () => {
  it('đủ 7 trang, slug không trùng', () => {
    const slugs = TRANG_CHINH_SACH.map(t => t.slug)
    expect(slugs).toHaveLength(7)
    expect(new Set(slugs).size).toBe(7)
  })
  it('mặc định offline khớp luật cọc ở frontend', () => {
    expect(MAC_DINH.tyLeCoc).toBe(TY_LE_COC)
  })
  it('số liệu server đè mặc định, thiếu / sai thì giữ mặc định', () => {
    const s = soLieuChinhSach({ hanTraHangNgay: 15, tyLeCoc: '0.2', tuHoanThanhNgay: null, phiShip: [] })
    expect(s.hanTraHangNgay).toBe(15)
    expect(s.tyLeCoc).toBe(0.2)
    expect(s.tuHoanThanhNgay).toBe(MAC_DINH.tuHoanThanhNgay)
    expect(s.phiShip).toBe(MAC_DINH.phiShip)
    expect(soLieuChinhSach(undefined).hanChuyenKhoanGio).toBe(24)
  })
  it('mô tả vùng ship và ngưỡng miễn phí', () => {
    expect(moTaVungShip({ phiShip: 20000, mienPhiTu: 3000000, soNgayGiao: 1 }))
      .toMatch(/^20\.000.*₫ · miễn phí cho đơn từ 3\.000\.000.*₫ · giao dự kiến 1 ngày$/)
    expect(moTaVungShip({ phiShip: 0 })).toBe('Miễn phí')
    expect(nguongMienPhiShip(MAC_DINH.phiShip)).toBe(3000000)
    expect(nguongMienPhiShip([{ mienPhiTu: null }])).toBeNull()
  })
})
