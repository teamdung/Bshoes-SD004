import { describe, it, expect } from 'vitest'
import { buildReceiptHtml, receiptTuHoaDon } from './receipt'

const sample = {
  ma: 'HD1',
  ngay: '01/07/2026 10:00:00',
  khach: 'Nguyễn Văn A',
  hinhThuc: 'Tiền mặt',
  items: [
    { ten: 'Nike Air Zoom', soLuong: 1, donGia: 2000000, thanhTien: 2000000 },
    { ten: 'Adidas Ultraboost', soLuong: 2, donGia: 2500000, thanhTien: 5000000 },
  ],
  tamTinh: 7000000,
  giamGia: 200000,
  phiShip: 0,
  phaiTra: 6800000,
}

describe('buildReceiptHtml', () => {
  it('includes the invoice code', () => {
    expect(buildReceiptHtml(sample, { qr: '' })).toContain('HD1')
  })

  it('includes each item name', () => {
    const html = buildReceiptHtml(sample, { qr: '' })
    expect(html).toContain('Nike Air Zoom')
    expect(html).toContain('Adidas Ultraboost')
  })

  it('renders exactly one item row (header row excluded)', () => {
    const html = buildReceiptHtml(sample, { qr: '' })
    const rowCount = (html.match(/<tr class="sp">/g) || []).length
    expect(rowCount).toBe(sample.items.length)
  })

  it('includes the formatted total (phaiTra)', () => {
    const html = buildReceiptHtml(sample, { qr: '' })
    expect(html).toContain('6.800.000')
  })

  it('defaults to a paid receipt tag when paid is not explicitly false', () => {
    const html = buildReceiptHtml(sample, { qr: '' })
    expect(html).toContain('HÓA ĐƠN BÁN HÀNG')
  })

  it('shows the tạm tính tag when paid is false', () => {
    const html = buildReceiptHtml({ ...sample, paid: false }, { qr: '' })
    expect(html).toContain('PHIẾU TẠM TÍNH')
  })

  it('handles an empty items array without throwing', () => {
    expect(() => buildReceiptHtml({ ...sample, items: [] }, { qr: '' })).not.toThrow()
  })

  // #192: mẫu in nhiệt theo mẫu
  it('#192 đầu hóa đơn, thông tin khách, dòng phụ + đơn giá, tổng, QR tra cứu, cảm ơn', () => {
    const html = buildReceiptHtml({ ...sample, ngay: '18/11/2026 19:24:00', sdt: '0912345678', diaChi: '1 Tây Sơn, Hà Nội', loai: 'Tại quầy - giao hàng',
      items: [{ ten: 'Nike Air Zoom', mota: 'Đen / 42', sku: 'SP1-2-6', soLuong: 1, donGia: 2000000, thanhTien: 2000000 }], phiShip: 30000 },
    { qr: '<svg id="qr"></svg>', inLuc: new Date(2026, 10, 18, 19, 25) })
    for (const t of ['BShoes', 'Hotline:', 'HÓA ĐƠN BÁN HÀNG', 'Ngày: 18/11/2026', 'Số: HD1', 'In lúc: 19:25', 'Loại: Tại quầy - giao hàng',
      'Khách: Nguyễn Văn A', 'SĐT: 0912345678', 'Đ/c: 1 Tây Sơn, Hà Nội', 'Đen / 42 - SP1-2-6', 'ĐG: 2.000.000', 'Phí vận chuyển',
      'Tổng thanh toán', '<svg id="qr"></svg>', 'Quét để tra cứu: HD1', 'Cảm ơn quý khách!']) expect(html).toContain(t)
  })
  it('#192 còn phải thu khi đơn chưa trả đủ; không chèn HTML từ tên hàng', () => {
    const html = buildReceiptHtml({ ...sample, daThanhToan: 1000000, conLai: 5800000, items: [{ ten: '<b>x</b>', soLuong: 1, donGia: 1, thanhTien: 1 }] }, { qr: '' })
    expect(html).toContain('Còn phải thu')
    expect(html).toContain('5.800.000')
    expect(html).toContain('&lt;b&gt;x&lt;/b&gt;')
  })
  it('#192 HoaDonDto → receipt', () => {
    const r = receiptTuHoaDon({ ma: 'HD9', ngayTao: '2026-11-18T12:24:00Z', khach: null, soDienThoai: '0901', diaChi: 'Hà Nội', online: false,
      tongTienBanDau: 3500000, tienGiamGia: 700000, tienGiamDiem: 0, phiShip: 20000, tongTien: 2820000, tongTienDaThanhToan: 2820000, tienConThieu: 0,
      thanhToans: [], chiTiet: [{ ten: 'Giày A', sku: 'SKU1', soLuong: 1, donGia: 3500000, thanhTien: 3500000 }] })
    expect(r).toMatchObject({ ma: 'HD9', khach: 'Khách lẻ', sdt: '0901', loai: 'Tại quầy - giao hàng', tamTinh: 3500000, giamGia: 700000, phiShip: 20000, phaiTra: 2820000, conLai: 0, paid: true })
    expect(r.items[0]).toMatchObject({ ten: 'Giày A', sku: 'SKU1' })
  })
})
