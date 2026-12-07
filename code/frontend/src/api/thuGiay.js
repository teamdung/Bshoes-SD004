import { http } from './http'

// #245: Thử giày cùng BShoes — khách đã đăng nhập (token khách). Gửi chữ và / hoặc 1 ảnh, AI trả lời ngay trong request.
const asKhach = (token) => ({ headers: { 'X-Auth-Token': token } })

export const thuGiayApi = {
  lay: (token) => http.get('/khach/thu-giay', asKhach(token)).then(r => r.data),
  gui: (noiDung, file, token) => {
    const f = new FormData()
    if (noiDung) f.append('noiDung', noiDung)
    if (file) f.append('file', file)
    return http.post('/khach/thu-giay/gui', f, { headers: { 'X-Auth-Token': token, 'Content-Type': 'multipart/form-data' }, timeout: 120000 })
      .then(r => r.data)
  },
  // #247: ghép mẫu vào ảnh khách gửi gần nhất (tạo ảnh mất khoảng 10–40 giây)
  thuAnh: (idSanPham, token) => http.post(`/khach/thu-giay/thu-anh/${idSanPham}`, null, { ...asKhach(token), timeout: 150000 }).then(r => r.data),
  xoa: (token) => http.delete('/khach/thu-giay', asKhach(token)).then(r => r.data),
  // màn Hệ thống
  cauHinh: () => http.get('/cau-hinh/thu-giay').then(r => r.data),
  luuCauHinh: (c) => http.put('/cau-hinh/thu-giay', c).then(r => r.data),
}
