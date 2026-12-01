import { http } from './http'

const d = (r) => r.data

// #226: ca bán hàng. /ca-lam: quản lý (Quản lý + Admin); /ca-cua-toi: nhân viên đang đăng nhập; /thong-bao-nv: chuông nhân viên.
export const caLamApi = {
  dsCa: (params) => http.get('/ca-lam/ca', { params }).then(d),
  themCa: (body) => http.post('/ca-lam/ca', body).then(d),
  suaCa: (id, body) => http.put(`/ca-lam/ca/${id}`, body).then(d),
  doiTrangThaiCa: (id, hoatDong) => http.patch(`/ca-lam/ca/${id}/trang-thai`, null, { params: { hoatDong } }).then(d),
  nhanVien: () => http.get('/ca-lam/nhan-vien').then(d),
  dsLich: (params) => http.get('/ca-lam/lich', { params }).then(d),
  themLich: (body) => http.post('/ca-lam/lich', body).then(d),
  suaLich: (id, body) => http.put(`/ca-lam/lich/${id}`, body).then(d),
  huyLich: (id) => http.delete(`/ca-lam/lich/${id}`).then(d),
  dsPhien: (params) => http.get('/ca-lam/phien', { params }).then(d),
  xacNhan: (id, ghiChu) => http.post(`/ca-lam/phien/${id}/xac-nhan`, { ghiChu }).then(d),
}

export const caCuaToiApi = {
  trangThai: () => http.get('/ca-cua-toi/trang-thai').then(d),
  lich: (params) => http.get('/ca-cua-toi/lich', { params }).then(d),
  moCa: (idLich, tienDauCa) => http.post('/ca-cua-toi/mo-ca', { idLich, tienDauCa }).then(d),
  chotCa: (idPhien, tienMatThucTe, lyDo) => http.post('/ca-cua-toi/chot-ca', { idPhien, tienMatThucTe, lyDo }).then(d),
  phien: (params) => http.get('/ca-cua-toi/phien', { params }).then(d),
  quyen: () => http.get('/ca-cua-toi/quyen').then(d),
}

export const thongBaoNvApi = {
  ds: () => http.get('/thong-bao-nv').then(d),
  dem: () => http.get('/thong-bao-nv/dem').then(d),
  doc: (id) => http.post(`/thong-bao-nv/${id}/doc`).then(d),
  docHet: () => http.post('/thong-bao-nv/doc-het').then(d),
}
