import { describe, it, expect } from 'vitest'
import { thamSoMau, theTuServer, trangTuServer, moiNhat, ANH_MAC_DINH } from './cuaHang'
import { slideTrangChu } from './trangChu'

describe('thamSoMau (UC-AD-78)', () => {
  it('bỏ ô trống, đổi tên sắp xếp sang tham số API', () => {
    expect(thamSoMau({ phamVi: 'luoi', danhMuc: 0, tuKhoa: '  ', loc: { thuongHieu: '', mau: '', size: '', giaMin: '', giaMax: '' }, sapXep: 'hot' }))
      .toEqual({ phamVi: 'luoi', sapXep: 'ban-chay', trang: 1, moiTrang: 10 })
    expect(thamSoMau({ sapXep: 'asc' }).sapXep).toBe('gia-tang')
    expect(thamSoMau({ sapXep: 'desc' }).sapXep).toBe('gia-giam')
    expect(thamSoMau({ sapXep: 'sap-ve' }).sapXep).toBe('sap-ve')
  })
  it('giữ đủ bộ lọc, size số thành chuỗi, từ khóa cắt khoảng trắng', () => {
    expect(thamSoMau({ danhMuc: 2, tuKhoa: ' nike đen ', loc: { thuongHieu: 'Nike', mau: 'Đen', size: 41, giaMin: '1000000', giaMax: 2000000 }, trang: 3, moiTrang: 5 }))
      .toEqual({ danhMuc: 2, tuKhoa: 'nike đen', thuongHieu: 'Nike', mau: 'Đen', size: '41', giaTu: 1000000, giaDen: 2000000, trang: 3, moiTrang: 5 })
  })
  it('giá âm / không phải số bị bỏ, giá 0 vẫn giữ', () => {
    expect(thamSoMau({ loc: { giaMin: '-5', giaMax: 'abc' } })).not.toHaveProperty('giaTu')
    expect(thamSoMau({ loc: { giaMin: '-5', giaMax: 'abc' } })).not.toHaveProperty('giaDen')
    expect(thamSoMau({ loc: { giaMin: 0 } }).giaTu).toBe(0)
  })
})

describe('theTuServer', () => {
  const d = {
    idSanPham: 7, maSanPham: 'SP007', ten: 'Nike Pegasus 41', thuongHieu: 'Nike', idLoaiSanPham: 2, loaiSanPham: 'Running',
    anh: '/a.webp', giaTu: 2871000, giaGoc: 3190000, nhieuGia: true, phanTramGiam: 10, phanTramGiamToiDa: 15,
    tenChuongTrinh: 'Flash Sale', coTheMua: true, datTruoc: false, ngayDuKienCoHang: null, daBan: 4,
    maus: ['Đen', 'Trắng'], sizes: ['39', '43'], diemDanhGia: 4.5, soDanhGia: 2,
  }
  it('đổi sang trường của thẻ lưới', () => {
    expect(theTuServer(d)).toMatchObject({
      khoa: 7, idSanPham: 7, maSanPham: 'SP007', brand: 'Nike', img: '/a.webp', giaTu: 2871000, gia: 3190000,
      nhieuGia: true, sale: 10, saleToiDa: 15, km: { tenChuongTrinh: 'Flash Sale' }, coTheMua: true, datTruoc: false,
      ban: 4, maus: ['Đen', 'Trắng'], sizes: ['39', '43'], diem: 4.5, soDanhGia: 2,
    })
  })
  it('không có chương trình / ảnh / giá gốc → km null, ảnh mặc định, giá gốc = giá từ', () => {
    const t = theTuServer({ idSanPham: 1, ten: 'A', giaTu: 500000 })
    expect(t).toMatchObject({ km: null, img: ANH_MAC_DINH, gia: 500000, maus: [], sizes: [], diem: null, soDanhGia: 0, brand: '' })
  })
  it('trangTuServer: lỗi / rỗng → trang trống', () => {
    expect(trangTuServer(null)).toEqual({ the: [], tong: 0, trang: 1 })
    expect(trangTuServer({ noiDung: [d], tong: 31, trang: 4 })).toMatchObject({ tong: 31, trang: 4, the: [{ idSanPham: 7 }] })
  })
})

describe('moiNhat', () => {
  it('phản hồi của lần gọi cũ về sau bị đánh dấu cũ', async () => {
    const lay = moiNhat()
    let xongCham
    const cham = lay()(new Promise(r => { xongCham = r }))
    const nhanh = await lay()(Promise.resolve('moi'))
    xongCham('cu')
    expect(nhanh).toEqual({ cu: false, v: 'moi' })
    expect(await cham).toEqual({ cu: true, v: 'cu' })
  })
})

describe('slideTrangChu: tổng số mẫu đặt trước tách khỏi danh sách thẻ', () => {
  it('soDatTruoc cho nội dung, thẻ đầu cho ảnh', () => {
    const s = slideTrangChu({ datTruoc: [{ img: '/p.png' }], soDatTruoc: 6, anhMacDinh: '/m.png' }).find(x => x.ma === 'dat-truoc')
    expect(s.moTa).toMatch(/^6 mẫu sắp về/)
    expect(s.img).toBe('/p.png')
  })
  it('chưa có thẻ nhưng có số mẫu → ảnh mặc định; số 0 → không có slide', () => {
    expect(slideTrangChu({ soDatTruoc: 3, anhMacDinh: '/m.png' }).find(x => x.ma === 'dat-truoc').img).toBe('/m.png')
    expect(slideTrangChu({ soDatTruoc: 0 }).some(x => x.ma === 'dat-truoc')).toBe(false)
  })
})

describe('conBanTuServer (đã xem gần đây)', () => {
  it('id → tên / ảnh / giá từ–đến; danh sách rỗng → Map rỗng', async () => {
    const { conBanTuServer } = await import('./cuaHang')
    const m = conBanTuServer([{ idSanPham: 4, ten: 'Ultraboost', thuongHieu: 'Adidas', anh: '/u.webp', giaTu: 3000000, giaDen: 3500000 },
      { idSanPham: 5, ten: 'Hết', coTheMua: false }])
    expect(m.get(4)).toEqual({ ten: 'Ultraboost', thuongHieu: 'Adidas', imageUrl: '/u.webp', giaTu: 3000000, giaDen: 3500000, coTheMua: true })
    expect(m.get(5).coTheMua).toBe(false)   // #180
    expect(conBanTuServer(null).size).toBe(0)
  })
})
