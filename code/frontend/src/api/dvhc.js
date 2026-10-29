import { http } from './http'

// Danh mục tỉnh → phường / xã (UC-AD-40). Tải một lần rồi dùng chung cho mọi ô chọn địa chỉ
// trên trang; lỗi thì bỏ cache để lần sau tải lại.
let dangTai = null

export const dvhcApi = {
  danhSach() {
    if (!dangTai) {
      dangTai = http.get('/dvhc').then(r => r.data || []).catch(e => { dangTai = null; throw e })
    }
    return dangTai
  },
}
