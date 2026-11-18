import { describe, it, expect } from 'vitest'
import { trangThaiPhieu, giaTriPhieu, locPhieu, loiPhieu, xepKhach, khoangKy, csvPhieu, ngayVN } from './phieuGiamGiaQl'

const NOW = Date.parse('2026-11-18T05:00:00Z')
const p = (o) => ({ id: 1, ma: 'SALE10', ten: 'Giảm 10%', loai: 0, giaTri: 10, loaiPhieu: 0, trangThai: true,
  batDau: '2026-11-01T00:00:00Z', ketThuc: '2026-12-31T00:00:00Z', soLuong: 5, ...o })

describe('#186 phiếu giảm giá', () => {
  it('trạng thái theo thời gian / bật tắt', () => {
    expect(trangThaiPhieu(p(), NOW).nhan).toBe('Đang áp dụng')
    expect(trangThaiPhieu(p({ batDau: '2026-12-01T00:00:00Z' }), NOW).nhan).toBe('Sắp diễn ra')
    expect(trangThaiPhieu(p({ ketThuc: '2026-11-10T00:00:00Z' }), NOW).nhan).toBe('Kết thúc')
    expect(trangThaiPhieu(p({ trangThai: false }), NOW).nhan).toBe('Tạm dừng')
    expect(trangThaiPhieu(p({ trangThai: false, ketThuc: '2026-11-10T00:00:00Z' }), NOW).nhan).toBe('Kết thúc')
  })
  it('giá trị giảm + ngày VN', () => {
    expect(giaTriPhieu(p())).toBe('10%')
    expect(giaTriPhieu(p({ loai: 1, giaTri: 500000 }))).toMatch(/^500\.000/)
    expect(ngayVN('2026-11-17T17:00:00Z')).toBe('2026-11-18')
  })
  it('lọc', () => {
    const ds = [p(), p({ id: 2, ma: 'VC-ABCDEF', ten: 'Tặng', loai: 1, loaiPhieu: 1 }), p({ id: 3, ma: 'OLD', ketThuc: '2026-10-31T00:00:00Z', batDau: '2026-10-01T00:00:00Z' })]
    const ids = l => locPhieu(ds, l, NOW).map(x => x.id)
    expect(ids({ tuKhoa: 'vc-' })).toEqual([2])
    expect(ids({ loai: 1 })).toEqual([2])
    expect(ids({ loaiPhieu: 1 })).toEqual([2])
    expect(ids({ loaiPhieu: 0 })).toEqual([1, 3])
    expect(ids({ trangThai: 'ket-thuc' })).toEqual([3])
    expect(ids({ tu: '2026-11-05', den: '2026-11-06' })).toEqual([1, 2])
    expect(ids({ loai: '', loaiPhieu: '', trangThai: '' })).toEqual([1, 2, 3])
  })
  it('kiểm tra form', () => {
    const f = { ten: 'A', soLuong: 5, batDau: '2026-11-01', ketThuc: '2026-11-30', loai: 1, giaTri: 50000, loaiPhieu: 0 }
    expect(loiPhieu(f)).toBe('')
    expect(loiPhieu({ ...f, ma: 'a b' })).toContain('3–20')
    expect(loiPhieu({ ...f, soLuong: 0 })).toContain('Số lượng')
    expect(loiPhieu({ ...f, loaiPhieu: 1, soLuong: 0 })).toContain('ít nhất 1 khách')
    expect(loiPhieu({ ...f, loaiPhieu: 1, idKhachHangs: [3] })).toBe('')
    expect(loiPhieu({ ...f, ketThuc: '2026-11-01' })).toContain('sau ngày bắt đầu')
    expect(loiPhieu({ ...f, loai: 0, giaTri: 15 })).toContain('giảm tối đa')
    expect(loiPhieu({ ...f, loai: 0, giaTri: 150, giamToiDa: 1 })).toContain('100%')
  })
  it('sắp xếp khách + khoảng kỳ', () => {
    const ds = [{ id: 1, soDon: 2, soTien: 100 }, { id: 2, soDon: 5, soTien: 50 }, { id: 3, soDon: 2, soTien: 900 }]
    expect(xepKhach(ds, 'soDon', 'giam').map(x => x.id)).toEqual([2, 1, 3])
    expect(xepKhach(ds, 'soTien', 'tang').map(x => x.id)).toEqual([2, 1, 3])
    expect(xepKhach(ds, null)).toBe(ds)
    expect(khoangKy('thang', '2026-02')).toEqual({ tu: '2026-02-01', den: '2026-02-28' })
    expect(khoangKy('nam', '2026')).toEqual({ tu: '2026-01-01', den: '2026-12-31' })
    expect(khoangKy('tat-ca')).toBeNull()
  })
  it('CSV', () => {
    expect(csvPhieu([p()], NOW)).toContain('"1","SALE10","Giảm 10%","Công khai","10%","","5","2026-11-01","2026-12-31","Đang áp dụng"')
  })
})
