import { describe, it, expect } from 'vitest'
import { loiTraCuu, quaHan, dungYeuCau, tienTrinh, badgeTrangThai, buocTiepTheo, tienDoKhach, loaiTepBangChung } from './traHang'

describe('M-21 buocTiepTheo', () => {
  it('UC-DT-04: phiếu chờ kiểm tra cần kiểm tra', () => {
    expect(buocTiepTheo(0)).toBe('kiem-tra')
    expect(buocTiepTheo(1)).toBe('duyet')
    expect(buocTiepTheo(2)).toBe('xu-ly')
    expect(buocTiepTheo(3)).toBeNull()
    expect(buocTiepTheo(4)).toBeNull()
  })
})

const states = (tt) => tienTrinh(tt).map(s => s.state)

describe('UC-DT-02 tienTrinh', () => {
  it('chờ kiểm tra / chờ duyệt / hợp lệ / hoàn tất', () => {
    expect(states(0)).toEqual(['done', 'current', 'todo', 'todo'])
    expect(states(1)).toEqual(['done', 'done', 'current', 'todo'])
    expect(states(2)).toEqual(['done', 'done', 'done', 'current'])
    expect(states(4)).toEqual(['done', 'done', 'done', 'done'])
  })
  it('từ chối dừng ở bước Duyệt', () => {
    expect(states(3)).toEqual(['done', 'done', 'fail', 'todo'])
    expect(tienTrinh(3)[2].label).toBe('Duyệt')
  })
  it('màu huy hiệu', () => {
    expect(badgeTrangThai(3)).toBe('b-fail')
    expect(badgeTrangThai(4)).toBe('b-done')
    expect(badgeTrangThai(9)).toBe('b-exp')
  })
})

const dong = [
  { idHoaDonChiTiet: 5, sku: 'UB-41', conLai: 2, hanTraHang: '2026-10-31T10:00', hanBaoHanh: '2027-10-01T10:00' },
  { idHoaDonChiTiet: 6, sku: 'UB-42', conLai: 0, hanTraHang: '2026-10-31T10:00', hanBaoHanh: '2027-10-01T10:00' },
]
const base = { maHoaDon: ' HD004 ', soDienThoai: '0911000004', loaiPhieu: 0, dong }

describe('UC-DT-01 loiTraCuu', () => {
  it('bắt buộc mã hóa đơn và SĐT hợp lệ', () => {
    expect(loiTraCuu('', '0911000004')).toMatch(/mã hóa đơn/)
    expect(loiTraCuu('HD1', '123')).toMatch(/điện thoại/)
    expect(loiTraCuu('HD1', '0911 000 004')).toBe('')
  })
})

describe('UC-DT-01 quaHan', () => {
  it('theo hạn trả hàng hoặc hạn bảo hành tùy loại phiếu', () => {
    const now = new Date('2026-11-15T00:00')
    expect(quaHan(dong[0], 0, now)).toBe(true)
    expect(quaHan(dong[0], 1, now)).toBe(false)
  })
})

describe('UC-DT-01 dungYeuCau', () => {
  it('bảo hành: chỉ lấy dòng được chọn, trim mã và lý do tự do', () => {
    const r = dungYeuCau({ ...base, loaiPhieu: 1, chon: { 5: { chon: true, soLuong: 2, lyDo: '  Bong đế ' }, 6: { chon: false } } })
    expect(r).toEqual({
      ok: true,
      req: { maHoaDon: 'HD004', soDienThoai: '0911000004', loaiPhieu: 1, dong: [{ idHoaDonChiTiet: 5, soLuong: 2, lyDo: 'Bong đế' }], anh: [], video: [] },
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
    expect(dungYeuCau({ ...base, chon: { 5: { chon: true, soLuong: 3, lyDo: 'x' } } }).message).toMatch(/từ 1 đến 2/)
    expect(dungYeuCau({ ...base, loaiPhieu: 1, chon: { 5: { chon: true, soLuong: 1, lyDo: ' ' } } }).message).toMatch(/lý do/)
  })
  it('chặn loại phiếu không hợp lệ', () => {
    expect(dungYeuCau({ ...base, loaiPhieu: null, chon: {} }).message).toMatch(/loại yêu cầu/)
  })
})

describe('UC-AD-52 tiến độ khách thấy', () => {
  const nhan = p => tienDoKhach(p).map(b => `${b.label}:${b.state}`)
  it('trả hàng: Chờ duyệt → Đã duyệt → Đã nhận hàng trả → Đã hoàn tiền', () => {
    expect(nhan({ loaiPhieu: 0, trangThai: 1 })).toEqual(['Đã gửi yêu cầu:done', 'Chờ duyệt:current', 'Nhận hàng trả:todo', 'Hoàn tiền / đổi hàng:todo'])
    expect(nhan({ loaiPhieu: 0, trangThai: 2 })).toEqual(['Đã gửi yêu cầu:done', 'Đã duyệt:done', 'Nhận hàng trả:current', 'Hoàn tiền / đổi hàng:todo'])
    expect(nhan({ loaiPhieu: 0, trangThai: 2, ngayNhanHangTra: '2026-11-02' })).toEqual(['Đã gửi yêu cầu:done', 'Đã duyệt:done', 'Đã nhận hàng trả:done', 'Hoàn tiền / đổi hàng:current'])
    expect(nhan({ loaiPhieu: 0, trangThai: 4, hinhThucXuLy: 2, ngayNhanHangTra: 'x' })).toEqual(['Đã gửi yêu cầu:done', 'Đã duyệt:done', 'Đã nhận hàng trả:done', 'Đã hoàn tiền:done'])
  })
  it('từ chối: dừng kèm lý do; bảo hành không có bước nhận hàng trả', () => {
    const t = tienDoKhach({ loaiPhieu: 0, trangThai: 3, ghiChuDuyet: 'Giày đã qua sử dụng' })
    expect(t.at(-1)).toMatchObject({ label: 'Từ chối', state: 'fail', ghiChu: 'Giày đã qua sử dụng' })
    expect(nhan({ loaiPhieu: 1, trangThai: 4, hinhThucXuLy: 0 })).toEqual(['Đã gửi yêu cầu:done', 'Đã duyệt:done', 'Đã bảo hành xong:done'])
  })
  it('tệp bằng chứng: ảnh / video đúng định dạng và dung lượng', () => {
    expect(loaiTepBangChung({ type: 'image/jpeg', size: 5e6 })).toBe('anh')
    expect(loaiTepBangChung({ type: 'video/mp4', size: 10e6 })).toBe('video')
    expect(loaiTepBangChung({ type: 'video/mp4', size: 20e6 }).loi).toMatch(/15MB/)
    expect(loaiTepBangChung({ type: 'application/pdf', size: 1 }).loi).toMatch(/Chỉ nhận/)
  })
})
