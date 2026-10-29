import { http } from './http'

// Nghiệp vụ kho (UC-AD-58) — nằm dưới /san-pham-chi-tiet nên cùng quyền màn Sản phẩm.
export const khoApi = {
  phieuNhap: (gioiHan = 50) => http.get('/san-pham-chi-tiet/phieu-nhap', { params: { gioiHan } }).then(r => r.data),
  taoPhieuNhap: (req) => http.post('/san-pham-chi-tiet/phieu-nhap', req).then(r => r.data),
  sapHet: () => http.get('/san-pham-chi-tiet/sap-het').then(r => r.data),
  lichSuTon: (id) => http.get(`/san-pham-chi-tiet/${id}/lich-su-ton`).then(r => r.data),
}
