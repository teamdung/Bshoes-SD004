import { describe, it, expect } from 'vitest'
import { thoiGianHienThi, iconThongBao } from './thongBao'

describe('thongBao utils (UC-AD-45)', () => {
  it('hiển thị thời gian tương đối', () => {
    const base = Date.parse('2026-10-29T12:00:00Z')
    expect(thoiGianHienThi(null)).toBe('')
    expect(thoiGianHienThi('invalid')).toBe('')
    expect(thoiGianHienThi(new Date(base - 10_000).toISOString(), base)).toBe('Vừa xong')
    expect(thoiGianHienThi(new Date(base - 5 * 60_000).toISOString(), base)).toBe('5 phút trước')
    expect(thoiGianHienThi(new Date(base - 2 * 3600_000).toISOString(), base)).toBe('2 giờ trước')
    expect(thoiGianHienThi(new Date(base - 3 * 86400_000).toISOString(), base)).toBe('3 ngày trước')
  })

  it('chọn đúng icon theo tiêu đề', () => {
    expect(iconThongBao('Đơn HD1 đã bị hủy')).toContain('text-danger')
    expect(iconThongBao('Đơn HD1 đã giao thành công')).toContain('text-success')
    expect(iconThongBao('Đơn HD1 đang được giao')).toContain('text-info')
    expect(iconThongBao('Đơn HD1 đã được xác nhận')).toContain('text-primary')
    expect(iconThongBao('Đã nhận chuyển khoản cho đơn HD1')).toContain('bi-credit-card')
    expect(iconThongBao('Phiếu đổi trả PT1: chấp nhận')).toContain('bi-arrow-left-right')
    expect(iconThongBao('Tin nhắn hệ thống')).toContain('bi-bell-fill')
  })
})
