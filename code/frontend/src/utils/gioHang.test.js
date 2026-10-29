import { describe, it, expect } from 'vitest'
import { kepSoLuong, xepPhieu, phieuTotNhat, locDonTheoTrangThai, demTheoTrangThai, khachHuyDuoc, lyDoHuyGui, doiChieuGio } from './gioHang'

describe('kepSoLuong — số lượng gõ tay', () => {
  it('giữ số hợp lệ', () => {
    expect(kepSoLuong('3', 10)).toEqual({ soLuong: 3, message: '' })
  })
  it('rỗng, chữ, 0, số âm về 1 kèm thông báo', () => {
    for (const v of ['', 'abc', '0', '-2', null]) {
      const r = kepSoLuong(v, 10)
      expect(r.soLuong).toBe(1)
      expect(r.message).not.toBe('')
    }
  })
  it('vượt tồn thì kẹp về tồn', () => {
    expect(kepSoLuong('99', 5)).toEqual({ soLuong: 5, message: 'Chỉ còn 5 sản phẩm trong kho.' })
  })
  it('số lẻ làm tròn xuống, không có tồn thì không giới hạn', () => {
    expect(kepSoLuong('2.7', null).soLuong).toBe(2)
    expect(kepSoLuong('500', undefined).soLuong).toBe(500)
  })
})

describe('xepPhieu — mã tốt nhất lên đầu', () => {
  const ds = [
    { ma: 'HET', conHieuLuc: false, loai: 1, giaTri: 999999 },
    { ma: 'P10', conHieuLuc: true, loai: 0, giaTri: 10 },                 // 10% của 1tr = 100k
    { ma: 'F50', conHieuLuc: true, loai: 1, giaTri: 50000 },
    { ma: 'F300', conHieuLuc: true, loai: 1, giaTri: 300000, donToiThieu: 2000000 }, // chưa đủ đơn
  ]
  it('xếp theo tiền giảm thực tế, mã hết hiệu lực xuống cuối', () => {
    expect(xepPhieu(ds, 1000000).map(p => p.ma)).toEqual(['P10', 'F50', 'F300', 'HET'])
  })
  it('ghi số tiền còn thiếu khi chưa đủ đơn tối thiểu', () => {
    const f300 = xepPhieu(ds, 1000000).find(p => p.ma === 'F300')
    expect(f300.tienGiam).toBe(0)
    expect(f300.thieu).toBe(1000000)
  })
  it('đủ đơn thì mã lớn lên đầu', () => {
    expect(phieuTotNhat(ds, 2000000).ma).toBe('F300')
  })
  it('không mã nào giảm được thì không có mã tốt nhất', () => {
    expect(phieuTotNhat([ds[0]], 1000000)).toBeNull()
    expect(phieuTotNhat([], 1000000)).toBeNull()
  })
})

describe('lọc đơn của khách theo trạng thái', () => {
  const dons = [{ trangThaiCode: 0 }, { trangThaiCode: 2 }, { trangThaiCode: 2 }, { trangThaiCode: 4 }]
  it('null là tất cả', () => {
    expect(locDonTheoTrangThai(dons, null)).toHaveLength(4)
  })
  it('lọc đúng mã, kể cả mã 0', () => {
    expect(locDonTheoTrangThai(dons, 2)).toHaveLength(2)
    expect(locDonTheoTrangThai(dons, 0)).toHaveLength(1)
  })
  it('đếm theo trạng thái', () => {
    expect(demTheoTrangThai(dons)).toEqual({ tatCa: 4, 0: 1, 2: 2, 4: 1 })
  })
})

describe('khách tự hủy đơn (UC-AD-41)', () => {
  it('chỉ đơn online Chờ xác nhận', () => {
    expect(khachHuyDuoc({ online: true, trangThaiCode: 0 })).toBe(true)
    expect(khachHuyDuoc({ online: true, trangThaiCode: 1 })).toBe(false)
    expect(khachHuyDuoc({ online: false, trangThaiCode: 0 })).toBe(false)
    expect(khachHuyDuoc(null)).toBe(false)
  })
  it('lý do: chọn sẵn giữ nguyên, Khác phải ghi thêm', () => {
    expect(lyDoHuyGui('Tìm được giá tốt hơn', 'x')).toBe('Tìm được giá tốt hơn')
    expect(lyDoHuyGui('Khác', '  ')).toBe('')
    expect(lyDoHuyGui('Khác', ' giao lâu quá ')).toBe('Khác: giao lâu quá')
    expect(lyDoHuyGui('', 'abc')).toBe('')
    expect(lyDoHuyGui('Khác', 'a'.repeat(300))).toHaveLength(200)
  })
})

describe('doiChieuGio — giỏ so với tồn kho, giá hiện tại (UC-AD-43)', () => {
  const gio = [
    { id: 1, ten: 'A', gia: 100000, soLuong: 1 },
    { id: 2, ten: 'B', gia: 200000, soLuong: 3 },
    { id: 3, ten: 'C', gia: 300000, soLuong: 1 },
    { id: 4, ten: 'D', gia: 400000, soLuong: 1 },
    { id: 5, ten: 'E', gia: 500000, soLuong: 1 },
  ]
  const kq = {
    1: { ton: 5, conBan: true, donGia: 100000, ten: 'Dunk', mau: 'Đen', size: '42', idSanPham: 9 },
    2: { ton: 2, conBan: true, donGia: 200000, ten: 'Air' },
    3: { ton: 0, conBan: true, donGia: 300000, ten: 'Jordan', idSanPham: 7 },   // khách khác vừa mua hết
    4: { ton: 9, conBan: false, donGia: 400000, ten: 'Vans' },                  // ngừng bán
    // 5: không còn trong CSDL
  }
  it('đánh dấu từng dòng', () => {
    const r = doiChieuGio(gio, kq)
    expect(r.dong[1].trangThai).toBe('ok')
    expect(r.dong[2]).toMatchObject({ trangThai: 'vuot', ton: 2 })
    expect(r.dong[3]).toMatchObject({ trangThai: 'het', conBan: true, idSanPham: 7 })
    expect(r.dong[4]).toMatchObject({ trangThai: 'het', conBan: false })
    expect(r.dong[5].trangThai).toBe('het')
    expect(r.coHet).toBe(true)
  })
  it('báo rõ tên, màu, size', () => {
    const r = doiChieuGio([gio[0], gio[2]], { ...kq, 1: { ...kq[1], ton: 0 } })
    expect(r.canhBao[0]).toBe('Dunk – Đen / 42 đã hết hàng.')
    expect(r.canhBao[1]).toBe('Jordan đã hết hàng.')
  })
  it('giá đổi thì báo, giữ trạng thái ok', () => {
    const r = doiChieuGio([gio[0]], { 1: { ...kq[1], donGia: 120000 } })
    expect(r.dong[1]).toMatchObject({ trangThai: 'ok', doiGia: true, giaMoi: 120000 })
    expect(r.coHet).toBe(false)
    expect(r.canhBao[0]).toMatch(/đổi giá/)
  })
  it('kịch bản: còn 1, khách khác đặt mất → dòng đó hết, các dòng khác vẫn đặt được', () => {
    const r = doiChieuGio([gio[0], gio[2]], kq)
    expect(r.dong[1].trangThai).toBe('ok')
    expect(r.dong[3].trangThai).toBe('het')
  })
})
