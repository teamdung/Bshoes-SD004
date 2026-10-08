import { http } from './http'

// Đổi trả / bảo hành phía khách — công khai, xác thực bằng mã hóa đơn + SĐT.
export const traHangKhachApi = {
  traCuuHoaDon: (ma, sdt) => http.get('/tra-hang/khach/hoa-don', { params: { ma, sdt } }).then(r => r.data),
  taoPhieu: (req) => http.post('/tra-hang/khach/phieu', req).then(r => r.data),
  danhSach: (maHoaDon, sdt) => http.get('/tra-hang/khach/phieu', { params: { maHoaDon, sdt } }).then(r => r.data),
  chiTiet: (ma, sdt) => http.get(`/tra-hang/khach/phieu/${encodeURIComponent(ma)}`, { params: { sdt } }).then(r => r.data),
}
