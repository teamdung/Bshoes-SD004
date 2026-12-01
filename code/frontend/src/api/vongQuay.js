import { http } from './http'

const d = (r) => r.data
// Token khách gửi tường minh (http.js không ghi đè bằng token nhân viên). Không có token → khách vãng lai.
const kh = (token) => (token ? { headers: { 'X-Auth-Token': token } } : {})

// #230: Vòng quay may mắn
export const vongQuayKhachApi = {
  chuongTrinh: (token) => http.get('/khach/vong-quay/chuong-trinh', kh(token)).then(d),
  trangThai: (sdt, token) => http.get('/khach/vong-quay/trang-thai', { ...kh(token), params: { sdt: sdt || undefined } }).then(d),
  quay: (soDienThoai) => http.post('/khach/vong-quay/quay', { soDienThoai }).then(d),
  qua: (sdt, token) => http.get('/khach/vong-quay/qua', { ...kh(token), params: { sdt: sdt || undefined } }).then(d),
  cachNhan: (body, token) => http.post('/khach/vong-quay/cach-nhan', body, kh(token)).then(d),
}

export const vongQuayQlApi = {
  chuongTrinh: () => http.get('/vong-quay-ql/chuong-trinh').then(d),
  luuChuongTrinh: (body) => http.put('/vong-quay-ql/chuong-trinh', body).then(d),
  themQua: (body) => http.post('/vong-quay-ql/qua', body).then(d),
  suaQua: (id, body) => http.put(`/vong-quay-ql/qua/${id}`, body).then(d),
  luuTiLe: (tiLe) => http.put('/vong-quay-ql/ti-le', { tiLe }).then(d),   // #233: { idQua: phần vạn }
  luot: (params) => http.get('/vong-quay-ql/luot', { params }).then(d),
  gui: (id, trangThai, maVanDon) => http.post(`/vong-quay-ql/luot/${id}/gui`, { trangThai, maVanDon }).then(d),
  trao: (maNhan, soDienThoai) => http.post('/vong-quay-ql/trao', { maNhan, soDienThoai }).then(d),
}

export const vongQuayQuayApi = {
  trangThai: (sdt) => http.get('/vong-quay-quay/trang-thai', { params: { sdt } }).then(d),
  quay: (soDienThoai) => http.post('/vong-quay-quay/quay', { soDienThoai }).then(d),
  qua: (sdt) => http.get('/vong-quay-quay/qua', { params: { sdt } }).then(d),
  trao: (maNhan, soDienThoai) => http.post('/vong-quay-quay/trao', { maNhan, soDienThoai }).then(d),
}
