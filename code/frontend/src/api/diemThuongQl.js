import { http } from './http'

// #221: màn quản lý Điểm thưởng (nhóm Khuyến Mãi). Điều chỉnh + sửa cấu hình: Quản lý / Admin.
export const diemThuongQlApi = {
  tongQuan: () => http.get('/diem-thuong-ql/tong-quan').then(r => r.data),
  thanhVien: (params) => http.get('/diem-thuong-ql/thanh-vien', { params }).then(r => r.data),
  timKhach: (q) => http.get('/diem-thuong-ql/tim-khach', { params: { q } }).then(r => r.data),   // #222
  khach: (idKhachHang) => http.get(`/diem-thuong-ql/khach/${idKhachHang}`).then(r => r.data),
  lichSu: (params) => http.get('/diem-thuong-ql/lich-su', { params }).then(r => r.data),
  dieuChinh: (body) => http.post('/diem-thuong-ql/dieu-chinh', body).then(r => r.data),
  quyen: () => http.get('/diem-thuong-ql/quyen').then(r => r.data),
  cauHinh: () => http.get('/diem-thuong-ql/cau-hinh').then(r => r.data),
  luuCauHinh: (body) => http.put('/diem-thuong-ql/cau-hinh', body).then(r => r.data),
  hangDiemKhach: () => http.get('/khach-hang/hang-diem').then(r => r.data),
}
