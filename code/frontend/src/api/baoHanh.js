import { http } from './http'

// Màn Bảo hành M-13: phiếu bảo hành là phieu_tra_hang loại 1 (CSDL mới bỏ bảng bao_hanh).
export const baoHanhApi = {
  danhSach: (trangThai) => http.get('/bao-hanh', { params: { trangThai } }).then(r => r.data),
  traCuuHoaDon: (ma, sdt) => http.get('/bao-hanh/hoa-don', { params: { ma, sdt } }).then(r => r.data),
  tiepNhan: (req) => http.post('/bao-hanh', req).then(r => r.data),
}
