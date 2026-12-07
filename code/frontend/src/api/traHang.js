import { http } from './http'

// Màn quản trị M-21 (screen key tra-hang).
export const traHangApi = {
  danhSach: (params) => http.get('/tra-hang', { params }).then(r => r.data),
  kiemTra: (id, body) => http.put(`/tra-hang/${id}/kiem-tra`, body).then(r => r.data),
  duyet: (id, body) => http.put(`/tra-hang/${id}/duyet`, body).then(r => r.data),
  xuLy: (id, body) => http.put(`/tra-hang/${id}/xu-ly`, body).then(r => r.data),
  // UC-AD-52: phiếu trả hàng đã duyệt — cửa hàng đã nhận được hàng khách gửi trả
  nhanHang: (id) => http.put(`/tra-hang/${id}/nhan-hang`).then(r => r.data),
  traVe: (params) => http.get('/tra-hang/san-pham-tra-ve', { params }).then(r => r.data),
  xuLyTraVe: (id, body) => http.put(`/tra-hang/san-pham-tra-ve/${id}`, body).then(r => r.data),
  // #261: nhập CSV yêu cầu trả hàng → [{ maHoaDon, maPhieu, loi }]
  nhapCsv: (dong) => http.post('/tra-hang/nhap-csv', { dong }).then(r => r.data),
}

// #241: trả hàng từ tài khoản khách (token khách gửi tường minh); đơn phải thuộc tài khoản.
const kh = (token) => ({ headers: { 'X-Auth-Token': token } })
export const traHangTaiKhoanApi = {
  danhSach: (token) => http.get('/tra-hang/khach/cua-toi', kh(token)).then(r => r.data),
  hoaDon: (ma, token) => http.get(`/tra-hang/khach/cua-toi/hoa-don/${encodeURIComponent(ma)}`, kh(token)).then(r => r.data),
  taoPhieu: (req, token) => http.post('/tra-hang/khach/cua-toi/phieu', req, kh(token)).then(r => r.data),
  huy: (ma, token) => http.post(`/tra-hang/khach/cua-toi/phieu/${encodeURIComponent(ma)}/huy`, null, kh(token)).then(r => r.data),
  bangChung: (maHoaDon, file, token) => {
    const fd = new FormData()
    fd.append('file', file)
    return http.post('/tra-hang/khach/cua-toi/bang-chung', fd, { params: { maHoaDon }, headers: { 'X-Auth-Token': token, 'Content-Type': undefined } }).then(r => r.data)
  },
}

// Đổi trả phía khách — công khai, xác thực bằng mã hóa đơn + SĐT.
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
