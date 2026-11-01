import { describe, it, expect } from 'vitest'
import { tien, mienPhiThapNhat, moTaVung, camKetNgan, TRANG_CHINH_SACH } from './chinhSach'

const bang = [
  { tenVung: 'Nội thành Hà Nội', phiShip: 20000, mienPhiTu: 3000000, soNgayGiao: 1 },
  { tenVung: 'Ngoại thành Hà Nội', phiShip: 30000, mienPhiTu: 3000000, soNgayGiao: 2 },
  { tenVung: 'Tỉnh / thành khác', phiShip: 40000, mienPhiTu: 3500000, soNgayGiao: 4 },
]

describe('trình bày chính sách (UC-AD-48)', () => {
  it('định dạng tiền', () => {
    expect(tien(3000000)).toBe('3.000.000 ₫')
    expect(tien(0)).toBe('0 ₫')
  })
  it('ngưỡng freeship thấp nhất; không vùng nào miễn phí thì null', () => {
    expect(mienPhiThapNhat(bang)).toBe(3000000)
    expect(mienPhiThapNhat([{ mienPhiTu: null }])).toBeNull()
    expect(mienPhiThapNhat(undefined)).toBeNull()
  })
  it('mô tả một vùng', () => {
    expect(moTaVung(bang[0])).toBe('20.000 ₫ · giao khoảng 1 ngày · miễn phí cho đơn từ 3.000.000 ₫')
    expect(moTaVung({ phiShip: 0, soNgayGiao: 2 })).toBe('Miễn phí · giao khoảng 2 ngày')
  })
  it('cam kết ngắn lấy số thật, không còn "500.000"', () => {
    expect(camKetNgan({ phiShip: bang, hanTraHangNgay: 30 })).toBe('Freeship đơn từ 3.000.000 ₫ · đổi trả 30 ngày')
    expect(camKetNgan(null)).toBe('')
  })
  it('đủ 7 trang chính sách, mã không trùng', () => {
    expect(TRANG_CHINH_SACH).toHaveLength(7)
    expect(new Set(TRANG_CHINH_SACH.map(t => t.ma)).size).toBe(7)
  })
})
