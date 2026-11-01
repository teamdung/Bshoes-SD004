import { http } from './http'

// Đánh giá sản phẩm (UC-AD-44). Token khách gửi tường minh như api/gioHang.js.
const asKhach = (token) => (token ? { headers: { 'X-Auth-Token': token } } : undefined)

export const danhGiaApi = {
  // công khai
  theoSanPham: (idSanPham, { soSao, coAnh } = {}) =>
    http.get(`/san-pham/${idSanPham}/danh-gia`, { params: { soSao: soSao || undefined, coAnh: coAnh || undefined } }).then(r => r.data),
  tongHop: () => http.get('/san-pham/danh-gia/tong-hop').then(r => r.data),
  // khách
  cuaToi: (token) => http.get('/khach/danh-gia/cua-toi', asKhach(token)).then(r => r.data),
  gui: (req, token) => http.post('/khach/danh-gia', req, asKhach(token)).then(r => r.data),
  taiAnh: (file, token) => {
    const fd = new FormData()
    fd.append('file', file)
    // Content-Type undefined: trình duyệt tự đặt multipart kèm boundary (xem api/upload.js)
    return http.post('/khach/danh-gia/anh', fd, { headers: { 'X-Auth-Token': token, 'Content-Type': undefined } }).then(r => r.data.url)
  },
}

// Quản trị: tab Đánh giá trong màn Sản phẩm
export const danhGiaQlApi = {
  tatCa: () => http.get('/danh-gia').then(r => r.data),
  an: (id, an, lyDo) => http.put(`/danh-gia/${id}/an`, { an, lyDo }).then(r => r.data),
  traLoi: (id, noiDung) => http.put(`/danh-gia/${id}/tra-loi`, { noiDung }).then(r => r.data),
}
