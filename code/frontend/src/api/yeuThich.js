import { http } from './http'

// Sản phẩm yêu thích (UC-AD-56). Token khách gửi tường minh như api/gioHang.js.
const asKhach = (token) => (token ? { headers: { 'X-Auth-Token': token } } : undefined)

export const yeuThichApi = {
  lay: (token) => http.get('/khach/yeu-thich', asKhach(token)).then(r => r.data),
  them: (idSanPham, token) => http.post(`/khach/yeu-thich/${idSanPham}`, null, asKhach(token)).then(r => r.data),
  xoa: (idSanPham, token) => http.delete(`/khach/yeu-thich/${idSanPham}`, asKhach(token)).then(r => r.data),
  gop: (ids, token) => http.post('/khach/yeu-thich/gop', ids, asKhach(token)).then(r => r.data),
  // Số người yêu thích — công khai, hiện ở trang chi tiết
  soNguoi: (idSanPham) => http.get(`/khach/yeu-thich/so-nguoi/${idSanPham}`).then(r => r.data.soNguoi),
}
