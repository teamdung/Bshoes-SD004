import { http } from './http'

/**
 * UC-AD-66: API tra cứu nhật ký thao tác nhân viên.
 */
export const nhatKyApi = {
  timKiem: (params) => http.get('/nhat-ky-thao-tac', { params }).then(r => r.data),
  danhSachHanhDong: () => http.get('/nhat-ky-thao-tac/hanh-dong').then(r => r.data)
}

export default nhatKyApi
