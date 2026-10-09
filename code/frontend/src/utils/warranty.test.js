import { describe, it, expect } from 'vitest'
import { buildWarrantyHtml } from './warranty'

const sample = {
  ma: 'BH00012',
  maHoaDon: 'HD004',
  tenKhach: 'Nguyễn Trung Nghĩa',
  soDienThoai: '0968291160',
  ngayYeuCau: '2026-10-09T10:00:00',
  trangThaiText: 'Chờ kiểm tra',
  dong: [{ tenSanPham: 'Converse Chuck Taylor', sku: 'CON-WHT-40', soLuong: 1, donGia: 1590000, lyDo: 'Bong keo đế' }],
}

describe('buildWarrantyHtml', () => {
  it('includes the warranty code and invoice', () => {
    const html = buildWarrantyHtml(sample)
    expect(html).toContain('BH00012')
    expect(html).toContain('HD004')
  })

  it('includes each product line and its fault', () => {
    const html = buildWarrantyHtml(sample)
    expect(html).toContain('CON-WHT-40')
    expect(html).toContain('Bong keo đế')
  })

  it('includes the customer name and current status', () => {
    const html = buildWarrantyHtml(sample)
    expect(html).toContain('Nguyễn Trung Nghĩa')
    expect(html).toContain('Chờ kiểm tra')
  })

  it('escapes HTML in customer-entered text', () => {
    const html = buildWarrantyHtml({ ...sample, dong: [{ ...sample.dong[0], lyDo: '<script>x</script>' }] })
    expect(html).not.toContain('<script>x')
    expect(html).toContain('&lt;script&gt;')
  })

  it('handles a missing/null record without throwing', () => {
    expect(() => buildWarrantyHtml(null)).not.toThrow()
  })
})
