import { describe, it, expect } from 'vitest'
import { doiChieu } from './doiChieuGio'

const item = (id, soLuong, gia, ton, ten = 'Giày ' + id) => ({ id, ten, mauSize: 'Đen / 41', gia, ton, soLuong })
const kq = (id, o) => ({ id, ton: 5, gia: 1000000, giaBan: 1000000, muaDuoc: true, lyDo: null, datTruocDuoc: false, idSanPham: 9, maSanPham: 'SP009', ten: 'Giày ' + id, ...o })

describe('đối chiếu giỏ với tồn / giá hiện tại (UC-AD-43)', () => {
  it('kịch bản: còn 1 sản phẩm, khách B đã mua, khách C mở giỏ thấy ngay "Hết hàng" và vẫn đặt được món còn lại', () => {
    const gioC = [item(1, 1, 1000000, 1), item(2, 1, 500000, 9)]
    const r = doiChieu(gioC, [kq(1, { ton: 0, muaDuoc: false, lyDo: 'HET_HANG', datTruocDuoc: true }), kq(2, { ton: 9, gia: 500000 })])
    expect(r.tinhTrang[1]).toMatchObject({ muaDuoc: false, nhan: 'Hết hàng', datTruocDuoc: true })
    expect(r.tinhTrang[2].muaDuoc).toBe(true)
    expect(r.soDongKhongMua).toBe(1)
    expect(r.capNhat).toEqual([{ id: 1, ton: 0 }])
    expect(r.thongBao).toEqual(['Giày 1 – Đen / 41: Hết hàng.'])
  })
  it('vượt tồn: tự giảm số lượng về số tồn và báo', () => {
    const r = doiChieu([item(1, 5, 1000000, 9)], [kq(1, { ton: 2, lyDo: 'VUOT_TON' })])
    expect(r.capNhat).toEqual([{ id: 1, ton: 2, soLuong: 2 }])
    expect(r.thongBao[0]).toMatch(/chỉ còn 2 sản phẩm/)
    expect(r.soDongKhongMua).toBe(0)
  })
  it('giá đổi so với lúc thêm: cập nhật giá và báo khách', () => {
    const r = doiChieu([item(1, 1, 1000000, 5)], [kq(1, { gia: 1200000 })])
    expect(r.capNhat).toEqual([{ id: 1, gia: 1200000 }])
    expect(r.thongBao[0]).toBe('Giá Giày 1 – Đen / 41 đã đổi từ 1.000.000 ₫ thành 1.200.000 ₫.')
  })
  it('không đổi gì thì không có cập nhật / thông báo', () => {
    const r = doiChieu([item(1, 1, 1000000, 5)], [kq(1)])
    expect(r.capNhat).toEqual([])
    expect(r.thongBao).toEqual([])
  })
  it('ngừng bán / chỉ đặt trước', () => {
    const r = doiChieu([item(1, 1, 1, 1), item(2, 1, 1, 0)], [kq(1, { gia: 1, muaDuoc: false, lyDo: 'NGUNG_BAN' }), kq(2, { gia: 1, ton: 0, muaDuoc: false, lyDo: 'DAT_TRUOC', datTruocDuoc: true })])
    expect(r.tinhTrang[1].nhan).toBe('Ngừng bán')
    expect(r.tinhTrang[2].nhan).toBe('Chỉ nhận đặt trước')
    expect(r.soDongKhongMua).toBe(2)
  })
  it('server không trả dòng nào (lỗi mạng): giữ nguyên giỏ', () => {
    const r = doiChieu([item(1, 1, 1, 1)], [])
    expect(r.tinhTrang).toEqual({})
    expect(r.capNhat).toEqual([])
  })
})
