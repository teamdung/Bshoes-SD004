import { http } from './http'

// Màn quản trị M-21 (screen key tra-hang).
export const traHangApi = {
  danhSach: (params) => http.get('/tra-hang', { params }).then(r => r.data),
  chiTiet: (id) => http.get(`/tra-hang/${id}`).then(r => r.data),
  kiemTra: (id, body) => http.put(`/tra-hang/${id}/kiem-tra`, body).then(r => r.data),
  duyet: (id, body) => http.put(`/tra-hang/${id}/duyet`, body).then(r => r.data),
  xuLy: (id, body) => http.put(`/tra-hang/${id}/xu-ly`, body).then(r => r.data),
  // UC-AD-52: phiếu trả hàng đã duyệt — cửa hàng đã nhận được hàng khách gửi trả
  nhanHang: (id) => http.put(`/tra-hang/${id}/nhan-hang`).then(r => r.data),
  traVe: (params) => http.get('/tra-hang/san-pham-tra-ve', { params }).then(r => r.data),
  xuLyTraVe: (id, body) => http.put(`/tra-hang/san-pham-tra-ve/${id}`, body).then(r => r.data),
}

// Đổi trả / bảo hành phía khách — công khai, xác thực bằng mã hóa đơn + SĐT.
export const traHangKhachApi = {
  traCuuHoaDon: (ma, sdt) => http.get('/tra-hang/khach/hoa-don', { params: { ma, sdt } }).then(r => r.data),
  taoPhieu: (req) => http.post('/tra-hang/khach/phieu', req).then(r => r.data),
  danhSach: (maHoaDon, sdt) => http.get('/tra-hang/khach/phieu', { params: { maHoaDon, sdt } }).then(r => r.data),
  chiTiet: (ma, sdt) => http.get(`/tra-hang/khach/phieu/${encodeURIComponent(ma)}`, { params: { sdt } }).then(r => r.data),
  // UC-AD-52: tải ảnh / video bằng chứng (đúng mã HĐ + SĐT) → { url, loai: 'anh' | 'video' }
  bangChung: (maHoaDon, sdt, file) => {
    const fd = new FormData()
    fd.append('file', file)
    return http.post('/tra-hang/khach/bang-chung', fd, { params: { maHoaDon, sdt }, headers: { 'Content-Type': undefined } }).then(r => r.data)
  },
}
