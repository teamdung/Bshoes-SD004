import { http } from './http'

export const khachHangApi = {
  findAll: () => http.get('/khach-hang').then(r => r.data),
  findById: (id) => http.get(`/khach-hang/${id}`).then(r => r.data),
  // #184: công tắc Hoạt động ⇄ Không hoạt động; thêm khách kèm địa chỉ (1 giao dịch)
  doiTrangThai: (id, hoatDong) => http.put(`/khach-hang/${id}/trang-thai`, null, { params: { hoatDong } }).then(r => r.data),
  taoKemDiaChi: (body) => http.post('/khach-hang/kem-dia-chi', body).then(r => r.data),
  create: (e) => http.post('/khach-hang', e).then(r => r.data),
  update: (e) => http.put('/khach-hang', e).then(r => r.data),
  remove: (id) => http.delete(`/khach-hang/${id}`),
  search: (keyword) => http.get('/khach-hang/search', { params: { keyword } }).then(r => r.data),
  // #166 UC-MH-04: số đơn boom hàng của khách / SĐT; quản lý gỡ hạn chế COD
  boom: (idKhachHang, soDienThoai) => http.get('/khach-hang/boom', { params: { ...(idKhachHang ? { idKhachHang } : {}), ...(soDienThoai ? { soDienThoai } : {}) } }).then(r => r.data),
  goHanCheCod: (id) => http.post(`/khach-hang/${id}/go-han-che-cod`).then(r => r.data),
}
