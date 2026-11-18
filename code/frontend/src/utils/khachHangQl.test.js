import { describe, it, expect } from 'vitest'
import { locKhachHang, loiDiaChiKhach, dongDiaChiKhach, chuanMacDinh, csvKhachHang } from './khachHangQl'

describe('#184 khách hàng', () => {
  const ds = [
    { id: 1, ma: 'KH1', ten: 'Duy Quyết', sdt: '0868219136', email: 'q@x.vn', gioiTinh: 'Nam', trangThai: true },
    { id: 2, ma: 'KH2', ten: 'Lê Thu', sdt: '0911', email: 't@x.vn', gioiTinh: 'Nữ', trangThai: false },
  ]
  const ids = l => locKhachHang(ds, l).map(x => x.id)
  it('lọc', () => {
    expect(ids({ tuKhoa: 'quyet' })).toEqual([1])
    expect(ids({ tuKhoa: '0911' })).toEqual([2])
    expect(ids({ gioiTinh: 'Nữ' })).toEqual([2])
    expect(ids({ trangThai: 'hd' })).toEqual([1])
    expect(ids({ trangThai: 'khd' })).toEqual([2])
  })
  it('kiểm tra hộp Thêm địa chỉ', () => {
    const d = { tenNguoiNhan: 'Nguyễn A', sdtNguoiNhan: '0912345678', maTinh: 1, maPhuong: 4, diaChiThem: '12 Cầu Giấy' }
    expect(loiDiaChiKhach(d)).toBe('')
    expect(loiDiaChiKhach({ ...d, tenNguoiNhan: '' })).toBe('Nhập tên người nhận')
    expect(loiDiaChiKhach({ ...d, sdtNguoiNhan: '123' })).toContain('SĐT người nhận')
    expect(loiDiaChiKhach({ ...d, maPhuong: null })).toBe('Chọn phường / xã')
    expect(loiDiaChiKhach({ ...d, diaChiThem: ' ' })).toBe('Nhập địa chỉ chi tiết')
  })
  it('dòng địa chỉ + mặc định', () => {
    expect(dongDiaChiKhach({ diaChiThem: '12 Cầu Giấy', phuong: 'Phường Ba Đình', thanhPho: 'Thành phố Hà Nội' })).toBe('12 Cầu Giấy, Phường Ba Đình, Thành phố Hà Nội')
    expect(chuanMacDinh([{}, {}]).map(d => d.diaChiMacDinh)).toEqual([true, false])
    expect(chuanMacDinh([{}, { diaChiMacDinh: true }]).map(d => d.diaChiMacDinh)).toEqual([false, true])
  })
  it('CSV', () => {
    expect(csvKhachHang(ds.slice(0, 1))).toContain('"1","KH1","Duy Quyết","Nam","0868219136","q@x.vn","","","Hoạt động"')
  })
})
