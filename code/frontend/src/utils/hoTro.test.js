import { describe, it, expect } from 'vitest'
import { kenhHoTro, dinhDangSo, loiCauHinhHoTro, hoiDap, locHoiDap } from './hoTro'

const CS = {
  phiShip: [{ tenVung: 'Nội thành Hà Nội', phiShip: 20000, mienPhiTu: 3000000, soNgayGiao: 1 }],
  hanTraHangNgay: 30, tyLeCocPhanTram: 15, soNgayTuHoanThanh: 7, hanChuyenKhoanPhut: 60, baoHanhMacDinhThang: 12,
  thanhToanOnline: ['COD'], thanhToanTaiQuay: ['Tiền mặt'],
}

describe('hỗ trợ khách (UC-AD-61)', () => {
  it('kênh liên hệ: bỏ kênh chưa cấu hình, hotline thành link tel', () => {
    const k = kenhHoTro({ hotline: '0901000000', hotlineTel: '+84901000000', zalo: 'https://zalo.me/0901000000', messenger: null })
    expect(k.map(x => x.ma)).toEqual(['zalo', 'hotline'])
    expect(k[1]).toMatchObject({ href: 'tel:+84901000000', nhan: 'Gọi 0901 000 000' })
    expect(kenhHoTro(null)).toEqual([])
    expect(dinhDangSo('+84901000000')).toBe('+84901000000')
  })
  it('kiểm tra cấu hình ở màn Hệ thống', () => {
    expect(loiCauHinhHoTro({ hotline: '0901 000 000', zalo: 'https://zalo.me/0901', messenger: 'https://m.me/bshoes' })).toBe('')
    expect(loiCauHinhHoTro({ hotline: '123' })).toMatch(/Hotline/)
    expect(loiCauHinhHoTro({ zalo: 'javascript:alert(1)' })).toMatch(/Zalo/)
    expect(loiCauHinhHoTro({ messenger: 'http://m.me/x' })).toMatch(/Messenger/)
  })
  it('Hỏi đáp đủ 6 chủ đề và dùng đúng số liệu chính sách', () => {
    const ds = hoiDap(CS)
    expect(ds.map(c => c.ma)).toEqual(['size', 'giao-hang', 'doi-tra', 'thanh-toan', 'dat-truoc', 'bao-hanh'])
    const chu = JSON.stringify(ds)
    expect(chu).toContain('30 ngày')
    expect(chu).toContain('3.000.000 ₫')
    expect(chu).toContain('cọc tối thiểu 15%')
    expect(chu).toContain('mặc định 12 tháng')
    expect(chu).toContain('sau 60 phút')
    expect(JSON.stringify(hoiDap({ ...CS, hanTraHangNgay: 15 }))).toContain('15 ngày')
    expect(hoiDap(null)).toHaveLength(6)
  })
  it('tìm trong Hỏi đáp không cần dấu', () => {
    const kq = locHoiDap(hoiDap(CS), 'dat coc')
    expect(kq.map(c => c.ma)).toEqual(['dat-truoc'])
    expect(locHoiDap(hoiDap(CS), '')).toHaveLength(6)
    expect(locHoiDap(hoiDap(CS), 'xyzxyz')).toEqual([])
  })
})
