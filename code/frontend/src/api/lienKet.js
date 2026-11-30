import { http } from './http'

// #215: ngân hàng / thẻ khách liên kết (mô phỏng) + thanh toán đơn bằng OTP. Luôn gửi token khách.
const asKhach = (token) => ({ headers: { 'X-Auth-Token': token } })

export const lienKetApi = {
  danhSach: (token) => http.get('/khach/lien-ket', asKhach(token)).then(r => r.data),          // { lienKet: [...], nganHang: {MA: tên} }
  them: (token, body) => http.post('/khach/lien-ket', body, asKhach(token)).then(r => r.data),
  xoa: (token, id) => http.delete(`/khach/lien-ket/${id}`, asKhach(token)).then(r => r.data),
  macDinh: (token, id) => http.put(`/khach/lien-ket/${id}/mac-dinh`, null, asKhach(token)).then(r => r.data),
  guiOtp: (token, idHoaDon) => http.post(`/khach/lien-ket/thanh-toan/${idHoaDon}/otp`, null, asKhach(token)).then(r => r.data),
  xacNhanOtp: (token, idHoaDon, otp) => http.post(`/khach/lien-ket/thanh-toan/${idHoaDon}`, { otp }, asKhach(token)).then(r => r.data),
}
