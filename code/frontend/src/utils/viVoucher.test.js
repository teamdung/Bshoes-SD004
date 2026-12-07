import { describe, it, expect } from 'vitest'
import { moTaPhieu, tinhGiamGia, tinhGiamShip, dieuKienPhieu, laFreeship } from './voucher'
import { xepPhieu, xepPhieuShip, phieuShipTotNhat, goiYMuaThem } from './gioHang'

const FREESHIP = { ma: 'FREESHIP', loai: 2, giaTri: 30000, donToiThieu: 300000, soLuong: 200, conHieuLuc: true, ketThuc: '2026-12-31T00:00:00Z' }
const FS50 = { ma: 'FREESHIP50', loai: 2, giaTri: 50000, donToiThieu: 1500000, soLuong: 50, conHieuLuc: true }
const SALE100 = { ma: 'SALE100', loai: 1, giaTri: 100000, donToiThieu: 1000000, conHieuLuc: true }
const VIP300 = { ma: 'VIP300', loai: 1, giaTri: 300000, donToiThieu: 3000000, conHieuLuc: true }

describe('mã miễn phí vận chuyển (UC-AD-54)', () => {
  it('mô tả và không giảm tiền hàng', () => {
    expect(laFreeship(FREESHIP)).toBe(true)
    expect(moTaPhieu(FREESHIP)).toMatch(/^Giảm 30\.000.*phí vận chuyển · Đơn từ 300\.000/)
    expect(moTaPhieu({ loai: 2, giaTri: 0 })).toBe('Miễn phí vận chuyển')
    expect(tinhGiamGia(1000000, FREESHIP)).toBe(0)
  })
  it('giảm vào phí ship, tối đa giá trị mã, không vượt phí ship — khớp VoucherRules.tinhGiamShip', () => {
    expect(tinhGiamShip(500000, 40000, FREESHIP)).toBe(30000)
    expect(tinhGiamShip(500000, 20000, FREESHIP)).toBe(20000)
    expect(tinhGiamShip(299999, 40000, FREESHIP)).toBe(0)
    expect(tinhGiamShip(500000, 0, FREESHIP)).toBe(0)
    expect(tinhGiamShip(100000, 40000, { loai: 2, giaTri: 0 })).toBe(40000)
    expect(tinhGiamShip(500000, 40000, SALE100)).toBe(0)
  })
  it('điều kiện hiện rõ: đơn tối thiểu, giảm tối đa, hạn dùng, lượt còn', () => {
    const d = dieuKienPhieu(FREESHIP)
    expect(d[0]).toMatch(/Đơn tối thiểu 300\.000/)
    expect(d[1]).toMatch(/Giảm tối đa 30\.000/)
    expect(d.some(x => x.startsWith('HSD'))).toBe(true)
    expect(d).toContain('Còn 200 lượt')
    expect(dieuKienPhieu({ loai: 0, giaTri: 10, giamToiDa: 300000, soLuong: 0 })).toEqual(
      expect.arrayContaining(['Không yêu cầu đơn tối thiểu', expect.stringMatching(/Giảm tối đa 300\.000/), 'Hết lượt']))
  })
})

describe('giỏ: tách mã giảm giá / mã freeship và gợi ý', () => {
  it('xepPhieu bỏ mã freeship; xepPhieuShip chỉ lấy mã freeship, mã giảm nhiều nhất lên đầu', () => {
    const ds = [FREESHIP, FS50, SALE100]
    expect(xepPhieu(ds, 2000000).map(p => p.ma)).toEqual(['SALE100'])
    expect(xepPhieuShip(ds, 2000000, 40000).map(p => p.ma)).toEqual(['FREESHIP50', 'FREESHIP'])
    expect(phieuShipTotNhat(ds, 2000000, 40000).ma).toBe('FREESHIP50')
    expect(phieuShipTotNhat(ds, 500000, 40000).ma).toBe('FREESHIP')
    expect(phieuShipTotNhat(ds, 2000000, 0)).toBeNull()
  })
  it('"mua thêm X để dùng mã Y": mã cần mua thêm ít nhất mà giảm nhiều hơn mức hiện tại', () => {
    const xep = xepPhieu([SALE100, VIP300], 800000)
    expect(goiYMuaThem(xep, 0)).toEqual({ ma: 'SALE100', thieu: 200000, giam: 100000 })
    const xep2 = xepPhieu([SALE100, VIP300], 2500000)
    expect(goiYMuaThem(xep2, 100000)).toEqual({ ma: 'VIP300', thieu: 500000, giam: 300000 })
    expect(goiYMuaThem(xepPhieu([SALE100], 2500000), 100000)).toBeNull()
  })
})
