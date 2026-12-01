import { describe, it, expect } from 'vitest'
import { duongO, gocGiua, gocDich, mauChu, chuO, sdtSach, sdtHopLe, mauO } from './vongQuay'

describe('#230 vòng quay', () => {
  it('ô SVG: ô đầu bắt đầu ở đỉnh, cung nhỏ khi n > 2', () => {
    expect(duongO(0, 4, 100)).toBe('M 0 0 L 0.00 -100.00 A 100 100 0 0 1 100.00 0.00 Z')
    expect(duongO(0, 1, 50)).toContain(' 0 1 1 ')   // 1 ô = cung lớn
  })
  it('góc đích: ô viTri dừng đúng dưới kim (đỉnh), luôn quay thêm đủ số vòng', () => {
    for (const [hienTai, viTri, n] of [[0, 0, 7], [123, 3, 7], [3700, 6, 7], [0, 2, 4]]) {
      const g = gocDich(hienTai, viTri, n, 5)
      expect(g - hienTai).toBeGreaterThanOrEqual(5 * 360)
      // sau khi quay g độ, tâm ô viTri nằm ở góc 0 (đỉnh)
      expect(((gocGiua(viTri, n) + g) % 360 + 360) % 360).toBeCloseTo(0, 6)
    }
    const lech = gocDich(0, 0, 4, 5, 0.3)
    expect(((gocGiua(0, 4) + lech) % 360 + 360) % 360).toBeCloseTo(360 - 0.3 * 90, 6)
  })
  it('màu chữ, cắt chữ, màu mặc định', () => {
    expect(mauChu('#FDD835')).toBe('#1F2933')
    expect(mauChu('#1E88E5')).toBe('#fff')
    expect(chuO('Đôi giày bất kỳ ≤ 2 triệu', 12)).toBe('Đôi giày bấ…')
    expect(mauO({}, 0)).toBe('#E53935')
    expect(mauO({ mau: '#000000' }, 0)).toBe('#000000')
  })
  it('SĐT', () => {
    expect(sdtSach('+84 912 345 678')).toBe('0912345678')
    expect(sdtHopLe('0912.345.678')).toBe(true)
    expect(sdtHopLe('12345')).toBe(false)
  })
})

import { phanTramTuPhanVan, phanVanTuPhanTram, hienPhanTram } from './vongQuay'
describe('#233 xác suất %', () => {
  it('quy đổi % ⇄ phần vạn', () => {
    expect(phanTramTuPhanVan(3571)).toBe(35.71)
    expect(phanVanTuPhanTram('0,5')).toBe(50)
    expect(phanVanTuPhanTram('12.25')).toBe(1225)
    expect(phanVanTuPhanTram(30)).toBe(3000)
    expect(phanVanTuPhanTram('')).toBe(0)
    expect(phanVanTuPhanTram('101')).toBeNull()
    expect(phanVanTuPhanTram('abc')).toBeNull()
    expect(hienPhanTram(35.71)).toBe('35,71')
    expect(hienPhanTram(30)).toBe('30')
  })
})

import { ngatDong } from './vongQuay'
describe('#234 ngắt dòng tên quà', () => {
  it('theo từ, đầy đủ, từ dài cắt nhỏ', () => {
    expect(ngatDong('Đôi giày bất kỳ ≤ 2 triệu', 12)).toEqual(['Đôi giày bất', 'kỳ ≤ 2 triệu'])
    expect(ngatDong('Iphone 18 pro max', 12)).toEqual(['Iphone 18', 'pro max'])
    expect(ngatDong('Voucher 50.000đ', 12)).toEqual(['Voucher', '50.000đ'])
    expect(ngatDong('Móc khóa giày', 16)).toEqual(['Móc khóa giày'])
    expect(ngatDong('ABCDEFGHIJKLMN x', 6)).toEqual(['ABCDEF', 'GHIJKL', 'MN x'])
    expect(ngatDong('', 10)).toEqual([])
    expect(ngatDong('Đôi giày bất kỳ ≤ 2 triệu', 12).join(' ')).toBe('Đôi giày bất kỳ ≤ 2 triệu')
  })
})
