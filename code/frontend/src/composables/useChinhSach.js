// Tham số chính sách (UC-AD-48) — tải một lần, dùng chung cho footer, trang chính sách,
// banner trang chủ và trang chi tiết. Lỗi mạng thì để null, các nơi dùng tự ẩn số liệu.
import { ref } from 'vue'
import { gioHangApi } from '../api/gioHang'

const chinhSach = ref(null)
let dangTai = null

export function useChinhSach() {
  if (!chinhSach.value && !dangTai) {
    dangTai = gioHangApi.chinhSach()
      .then(d => { chinhSach.value = d })
      .catch(() => { chinhSach.value = null })
      .finally(() => { dangTai = null })
  }
  return { chinhSach }
}
