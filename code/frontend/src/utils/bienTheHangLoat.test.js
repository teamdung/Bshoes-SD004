import { describe, it, expect } from 'vitest'
import { toHop, apChung, loiDong, dongGui } from './bienTheHangLoat'

const md = { gia: 2890000, giaNhap: '', ton: 10, tonToiThieu: 5, trangThai: 1 }

describe('thêm nhiều biến thể — ma trận màu × size (UC-AD-93)', () => {
  it('sinh đủ tổ hợp; tổ hợp đã có đánh dấu daCo, không chọn', () => {
    const ds = toHop(['Đen', 'Trắng'], ['40', '41'], [{ mau: 'Trắng', size: '40' }], md)
    expect(ds.map(r => `${r.mau}-${r.size}`)).toEqual(['Đen-40', 'Đen-41', 'Trắng-40', 'Trắng-41'])
    expect(ds.find(r => r.mau === 'Trắng' && r.size === '40')).toMatchObject({ daCo: true, chon: false })
    expect(ds.filter(r => r.chon)).toHaveLength(3)
  })
  it('tích thêm size giữ giá đã chỉnh của dòng cũ', () => {
    let ds = toHop(['Đen'], ['40'], [], md)
    ds[0] = { ...ds[0], gia: 1000000 }
    ds = toHop(['Đen'], ['40', '41'], [], md, ds)
    expect(ds[0].gia).toBe(1000000)
    expect(ds[1].gia).toBe(2890000)
  })
  it('áp chung chỉ cho dòng đang chọn, ô trống giữ giá trị dòng', () => {
    const ds = toHop(['Đen'], ['40', '41'], [], md)
    ds[1].chon = false
    const kq = apChung(ds, { gia: 3000000, ton: '', giaNhap: 1800000 })
    expect(kq[0]).toMatchObject({ gia: 3000000, ton: 10, giaNhap: 1800000 })
    expect(kq[1].gia).toBe(2890000)
  })
  it('lỗi từng dòng như thêm từng biến thể', () => {
    expect(loiDong({ ...md })).toBe('')
    expect(loiDong({ ...md, gia: 0 })).toMatch(/Giá bán/)
    expect(loiDong({ ...md, ton: 0 })).toMatch(/Đang bán phải có tồn/)
    expect(loiDong({ ...md, ton: 0, trangThai: 3 })).toBe('')
    expect(loiDong({ ...md, ton: 1.5 })).toMatch(/số nguyên/)
    expect(loiDong({ ...md, giaNhap: -1 })).toMatch(/Giá nhập/)
  })
  it('dòng gửi: bỏ dòng không chọn / đã có, giá nhập trống → null', () => {
    const ds = toHop(['Đen'], ['40', '41', '42'], [{ mau: 'Đen', size: '42' }], md)
    ds[1].chon = false
    expect(dongGui(ds)).toEqual([{ mau: 'Đen', size: '40', gia: 2890000, ton: 10, giaNhap: null, tonToiThieu: 5, trangThai: 1 }])
  })
})
