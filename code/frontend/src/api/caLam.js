import { http } from './http'

const d = (r) => r.data

// Ca làm việc (#226) + chấm công / ca bán hàng (#253). /ca-lam: quản lý lịch + chấm công (QL + Admin);
// /ca-ban-hang: ca bán hàng toàn cửa hàng + thu chi (QL + Admin); /ca-cua-toi: nhân viên đang đăng nhập; /thong-bao-nv: chuông.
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
  chamCong: (params) => http.get('/ca-lam/cham-cong', { params }).then(d),
  suaChamCong: (idLich, body) => http.put(`/ca-lam/cham-cong/${idLich}`, body).then(d),
}

export const caBanHangApi = {
  dangMo: () => http.get('/ca-ban-hang/dang-mo').then(d),
  moCa: (tienDauCa, ghiChu) => http.post('/ca-ban-hang/mo-ca', { tienDauCa, ghiChu }).then(d),
  chotCa: (tienMatThucTe, lyDo) => http.post('/ca-ban-hang/chot-ca', { tienMatThucTe, lyDo }).then(d),
  lapPhieu: (body) => http.post('/ca-ban-hang/phieu', body).then(d),
  huyPhieu: (id, lyDo) => http.post(`/ca-ban-hang/phieu/${id}/huy`, { lyDo }).then(d),
  dsLoai: (dangDung) => http.get('/ca-ban-hang/loai', { params: { dangDung } }).then(d),
  themLoai: (body) => http.post('/ca-ban-hang/loai', body).then(d),
  suaLoai: (id, body) => http.put(`/ca-ban-hang/loai/${id}`, body).then(d),
  ds: (params) => http.get('/ca-ban-hang', { params }).then(d),
  chiTiet: (id) => http.get(`/ca-ban-hang/${id}`).then(d),
}

export const caCuaToiApi = {
  trangThai: () => http.get('/ca-cua-toi/trang-thai').then(d),
  lich: (params) => http.get('/ca-cua-toi/lich', { params }).then(d),
  vaoCa: (idLich) => http.post('/ca-cua-toi/vao-ca', { idLich }).then(d),
  tanCa: (idLich) => http.post('/ca-cua-toi/tan-ca', { idLich }).then(d),
  caBanHang: () => http.get('/ca-cua-toi/ca-ban-hang').then(d),
  quyen: () => http.get('/ca-cua-toi/quyen').then(d),
}

export const thongBaoNvApi = {
  ds: () => http.get('/thong-bao-nv').then(d),
  dem: () => http.get('/thong-bao-nv/dem').then(d),
  doc: (id) => http.post(`/thong-bao-nv/${id}/doc`).then(d),
  docHet: () => http.post('/thong-bao-nv/doc-het').then(d),
}
