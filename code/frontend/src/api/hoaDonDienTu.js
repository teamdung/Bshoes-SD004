import { http } from './http'

// Hóa đơn điện tử mô phỏng (UC-AD-67). theoHoaDon trả null khi hóa đơn chưa có (204).
export const hoaDonDienTuApi = {
  lap: (idHoaDon, body) => http.post(`/hoa-don-dien-tu/hoa-don/${idHoaDon}`, body).then(r => r.data),
  theoHoaDon: (idHoaDon) => http.get(`/hoa-don-dien-tu/hoa-don/${idHoaDon}`).then(r => r.data || null),
  traCuu: (ma) => http.get(`/hoa-don-dien-tu/tra-cuu/${encodeURIComponent(ma)}`).then(r => r.data),
}
