import { describe, it, expect } from 'vitest'
import { loiTraCuu, quaHan, dungYeuCau, buocTiepTheo, tienDoKhach, loaiTepBangChung, timPhieu, docCsvTraHang, COT_CSV_TRA } from './traHang'
import { parseCsv, buildCsv } from './csv'

describe('M-21 buocTiepTheo', () => {
  it('UC-DT-04: phiếu chờ kiểm tra cần kiểm tra', () => {
    expect(buocTiepTheo(0)).toBe('kiem-tra')
    expect(buocTiepTheo(1)).toBe('duyet')
    expect(buocTiepTheo(2)).toBe('xu-ly')
    expect(buocTiepTheo(3)).toBeNull()
    expect(buocTiepTheo(4)).toBeNull()
  })
})

const dong = [
  { idHoaDonChiTiet: 5, sku: 'UB-41', conLai: 2, hanTraHang: '2026-10-31T10:00' },
  { idHoaDonChiTiet: 6, sku: 'UB-42', conLai: 0, hanTraHang: '2026-10-31T10:00' },
]
const base = { maHoaDon: ' HD004 ', soDienThoai: '0911000004', dong }

describe('UC-DT-01 loiTraCuu', () => {
  it('bắt buộc mã hóa đơn và SĐT hợp lệ', () => {
    expect(loiTraCuu('', '0911000004')).toMatch(/mã hóa đơn/)
    expect(loiTraCuu('HD1', '123')).toMatch(/điện thoại/)
    expect(loiTraCuu('HD1', '0911 000 004')).toBe('')
  })
})

describe('UC-DT-01 quaHan', () => {
  it('theo hạn trả hàng', () => {
    expect(quaHan(dong[0], new Date('2026-11-15T00:00'))).toBe(true)
    expect(quaHan(dong[0], new Date('2026-10-20T00:00'))).toBe(false)
  })
})

describe('UC-DT-01 dungYeuCau', () => {
  it('chỉ lấy dòng được chọn, trim mã và lý do', () => {
    const now = new Date('2026-10-20T00:00')
    const anh = ['/api/uploads/th-a.jpg']
    const r = dungYeuCau({ ...base, now, anh, chon: { 5: { chon: true, soLuong: 2, lyDo: ' Sai size ' }, 6: { chon: false } } })
    expect(r).toEqual({
      ok: true,
      req: { maHoaDon: 'HD004', soDienThoai: '0911000004', dong: [{ idHoaDonChiTiet: 5, soLuong: 2, lyDo: 'Sai size' }], anh, video: [] },
    })
  })
  it('UC-AD-52 trả hàng: lý do chọn sẵn, "Khác" kèm mô tả, bắt buộc ảnh, chặn dòng quá hạn', () => {
    const now = new Date('2026-10-20T00:00')
    const anh = ['/api/uploads/th-a.jpg']
    expect(dungYeuCau({ ...base, now, anh, chon: { 5: { chon: true, soLuong: 1, lyDo: 'Rộng size' } } }).message).toMatch(/chọn lý do/)
    expect(dungYeuCau({ ...base, now, anh, chon: { 5: { chon: true, soLuong: 1, lyDo: 'Khác', khac: ' ' } } }).message).toMatch(/lý do khác/)
    expect(dungYeuCau({ ...base, now, chon: { 5: { chon: true, soLuong: 1, lyDo: 'Sai size' } } }).message).toMatch(/ít nhất 1 ảnh/)
    const ok = dungYeuCau({ ...base, now, anh, video: ['/api/uploads/th-b.mp4'], chon: { 5: { chon: true, soLuong: 1, lyDo: 'Khác', khac: 'bong keo' } } })
    expect(ok.req.dong[0].lyDo).toBe('Khác: bong keo')
    expect(ok.req.video).toHaveLength(1)
    expect(dungYeuCau({ ...base, now: new Date('2026-11-15T00:00'), anh, chon: { 5: { chon: true, soLuong: 1, lyDo: 'Sai size' } } }).message).toMatch(/quá hạn/)
  })
  it('chặn khi không chọn dòng nào', () => {
    expect(dungYeuCau({ ...base, chon: {} }).message).toMatch(/ít nhất một/)
  })
  it('chặn số lượng ngoài khoảng 1..còn lại và thiếu lý do', () => {
    const now = new Date('2026-10-20T00:00')
    expect(dungYeuCau({ ...base, now, chon: { 5: { chon: true, soLuong: 3, lyDo: 'x' } } }).message).toMatch(/từ 1 đến 2/)
    expect(dungYeuCau({ ...base, now, chon: { 5: { chon: true, soLuong: 1, lyDo: ' ' } } }).message).toMatch(/lý do/)
  })
})

describe('UC-AD-52 tiến độ khách thấy', () => {
  const nhan = p => tienDoKhach(p).map(b => `${b.label}:${b.state}`)
  it('trả hàng: Chờ duyệt → Đã duyệt → Đã nhận hàng trả → Đã hoàn tiền', () => {
    expect(nhan({ trangThai: 1 })).toEqual(['Đã gửi yêu cầu:done', 'Chờ duyệt:current', 'Nhận hàng trả:todo', 'Hoàn tiền / đổi hàng:todo'])
    expect(nhan({ trangThai: 2 })).toEqual(['Đã gửi yêu cầu:done', 'Đã duyệt:done', 'Nhận hàng trả:current', 'Hoàn tiền / đổi hàng:todo'])
    expect(nhan({ trangThai: 2, ngayNhanHangTra: '2026-11-02' })).toEqual(['Đã gửi yêu cầu:done', 'Đã duyệt:done', 'Đã nhận hàng trả:done', 'Hoàn tiền / đổi hàng:current'])
    expect(nhan({ trangThai: 4, hinhThucXuLy: 2, ngayNhanHangTra: 'x' })).toEqual(['Đã gửi yêu cầu:done', 'Đã duyệt:done', 'Đã nhận hàng trả:done', 'Đã hoàn tiền:done'])
  })
  it('từ chối: dừng kèm lý do', () => {
    const t = tienDoKhach({ trangThai: 3, ghiChuDuyet: 'Giày đã qua sử dụng' })
    expect(t.at(-1)).toMatchObject({ label: 'Từ chối', state: 'fail', ghiChu: 'Giày đã qua sử dụng' })
  })
  it('tệp bằng chứng: ảnh / video đúng định dạng và dung lượng', () => {
    expect(loaiTepBangChung({ type: 'image/jpeg', size: 5e6 })).toBe('anh')
    expect(loaiTepBangChung({ type: 'video/mp4', size: 10e6 })).toBe('video')
    expect(loaiTepBangChung({ type: 'video/mp4', size: 20e6 }).loi).toMatch(/15MB/)
    expect(loaiTepBangChung({ type: 'application/pdf', size: 1 }).loi).toMatch(/Chỉ nhận/)
  })
})

import { huyDuoc, badgeTrangThai } from './traHang'
describe('#241 khách hủy yêu cầu trả hàng', () => {
  it('hủy được khi Chờ kiểm tra / Chờ duyệt; tiến độ dừng ở "Khách đã hủy"', () => {
    expect([0, 1, 2, 3, 4, 5].map(t => huyDuoc({ trangThai: t }))).toEqual([true, true, false, false, false, false])
    expect(tienDoKhach({ trangThai: 5 }).map(b => `${b.label}:${b.state}`)).toEqual(['Đã gửi yêu cầu:done', 'Khách đã hủy:fail'])
    expect(badgeTrangThai(5)).toBe('b-exp')
  })
})

describe('#261 tìm kiếm + nhập CSV phiếu trả hàng', () => {
  const ds = [
    { ma: 'PT001', maHoaDon: 'HD001', tenKhach: 'Nguyễn Văn An', soDienThoai: '0912 345 678' },
    { ma: 'PT002', maHoaDon: 'HD002', tenKhach: 'Trần Thị Bình', soDienThoai: '0988000111' },
  ]
  it('tìm theo mã phiếu / mã hóa đơn / tên / SĐT, ô trống thì giữ nguyên', () => {
    expect(timPhieu(ds, 'pt002').map(r => r.ma)).toEqual(['PT002'])
    expect(timPhieu(ds, ' hd001 ').map(r => r.ma)).toEqual(['PT001'])
    expect(timPhieu(ds, 'bình').map(r => r.ma)).toEqual(['PT002'])
    expect(timPhieu(ds, '345678').map(r => r.ma)).toEqual(['PT001'])
    expect(timPhieu(ds, '')).toHaveLength(2)
    expect(timPhieu(ds, 'khong-co')).toEqual([])
  })
  it('đọc CSV đúng mẫu, bỏ dòng trống', () => {
    const csv = buildCsv([{ 'Mã hóa đơn': 'HD001', SKU: 'AJ1-BLK-41', 'Số lượng': 1, 'Lý do': 'Sai size', 'Ảnh bằng chứng': '/a.jpg' }, {}],
      COT_CSV_TRA.map(c => ({ key: c, label: c })))
    const r = docCsvTraHang(parseCsv(csv))
    expect(r.loi).toBeNull()
    expect(r.dong).toEqual([{ maHoaDon: 'HD001', sku: 'AJ1-BLK-41', soLuong: 1, lyDo: 'Sai size', anh: '/a.jpg' }])
  })
  it('sai mẫu / thiếu dữ liệu / số lượng sai → báo lỗi, không gửi gì', () => {
    expect(docCsvTraHang(parseCsv('"a","b"\r\n"1","2"')).loi).toMatch(/không đúng mẫu/)
    expect(docCsvTraHang(parseCsv('')).loi).toMatch(/rỗng/)
    const dau = COT_CSV_TRA.map(c => `"${c}"`).join(',')
    expect(docCsvTraHang(parseCsv(`${dau}\r\n"HD001","","1","Sai size",""`)).loi).toMatch(/Dòng 2/)
    expect(docCsvTraHang(parseCsv(`${dau}\r\n"HD001","SKU1","0","Sai size",""`)).loi).toMatch(/số lượng/)
  })
})
