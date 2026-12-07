import { describe, it, expect } from 'vitest'
import { reNhat, nhanhNhat, hangSauBaoGia, ghepDiaChi } from './vanChuyen'

const ds = [
  { ma: 'GHTK', phucVu: true, phi: 22000, ngayGiaoDuKien: '2026-11-11' },
  { ma: 'GHN', phucVu: true, phi: 25000, ngayGiaoDuKien: '2026-11-11' },
  { ma: 'GRAB', phucVu: true, phi: 31000, ngayGiaoDuKien: '2026-11-10' },
  { ma: 'AHAMOVE', phucVu: false, phi: null, ngayGiaoDuKien: null },
]

describe('báo giá hãng vận chuyển (UC-AD-91)', () => {
  it('rẻ nhất / nhanh nhất chỉ xét hãng giao được', () => {
    expect(reNhat(ds).ma).toBe('GHTK')
    expect(nhanhNhat(ds).ma).toBe('GRAB')
    expect(reNhat([{ ma: 'GRAB', phucVu: false }])).toBeNull()
    expect(nhanhNhat([])).toBeNull()
  })
  it('giữ hãng đang chọn nếu còn giao được, không thì sang hãng rẻ nhất', () => {
    expect(hangSauBaoGia(ds, 'GHN')).toBe('GHN')
    expect(hangSauBaoGia(ds, 'AHAMOVE')).toBe('GHTK')
    expect(hangSauBaoGia(ds, null)).toBe('GHTK')
    expect(hangSauBaoGia([], 'GHN')).toBeNull()
  })
  it('ghép địa chỉ bỏ phần trống', () => {
    expect(ghepDiaChi(' 12 Lê Lợi ', 'Phường Sài Gòn', 'Thành phố Hồ Chí Minh')).toBe('12 Lê Lợi, Phường Sài Gòn, Thành phố Hồ Chí Minh')
    expect(ghepDiaChi('', 'Phường Ba Đình', 'Thành phố Hà Nội')).toBe('Phường Ba Đình, Thành phố Hà Nội')
  })
})
