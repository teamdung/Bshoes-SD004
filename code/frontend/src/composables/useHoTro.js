// Kênh hỗ trợ khách (UC-AD-61) — tải một lần, dùng chung cho nút hỗ trợ nổi và trang Hỏi đáp.
// Lỗi mạng: dùng số hotline mặc định của cửa hàng để khách vẫn gọi được.
import { ref } from 'vue'
import { gioHangApi } from '../api/gioHang'
import { CUA_HANG } from '../config/cuaHang'

const hoTro = ref(null)
let dangTai = null

export function useHoTro() {
  if (!hoTro.value && !dangTai) {
    dangTai = gioHangApi.hoTro()
      .then(d => { hoTro.value = d })
      .catch(() => { hoTro.value = { hien: true, hotline: CUA_HANG.hotline.replace(/\s/g, ''), hotlineTel: CUA_HANG.hotlineTel } })
      .finally(() => { dangTai = null })
  }
  return { hoTro }
}
