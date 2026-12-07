import { http } from './http'

export const thongKeApi = {
  tatCaSanPham: () => http.get('/thong-ke/san-pham').then(r => r.data),
  nam: () => http.get('/thong-ke/nam').then(r => r.data),
  tongQuan: () => http.get('/thong-ke/tong-quan').then(r => r.data),
  dongTien: (nam) => http.get('/thong-ke/dong-tien', { params: { nam } }).then(r => r.data),
  roi: () => http.get('/thong-ke/roi').then(r => r.data),
  retention: () => http.get('/thong-ke/retention').then(r => r.data),
  trending: (nam) => http.get('/thong-ke/trending', { params: { nam } }).then(r => r.data),
  tonKho: (nguong) => http.get('/thong-ke/ton-kho', { params: { nguong } }).then(r => r.data),
  // #229: thống kê theo kỳ
  bonKy: () => http.get('/thong-ke/bon-ky').then(r => r.data),
  bieuDo: (params) => http.get('/thong-ke/bieu-do', { params }).then(r => r.data),
  khoang: (tuNgay, denNgay) => http.get('/thong-ke/khoang', { params: { tuNgay, denNgay } }).then(r => r.data),
  baoCao: (tuNgay, denNgay, nhom) => http.get('/thong-ke/bao-cao', { params: { tuNgay, denNgay, nhom } }).then(r => r.data),
}
