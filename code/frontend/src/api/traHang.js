import { http } from './http'

// Đổi trả / bảo hành phía khách — công khai, xác thực bằng mã hóa đơn + SĐT.
export const traHangKhachApi = {
  traCuuHoaDon: (ma, sdt) => http.get('/tra-hang/khach/hoa-don', { params: { ma, sdt } }).then(r => r.data),
  taoPhieu: (req) => http.post('/tra-hang/khach/phieu', req).then(r => r.data),
}
