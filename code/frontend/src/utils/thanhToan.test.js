import { describe, it, expect } from 'vitest'
import { tachThanhToan, trangThaiThanhToan, vietQrUrl, dongChoXacNhan, gopTheoHinhThuc, moTaHinhThuc, tongHoanTien, hanConLai, dongChoVnPay, hanTraHangConLai, thongBaoDatDon } from './thanhToan'

describe('tachThanhToan — dòng thanh_toan_hoa_don gửi lên server', () => {
  it('tiền mặt ghi đúng số phải trả, không ghi tiền khách đưa (tiền thừa trả lại)', () => {
    expect(tachThanhToan('Tiền mặt', 450000, 500000)).toEqual([{ maPhuongThuc: 'CASH', soTien: 450000 }])
  })

  it('chuyển khoản / thẻ: một dòng đủ tiền', () => {
    expect(tachThanhToan('Chuyển khoản', 450000)).toEqual([{ maPhuongThuc: 'BANK', soTien: 450000 }])
    expect(tachThanhToan('Thẻ', 450000)).toEqual([{ maPhuongThuc: 'CARD', soTien: 450000 }])
  })

  it('kết hợp: tiền mặt khách đưa + chuyển khoản phần còn lại = 2 dòng', () => {
    expect(tachThanhToan('Tiền mặt + Chuyển khoản', 500000, 200000)).toEqual([
      { maPhuongThuc: 'CASH', soTien: 200000 },
      { maPhuongThuc: 'BANK', soTien: 300000 },
    ])
  })

  it('kết hợp nhưng trả hết bằng một bên thì bỏ dòng 0đ', () => {
    expect(tachThanhToan('Tiền mặt + Chuyển khoản', 500000, 0)).toEqual([{ maPhuongThuc: 'BANK', soTien: 500000 }])
    expect(tachThanhToan('Tiền mặt + Chuyển khoản', 500000, 900000)).toEqual([{ maPhuongThuc: 'CASH', soTien: 500000 }])
  })

  it('tổng các dòng luôn bằng số phải trả', () => {
    for (const [ht, dua] of [['Tiền mặt', 1e6], ['Thẻ', 0], ['Tiền mặt + Chuyển khoản', 123456]]) {
      const tong = tachThanhToan(ht, 777777, dua).reduce((s, d) => s + d.soTien, 0)
      expect(tong).toBe(777777)
    }
  })

  it('hóa đơn 0đ (giảm hết) không có dòng nào', () => {
    expect(tachThanhToan('Tiền mặt', 0)).toEqual([])
  })

  it('nhãn trạng thái dòng thanh toán', () => {
    expect([0, 1, 2, 3].map(trangThaiThanhToan)).toEqual(['Chờ thanh toán', 'Thành công', 'Thất bại', 'Hoàn tiền'])
  })
})

describe('chuyển khoản online (UC-MH-03)', () => {
  it('QR mang đúng số tiền và nội dung là mã đơn', () => {
    const url = vietQrUrl(2800000.4, 'HD42')
    expect(url).toContain('amount=2800000')
    expect(url).toContain('addInfo=HD42')
  })
  it('tìm dòng chuyển khoản đang chờ xác nhận', () => {
    expect(dongChoXacNhan({ thanhToans: [{ id: 1, trangThai: 1 }, { id: 2, trangThai: 0 }] })).toEqual({ id: 2, trangThai: 0 })
    expect(dongChoXacNhan({ thanhToans: [{ id: 1, trangThai: 2 }] })).toBeNull()
    expect(dongChoXacNhan(null)).toBeNull()
  })
})

describe('gộp thanh toán theo hình thức (UC-AD-38)', () => {
  const ds = [
    { phuongThuc: 'Tiền mặt', soTien: 300000, trangThai: 1 },
    { phuongThuc: 'Chuyển khoản', soTien: 200000, trangThai: 1 },
    { phuongThuc: 'Tiền mặt', soTien: 50000, trangThai: 1 },
    { phuongThuc: 'Chuyển khoản', soTien: 999000, trangThai: 0 },   // chờ xác nhận: chưa thu
    { phuongThuc: 'Thẻ', soTien: 100000, trangThai: 2 },            // thất bại
  ]
  it('chỉ cộng dòng thành công, gộp cùng hình thức, giữ thứ tự lần trả đầu', () => {
    expect(gopTheoHinhThuc(ds)).toEqual([
      { phuongThuc: 'Tiền mặt', soTien: 350000 },
      { phuongThuc: 'Chuyển khoản', soTien: 200000 },
    ])
  })
  it('mô tả ghi rõ cả hai hình thức kèm số tiền', () => {
    const s = moTaHinhThuc(ds)
    expect(s).toMatch(/^Tiền mặt 350\.000.*₫ \+ Chuyển khoản 200\.000.*₫$/)
  })
  it('chưa thu đồng nào thì rỗng', () => {
    expect(gopTheoHinhThuc(undefined)).toEqual([])
    expect(moTaHinhThuc([{ phuongThuc: 'Tiền mặt', soTien: 1, trangThai: 0 }])).toBe('')
  })
})

describe('tongHoanTien', () => {
  it('cộng mọi dòng hoàn tiền, bỏ qua dòng khác', () => {
    expect(tongHoanTien([
      { soTien: 500000, trangThai: 3 },
      { soTien: 200000, trangThai: 3 },
      { soTien: 900000, trangThai: 1 },
    ])).toBe(700000)
    expect(tongHoanTien(null)).toBe(0)
  })
})

describe('hanConLai — hạn chuyển khoản (UC-AD-42)', () => {
  const now = Date.parse('2026-10-29T10:00:00Z')
  it('còn giờ / phút', () => {
    expect(hanConLai({ hanThanhToan: '2026-10-30T09:30:00Z' }, now).text).toBe('Còn 23 giờ 30 phút để chuyển khoản, quá hạn đơn tự hủy')
    expect(hanConLai({ hanThanhToan: '2026-10-29T10:05:00Z' }, now).text).toMatch('Còn 5 phút')
  })
  it('quá hạn / không có hạn', () => {
    expect(hanConLai({ hanThanhToan: '2026-10-29T09:00:00Z' }, now)).toMatchObject({ quaHan: true })
    expect(hanConLai({ hanThanhToan: null }, now)).toBeNull()
    expect(hanConLai(null, now)).toBeNull()
  })
})

describe('dòng chờ theo loại (UC-AD-49)', () => {
  const don = { thanhToans: [{ id: 1, trangThai: 0, maPhuongThuc: 'VNPAY' }, { id: 2, trangThai: 2, maPhuongThuc: 'BANK' }] }
  it('VNPay đang chờ không bị coi là chuyển khoản chờ xác nhận', () => {
    expect(dongChoXacNhan(don)).toBeNull()
    expect(dongChoVnPay(don)).toMatchObject({ id: 1 })
  })
  it('chuyển khoản chờ vẫn nhận ra như cũ (kể cả dữ liệu cũ thiếu maPhuongThuc)', () => {
    expect(dongChoXacNhan({ thanhToans: [{ id: 3, trangThai: 0, maPhuongThuc: 'BANK' }] })).toMatchObject({ id: 3 })
    expect(dongChoXacNhan({ thanhToans: [{ id: 4, trangThai: 0 }] })).toMatchObject({ id: 4 })
    expect(dongChoVnPay({ thanhToans: [{ id: 3, trangThai: 0, maPhuongThuc: 'BANK' }] })).toBeNull()
  })
})

describe('hanTraHangConLai (UC-AD-51)', () => {
  const now = Date.parse('2026-10-29T10:00:00Z')
  it('còn ngày / hết hạn / không áp dụng', () => {
    expect(hanTraHangConLai({ hanTraHang: '2026-11-28T09:00:00Z' }, now).text).toBe('Còn 30 ngày để yêu cầu trả hàng')
    expect(hanTraHangConLai({ hanTraHang: '2026-10-29T12:00:00Z' }, now).text).toBe('Còn 1 ngày để yêu cầu trả hàng')
    expect(hanTraHangConLai({ hanTraHang: '2026-10-28T12:00:00Z' }, now)).toMatchObject({ het: true })
    expect(hanTraHangConLai({}, now)).toBeNull()
  })
})

describe('UC-AD-68 chuyển khoản: trạng thái + đếm ngược 60 phút', async () => {
  const { trangThaiChuyenKhoan, demNguoc } = await import('./thanhToan')
  const ck = (trangThai) => ({ maPhuongThuc: 'BANK', trangThai })
  it('trạng thái khối QR theo dòng chuyển khoản và trạng thái đơn', () => {
    expect(trangThaiChuyenKhoan({ trangThaiCode: 0, thanhToans: [ck(0)] })).toBe('cho')
    expect(trangThaiChuyenKhoan({ trangThaiCode: 0, thanhToans: [ck(1)] })).toBe('da-tra')
    expect(trangThaiChuyenKhoan({ trangThaiCode: 4, thanhToans: [ck(2)] })).toBe('da-huy')
    expect(trangThaiChuyenKhoan({ trangThaiCode: 0, thanhToans: [] })).toBeNull()
    expect(trangThaiChuyenKhoan({ trangThaiCode: 0, thanhToans: [{ maPhuongThuc: 'VNPAY', trangThai: 0 }] })).toBeNull()
  })
  it('UC-AD-69: link QR mô phỏng dùng IP LAN thay localhost, giữ cổng; tắt / chưa có thì null', async () => {
    const { linkQrGiaLap } = await import('./thanhToan')
    const don = { qrGiaLap: '/thanh-toan-gia-lap/7?k=abc' }
    const loc = { protocol: 'http:', hostname: 'localhost', port: '5173' }
    expect(linkQrGiaLap(don, { bat: true, ipLan: '192.168.0.101' }, loc)).toBe('http://192.168.0.101:5173/thanh-toan-gia-lap/7?k=abc')
    expect(linkQrGiaLap(don, { bat: true, ipLan: '192.168.0.101' }, { protocol: 'http:', hostname: '10.0.0.5', port: '5173' }))
      .toBe('http://10.0.0.5:5173/thanh-toan-gia-lap/7?k=abc')
    expect(linkQrGiaLap(don, { bat: false }, loc)).toBeNull()
    expect(linkQrGiaLap({}, { bat: true }, loc)).toBeNull()
  })
  it('đồng hồ mm:ss, hết hạn thì quaHan', () => {
    const now = Date.parse('2026-11-03T10:00:00Z')
    expect(demNguoc({ hanThanhToan: '2026-11-03T11:00:00Z' }, now)).toMatchObject({ text: '1:00:00', quaHan: false })
    expect(demNguoc({ hanThanhToan: '2026-11-03T10:59:30Z' }, now).text).toBe('59:30')
    expect(demNguoc({ hanThanhToan: '2026-11-03T10:00:05.200Z' }, now).text).toBe('00:06')
    expect(demNguoc({ hanThanhToan: '2026-11-03T09:59:00Z' }, now)).toMatchObject({ text: '00:00', quaHan: true })
    expect(demNguoc({}, now)).toBeNull()
  })
})

describe('#206 thongBaoDatDon', () => {
  it('COD không cọc / đơn 0đ: thành công', () => {
    expect(thongBaoDatDon({ ma: 'HD1', thanhToans: [] })).toEqual({ text: 'Đặt hàng thành công — HD1', tone: 'success' })
  })
  it('chuyển khoản / VNPay / cọc COD còn chờ: nhắc thanh toán', () => {
    for (const ma of ['BANK', 'VNPAY', undefined]) {
      const r = thongBaoDatDon({ ma: 'HD2', thanhToans: [{ trangThai: 0, maPhuongThuc: ma }] })
      expect(r.tone).toBe('warning')
      expect(r.text).toContain('vui lòng thanh toán')
    }
  })
  it('đã nhận tiền: thành công', () => {
    expect(thongBaoDatDon({ ma: 'HD3', thanhToans: [{ trangThai: 1, maPhuongThuc: 'BANK' }] }).tone).toBe('success')
  })
})
