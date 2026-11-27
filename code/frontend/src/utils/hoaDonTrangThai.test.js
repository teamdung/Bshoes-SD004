import { describe, it, expect } from 'vitest'
import { TT, TT_LABEL, trangThaiTone, thaoTac, laHoaDonChoQuay, choHoanTien } from './hoaDonTrangThai'

describe('hoaDonTrangThai — bộ mã CSDL mới 0–7', () => {
  it('nhãn khớp backend HoaDonTrangThai.label', () => {
    expect([0, 1, 2, 3, 4].map(c => TT_LABEL[c])).toEqual(
      ['Chờ xác nhận', 'Đã xác nhận', 'Đang giao', 'Hoàn thành', 'Đã hủy'])
  })

  it('chỉ Hoàn thành là success, Đã hủy là danger', () => {
    expect(trangThaiTone(TT.HOAN_THANH)).toBe('success')
    expect(trangThaiTone(TT.DA_HUY)).toBe('danger')
    expect(trangThaiTone(TT.CHO_XAC_NHAN)).toBe('warning')
  })

  it('đơn online chờ xác nhận: chỉ xác nhận hoặc hủy, chưa giao được', () => {
    expect(thaoTac(TT.CHO_XAC_NHAN, true)).toEqual(
      { xacNhan: true, xuLy: false, dangGiao: false, daGiao: false, hoanThanh: false, huy: true, traHang: false, giaoThatBai: false, nhanLaiHang: false, khachLayHang: false })
  })

  // #188: Đã xác nhận → Đang xử lý → Đang giao → Đã giao → Hoàn thành, từng bước một
  it('đã xác nhận: chỉ sang Đang xử lý hoặc hủy', () => {
    expect(thaoTac(TT.DA_XAC_NHAN, false)).toEqual(
      { xacNhan: false, xuLy: true, dangGiao: false, daGiao: false, hoanThanh: false, huy: true, traHang: false, giaoThatBai: false, nhanLaiHang: false, khachLayHang: false })
  })

  it('#188 đang xử lý: bắt đầu giao hoặc hủy; đã giao: chỉ hoàn thành', () => {
    expect(thaoTac(TT.DANG_XU_LY, true)).toMatchObject({ dangGiao: true, huy: true, xuLy: false, daGiao: false })
    expect(thaoTac(TT.DA_GIAO, true)).toMatchObject({ hoanThanh: true, huy: false, daGiao: false, giaoThatBai: false, traHang: false })
    expect([8, 9].map(c => TT_LABEL[c])).toEqual(['Đang xử lý', 'Đã giao'])
  })

  it('đang giao không hủy được; hoàn thành chỉ còn trả hàng', () => {
    expect(thaoTac(TT.DANG_GIAO, true).huy).toBe(false)
    expect(thaoTac(TT.DANG_GIAO, true).daGiao).toBe(true)
    expect(thaoTac(TT.HOAN_THANH, false)).toEqual(
      { xacNhan: false, xuLy: false, dangGiao: false, daGiao: false, hoanThanh: false, huy: false, traHang: true, giaoThatBai: false, nhanLaiHang: false, khachLayHang: false })
  })

  it('hóa đơn chờ ở quầy không phải đơn để xác nhận/giao', () => {
    expect(thaoTac(TT.CHO_XAC_NHAN, false).xacNhan).toBe(false)
    expect(laHoaDonChoQuay({ trangThaiCode: 0, online: false })).toBe(true)
    expect(laHoaDonChoQuay({ trangThaiCode: 0, online: true })).toBe(false)
    expect(laHoaDonChoQuay({ trangThaiCode: 3, online: false })).toBe(false)
  })

  // #162 UC-AD-96
  it('đang giao: ghi được giao thất bại, vẫn giao xong được (giao lại thành công)', () => {
    expect(thaoTac(TT.DANG_GIAO, true).giaoThatBai).toBe(true)
    expect(thaoTac(TT.DANG_GIAO, false).giaoThatBai).toBe(true)
    expect(thaoTac(TT.DANG_GIAO, true).daGiao).toBe(true)
  })

  it('trạng thái 5 Đang hoàn hàng: nhãn khớp backend, màu cảnh báo, chỉ còn "Đã nhận lại hàng"', () => {
    expect(TT.DANG_HOAN_HANG).toBe(5)
    expect(TT_LABEL[5]).toBe('Đang hoàn hàng')
    expect(trangThaiTone(5)).toBe('warning')
    const t = thaoTac(5, true)
    expect(t.nhanLaiHang).toBe(true)
    expect(Object.entries(t).filter(([k, v]) => v && k !== 'nhanLaiHang')).toEqual([])
  })

  // #164 UC-AD-98
  it('trạng thái 6 Đã hoàn hàng: nhãn khớp backend, đơn đã đóng — không còn thao tác', () => {
    expect(TT.DA_HOAN_HANG).toBe(6)
    expect(TT_LABEL[6]).toBe('Đã hoàn hàng')
    expect(trangThaiTone(6)).toBe('secondary')
    expect(Object.values(thaoTac(6, true)).some(Boolean)).toBe(false)
  })

  // #165 UC-AD-99
  it('trạng thái 7 Chờ khách lấy: nhãn khớp backend, chỉ còn "Khách đã lấy hàng"', () => {
    expect(TT.CHO_KHACH_LAY).toBe(7)
    expect(TT_LABEL[7]).toBe('Chờ khách lấy')
    expect(trangThaiTone(7)).toBe('warning')
    const t = thaoTac(7, false)
    expect(t.khachLayHang).toBe(true)
    expect(Object.entries(t).filter(([k, v]) => v && k !== 'khachLayHang')).toEqual([])
  })

  it('chờ hoàn tiền: Đã hoàn hàng, có tiền phải hoàn, chưa hoàn', () => {
    expect(choHoanTien({ trangThaiCode: 6, tienHoan: 500000, ngayHoanTien: null })).toBe(true)
    expect(choHoanTien({ trangThaiCode: 6, tienHoan: 500000, ngayHoanTien: '2026-11-17T01:00:00Z' })).toBe(false)
    expect(choHoanTien({ trangThaiCode: 6, tienHoan: null })).toBe(false)
    expect(choHoanTien({ trangThaiCode: 4, tienHoan: 500000, ngayHoanTien: null })).toBe(false)
  })
})

describe('#196 thiếu hàng', () => {
  it('nhãn + nhân viên hủy được, không có bước tiếp', () => {
    expect(TT_LABEL[10]).toBe('Thiếu hàng - chờ khách chọn')
    expect(TT_LABEL[11]).toBe('Đợi hàng về')
    expect(thaoTac(10, true).huy).toBe(true)
    expect(thaoTac(11, true).huy).toBe(true)
    expect(thaoTac(10, true).xacNhan).toBe(false)
  })
})
