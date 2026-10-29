import { describe, it, expect } from 'vitest'
import { themDong, tongPhieu, loiPhieu, yeuCauPhieu, timBienThe, soCoDau, nhanBienThe } from './kho'

const v1 = { idSpct: 1, ma: 'AF1-WHT-40', tenSP: 'Nike Air Force 1', mau: 'Trắng', size: '40', giaNhap: 1500000 }
const v2 = { idSpct: 2, ma: 'DUNK-PANDA-40', tenSP: 'Nike Dunk Low Panda', mau: 'Đen', size: '40', giaNhap: '' }

describe('soạn phiếu nhập (UC-AD-58)', () => {
  it('thêm dòng mới mang giá nhập hiện tại của biến thể làm gợi ý', () => {
    const d = themDong([], v1)
    expect(d).toEqual([{ idSanPhamChiTiet: 1, soLuong: 1, giaNhap: 1500000, nhan: nhanBienThe(v1) }])
    expect(themDong([], v2)[0].giaNhap).toBe('')
  })
  it('thêm lại biến thể đã có thì cộng số lượng, không thêm dòng trùng', () => {
    let d = themDong([], v1, 3)
    d = themDong(d, v2)
    d = themDong(d, v1, 2)
    expect(d).toHaveLength(2)
    expect(d[0].soLuong).toBe(5)
  })
  it('không sửa mảng gốc, bỏ qua biến thể thiếu id', () => {
    const goc = themDong([], v1)
    const moi = themDong(goc, v1)
    expect(goc[0].soLuong).toBe(1)
    expect(moi[0].soLuong).toBe(2)
    expect(themDong(goc, { ma: 'x' })).toEqual(goc)
  })
  it('tổng số lượng và tổng tiền chỉ tính dòng có giá', () => {
    expect(tongPhieu([{ soLuong: 2, giaNhap: 100 }, { soLuong: 3, giaNhap: '' }, { soLuong: '4', giaNhap: '50' }]))
      .toEqual({ tongSl: 9, tongTien: 400 })
  })
  it('kiểm tra phiếu cùng luật với server', () => {
    expect(loiPhieu([])).toMatch(/ít nhất một/)
    expect(loiPhieu([{ soLuong: 0, nhan: 'A' }])).toMatch(/A phải là số nguyên lớn hơn 0/)
    expect(loiPhieu([{ soLuong: 1.5 }])).toMatch(/số nguyên/)
    expect(loiPhieu([{ soLuong: 100001 }])).toMatch(/tối đa 100000/)
    expect(loiPhieu([{ soLuong: 1, giaNhap: -5, nhan: 'B' }])).toMatch(/B không hợp lệ/)
    expect(loiPhieu([{ soLuong: 1, giaNhap: '' }], 'x'.repeat(256))).toMatch(/255/)
    expect(loiPhieu([{ soLuong: 1, giaNhap: '' }], 'ok')).toBe('')
  })
  it('dữ liệu gửi server: bỏ nhãn, giá trống thành null, ghi chú trống thành null', () => {
    expect(yeuCauPhieu([{ idSanPhamChiTiet: 1, soLuong: '2', giaNhap: '', nhan: 'x' }], '  ')).toEqual({
      ghiChu: null, dong: [{ idSanPhamChiTiet: 1, soLuong: 2, giaNhap: null }],
    })
  })
  it('tìm biến thể không dấu theo từng từ', () => {
    expect(timBienThe([v1, v2], 'nike den').map(v => v.idSpct)).toEqual([2])
    expect(timBienThe([v1, v2], 'af1').map(v => v.idSpct)).toEqual([1])
    expect(timBienThe([v1, v2], '')).toEqual([])
  })
  it('số có dấu', () => {
    expect(soCoDau(5)).toBe('+5')
    expect(soCoDau(-2)).toBe('-2')
    expect(soCoDau(0)).toBe('0')
  })
})
