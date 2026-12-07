import { describe, it, expect, beforeEach } from 'vitest'
import { danhSachMaDon, nhoMaDon, tachMaDon, chonDiaChiMacDinh, dienTuHoSo } from './donCuaToi'

describe('donCuaToi — mã đơn nhớ trên máy', () => {
  beforeEach(() => localStorage.clear())

  it('nhớ mã mới nhất lên đầu, không trùng, chuẩn hóa chữ hoa', () => {
    nhoMaDon('hd7')
    nhoMaDon('HD9')
    nhoMaDon('HD7')
    expect(danhSachMaDon()).toEqual(['HD7', 'HD9'])
  })

  it('bỏ qua mã rỗng', () => {
    nhoMaDon('  ')
    expect(danhSachMaDon()).toEqual([])
  })

  it('dữ liệu hỏng trong localStorage không làm lỗi', () => {
    localStorage.setItem('bshoes_ma_don', '{hỏng')
    expect(danhSachMaDon()).toEqual([])
  })

  it('tách nhiều mã từ ô nhập', () => {
    expect(tachMaDon('HD7, hd9  HD7;HD10')).toEqual(['HD7', 'HD9', 'HD10'])
    // mã dạng mới có dấu '-' (HD + ngày - giờ phút, trùng phút thêm -2) không bị tách
    expect(tachMaDon('hd12112026-1126, HD12112026-1126-2')).toEqual(['HD12112026-1126', 'HD12112026-1126-2'])
    expect(tachMaDon('')).toEqual([])
  })
})

describe('donCuaToi — điền sẵn cho khách đăng nhập', () => {
  it('chọn địa chỉ mặc định, không có thì địa chỉ đầu tiên', () => {
    const a = { id: 1 }, b = { id: 2, diaChiMacDinh: true }
    expect(chonDiaChiMacDinh([a, b])).toBe(b)
    expect(chonDiaChiMacDinh([a])).toBe(a)
    expect(chonDiaChiMacDinh([])).toBeNull()
    expect(chonDiaChiMacDinh(null)).toBeNull()
  })

  it('điền tên / SĐT từ hồ sơ nhưng không ghi đè ô khách đã nhập', () => {
    const hoSo = { ten: 'Minh Anh', sdt: '0911000001' }
    expect(dienTuHoSo({ tenNguoiNhan: '', soDienThoai: '  ', diaChi: 'x' }, hoSo))
      .toEqual({ tenNguoiNhan: 'Minh Anh', soDienThoai: '0911000001', diaChi: 'x' })
    expect(dienTuHoSo({ tenNguoiNhan: 'Người khác', soDienThoai: '0988' }, hoSo))
      .toEqual({ tenNguoiNhan: 'Người khác', soDienThoai: '0988' })
  })
})
