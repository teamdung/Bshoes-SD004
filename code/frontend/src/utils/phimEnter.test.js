import { describe, it, expect, vi } from 'vitest'
import { laNutChinh, chonNutHopThoai, chonNutKhung, xuLyEnter } from './phimEnter'

const nut = (cls, chu, them = {}) => ({ cls, chu, tat: false, an: false, khongEnter: false, ...them })

describe('#235 phím Enter', () => {
  it('nút chính: nền đặc, không khóa / ẩn, không phải Xóa / Hủy / Đóng', () => {
    expect(laNutChinh(nut('btn btn-primary btn-sm', 'Lưu'))).toBe(true)
    expect(laNutChinh(nut('btn btn-dark', 'Chốt ca'))).toBe(true)
    expect(laNutChinh(nut('btn btn-outline-primary', 'Lưu'))).toBe(false)
    expect(laNutChinh(nut('btn btn-secondary', 'OK'))).toBe(false)
    expect(laNutChinh(nut('btn btn-danger', 'Xoá'))).toBe(false)
    expect(laNutChinh(nut('btn btn-danger', ' Hủy đơn '))).toBe(false)
    expect(laNutChinh(nut('btn btn-primary', 'Lưu', { tat: true }))).toBe(false)
    expect(laNutChinh(nut('btn btn-primary', 'Lưu', { an: true }))).toBe(false)
    expect(laNutChinh(nut('btn btn-primary', 'Đặt hàng', { khongEnter: true }))).toBe(false)
  })
  it('hộp thoại: nút chính cuối ở chân; chỉ có Hủy / Đóng → không làm gì', () => {
    expect(chonNutHopThoai([nut('btn btn-secondary', 'Hủy'), nut('btn btn-primary', 'Lưu')])).toBe(1)
    expect(chonNutHopThoai([nut('btn btn-outline-danger', 'Hủy lịch'), nut('btn btn-secondary', 'Đóng'), nut('btn btn-primary', 'Lưu')])).toBe(2)
    expect(chonNutHopThoai([nut('btn btn-secondary', 'Đóng')])).toBe(-1)
    // hộp xác nhận: Xoá / Hủy đơn / Đăng xuất là nút đồng ý; nút "Hủy" thuần (dù màu đặc) là thoát
    expect(chonNutHopThoai([nut('btn btn-secondary', 'Huỷ'), nut('btn btn-danger', 'Xoá')])).toBe(1)
    expect(chonNutHopThoai([nut('btn btn-light', 'Đóng'), nut('btn btn-danger', 'Hủy đơn')])).toBe(1)
    expect(chonNutHopThoai([nut('btn btn-danger', 'Hủy')])).toBe(-1)
  })
  it('khung form: đúng 1 nút chính mới bấm', () => {
    expect(chonNutKhung([nut('btn btn-link', 'Đặt lại'), nut('btn btn-primary', 'Lọc')])).toBe(1)
    expect(chonNutKhung([nut('btn btn-primary', 'Lưu'), nut('btn btn-success', 'Duyệt')])).toBe(-1)
    expect(chonNutKhung([nut('btn btn-outline-primary', 'Xuất Excel')])).toBe(-1)
  })
  it('bỏ qua: bộ gõ đang soạn chữ, phím kèm Shift / Ctrl, ô nhiều dòng, vùng không dùng Enter', () => {
    const click = vi.fn()
    const goc = (sel) => ({ tagName: 'INPUT', closest: (s) => (s.split(',').some(x => x.trim() === sel) ? {} : null), form: null })
    const su = (t, them = {}) => ({ key: 'Enter', target: t, preventDefault: vi.fn(), defaultPrevented: false, isComposing: false, keyCode: 13, ...them })
    xuLyEnter(su(goc('textarea')))
    xuLyEnter(su(goc('[data-khong-enter]')))
    xuLyEnter(su(goc('x'), { isComposing: true }))
    xuLyEnter(su(goc('x'), { shiftKey: true }))
    xuLyEnter(su(goc('x'), { key: 'a' }))
    expect(click).not.toHaveBeenCalled()
  })
})
