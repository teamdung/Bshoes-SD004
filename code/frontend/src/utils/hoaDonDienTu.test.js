import { describe, it, expect } from 'vitest'
import { kiemTraNguoiMua, docSoTien, hoaDonDienTuHtml } from './hoaDonDienTu'

describe('hoaDonDienTu — hóa đơn điện tử mô phỏng (UC-AD-67)', () => {
  it('kiểm tra thông tin người mua', () => {
    const ok = { tenDonVi: 'Công ty ABC', maSoThue: '0101234567', diaChi: 'Hà Nội', email: 'kt@abc.vn' }
    expect(kiemTraNguoiMua(ok)).toBe('')
    expect(kiemTraNguoiMua({ ...ok, maSoThue: '0101234567-001' })).toBe('')
    expect(kiemTraNguoiMua({ ...ok, maSoThue: '12345' })).toMatch(/Mã số thuế/)
    expect(kiemTraNguoiMua({ ...ok, email: 'abc' })).toMatch(/Email/)
    expect(kiemTraNguoiMua({ ...ok, tenDonVi: '  ' })).toMatch(/tên đơn vị/)
  })

  it('đọc số tiền bằng chữ', () => {
    expect(docSoTien(3000000)).toBe('Ba triệu đồng chẵn')
    expect(docSoTien(1445455)).toBe('Một triệu bốn trăm bốn mươi lăm nghìn bốn trăm năm mươi lăm đồng')
    expect(docSoTien(1021000)).toBe('Một triệu không trăm hai mươi mốt nghìn đồng chẵn')
    expect(docSoTien(105)).toBe('Một trăm lẻ năm đồng')
    expect(docSoTien(2014000)).toBe('Hai triệu không trăm mười bốn nghìn đồng chẵn')
    expect(docSoTien(0)).toBe('Không đồng')
  })

  it('HTML: nhãn mô phỏng, dòng hàng, thuế, cảnh báo đã trả hàng, escape', () => {
    const d = { kyHieu: '1C26TBS', soHoaDon: 8, ngayLap: '2026-10-29T03:00:00Z', maTraCuu: 'ABCDEFGH23', maHoaDon: 'HD5',
      nguoiBan: { ten: 'BShoes', maSoThue: '0109999999', diaChi: 'Hà Nội' }, tenDonVi: 'Công ty <ABC>', maSoThue: '0101234567',
      diaChi: 'HN', email: 'a@b.vn', dong: [{ stt: 1, tenHang: 'Converse', sku: 'CON-40', donViTinh: 'Đôi', soLuong: 2, donGia: 1590000, thanhTien: 3180000 }],
      tongTienHang: 3180000, tienGiamGia: 200000, phiShip: 20000, tienTruocThue: 2727273, thueSuat: 10, tienThue: 272727,
      tongThanhToan: 3000000, trangThai: 'Đã trả hàng một phần — đã hoàn 1.590.000 ₫' }
    const h = hoaDonDienTuHtml(d)
    expect(h).toContain('MÔ PHỎNG — không có giá trị pháp lý')
    expect(h).toContain('Số: <b>0000008</b>')
    expect(h).toContain('Công ty &lt;ABC&gt;')
    expect(h).toContain('Thuế GTGT (10%)')
    expect(h).toContain('272.727 ₫')
    expect(h).toContain('−200.000 ₫')
    expect(h).toContain('Phí vận chuyển')
    expect(h).toContain('<div class="canh-bao">Đã trả hàng một phần — đã hoàn 1.590.000 ₫</div>')
    expect(h).toContain('Ba triệu đồng chẵn')
    expect(hoaDonDienTuHtml({ ...d, trangThai: 'Hợp lệ' })).not.toContain('class="canh-bao"')
  })
})
