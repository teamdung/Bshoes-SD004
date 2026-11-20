import { describe, it, expect } from 'vitest'
import { xuLyTaoHoaDon, ketQuaTaoHoaDon, dongThanhToanTaoHoaDon, tenDon, nhanNutThanhToan, cauXacNhanThanhToan } from './banTaiQuay'

describe('#194 nút Thanh toán (hình thức) + hộp xác nhận', () => {
  it('nhãn nút theo hình thức', () => {
    expect(nhanNutThanhToan('Tiền mặt')).toBe('Thanh toán (Tiền mặt)')
    expect(nhanNutThanhToan('Tiền mặt + Chuyển khoản')).toBe('Thanh toán (Tiền mặt + Chuyển khoản)')
    expect(nhanNutThanhToan('')).toBe('Thanh toán')
  })
  it('câu xác nhận', () => {
    expect(cauXacNhanThanhToan('Tiền mặt', 'HD26042981918')).toBe('Xác nhận thanh toán tiền mặt hóa đơn HD26042981918?')
    expect(cauXacNhanThanhToan('Chuyển khoản', '')).toBe('Xác nhận thanh toán chuyển khoản đơn mới này?')
  })
})
import { posHinhThuc } from '../mock/data'

const quay = { giaoHang: false, hinhThuc: 'Tiền mặt', phaiTra: 500000, khachDua: 500000 }
const giao = { ...quay, giaoHang: true, nguoiNhan: 'Lan', sdtNhan: '0911000004', diaChi: '1 Hàng Bài', khachDua: 0 }

describe('banTaiQuay — nút Tạo hóa đơn', () => {
  it('tại quầy tiền mặt đủ → thu tiền; thiếu → chặn', () => {
    expect(xuLyTaoHoaDon(quay)).toEqual({ buoc: 'thu-tien' })
    expect(xuLyTaoHoaDon({ ...quay, khachDua: 100000 }).loi).toMatch('còn thiếu 400.000')
  })

  it('tại quầy tiền mặt để trống / 0 → coi như khách đưa đủ', () => {
    expect(xuLyTaoHoaDon({ ...quay, khachDua: '' })).toEqual({ buoc: 'thu-tien', khachDua: 500000 })
    expect(xuLyTaoHoaDon({ ...quay, khachDua: 0 })).toEqual({ buoc: 'thu-tien', khachDua: 500000 })
    expect(xuLyTaoHoaDon({ ...quay, khachDua: null })).toEqual({ buoc: 'thu-tien', khachDua: 500000 })
  })

  it('giao hàng: không trả trước vẫn tạo được (COD khi giao)', () => {
    expect(xuLyTaoHoaDon(giao)).toEqual({ buoc: 'thu-tien' })
    expect(xuLyTaoHoaDon({ ...giao, khachDua: '' })).toEqual({ buoc: 'thu-tien' })
  })

  it('giao hàng thiếu tên / SĐT sai / thiếu địa chỉ → chặn', () => {
    expect(xuLyTaoHoaDon({ ...giao, nguoiNhan: ' ' }).loi).toMatch('người nhận')
    expect(xuLyTaoHoaDon({ ...giao, sdtNhan: '12345' }).loi).toMatch('Số điện thoại')
    expect(xuLyTaoHoaDon({ ...giao, diaChi: '' }).loi).toMatch('địa chỉ')
  })

  it('tại quầy không cần tên / địa chỉ người nhận', () => {
    expect(xuLyTaoHoaDon({ ...quay, nguoiNhan: '', diaChi: '' })).toEqual({ buoc: 'thu-tien' })
  })

  it('chuyển khoản → QR toàn bộ; kết hợp → QR phần còn lại, tiền mặt vượt → chặn', () => {
    expect(xuLyTaoHoaDon({ ...quay, hinhThuc: 'Chuyển khoản' })).toMatchObject({ buoc: 'qr', soTien: 500000 })
    expect(xuLyTaoHoaDon({ ...quay, hinhThuc: 'Tiền mặt + Chuyển khoản', khachDua: 200000 })).toMatchObject({ buoc: 'qr', soTien: 300000 })
    expect(xuLyTaoHoaDon({ ...quay, hinhThuc: 'Tiền mặt + Chuyển khoản', khachDua: 600000 }).loi).toBeTruthy()
  })

  it('thông báo kết quả trỏ đúng màn', () => {
    expect(ketQuaTaoHoaDon('HD7', false)).toMatchObject({ link: '/lich-su?ma=HD7' })
    expect(ketQuaTaoHoaDon('HD8', true)).toMatchObject({ text: expect.stringContaining('Hóa Đơn'), link: '/lich-su?ma=HD8' })
  })
})

describe('banTaiQuay — dòng thanh toán khi tạo hóa đơn', () => {
  it('giao hàng tiền mặt: chỉ ghi phần trả trước, còn lại thu khi giao', () => {
    expect(dongThanhToanTaoHoaDon({ giaoHang: true, hinhThuc: 'Tiền mặt', phaiTra: 500000, khachDua: 0 })).toEqual([{ maPhuongThuc: 'CASH', soTien: 0 }])
    expect(dongThanhToanTaoHoaDon({ giaoHang: true, hinhThuc: 'Tiền mặt', phaiTra: 500000, khachDua: 200000 })).toEqual([{ maPhuongThuc: 'CASH', soTien: 200000 }])
    expect(dongThanhToanTaoHoaDon({ giaoHang: true, hinhThuc: 'Tiền mặt', phaiTra: 500000, khachDua: 900000 })).toEqual([{ maPhuongThuc: 'CASH', soTien: 500000 }])
  })
  it('tại quầy / chuyển khoản: giữ cách tách cũ (thu đủ)', () => {
    expect(dongThanhToanTaoHoaDon({ giaoHang: false, hinhThuc: 'Tiền mặt', phaiTra: 500000, khachDua: 600000 })).toEqual([{ maPhuongThuc: 'CASH', soTien: 500000 }])
    expect(dongThanhToanTaoHoaDon({ giaoHang: true, hinhThuc: 'Chuyển khoản', phaiTra: 500000, khachDua: 0 })).toEqual([{ maPhuongThuc: 'BANK', soTien: 500000 }])
  })
})

describe('tenDon (UC-AD-88)', () => {
  it('tab chưa có hóa đơn trên server → "Đơn mới"; đã có → mã thật', () => {
    expect(tenDon({ ma: '' })).toBe('Đơn mới')
    expect(tenDon({})).toBe('Đơn mới')
    expect(tenDon(null)).toBe('Đơn mới')
    expect(tenDon({ ma: 'HD15' })).toBe('HD15')
  })
})

describe('#157 hình thức thanh toán tại quầy', () => {
  it('không còn Thẻ; còn tiền mặt, chuyển khoản, kết hợp', () => {
    expect(posHinhThuc).toEqual(['Tiền mặt', 'Chuyển khoản', 'Tiền mặt + Chuyển khoản'])
  })
})
