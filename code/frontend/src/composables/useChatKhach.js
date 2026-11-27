import { ref } from 'vue'

// #203: trạng thái chung của khung chat khách — nút Hỗ trợ mở khung, khung báo có tin mới khi đang đóng.
const mo = ref(false)
const coTinMoi = ref(false)

export function useChatKhach() {
  return { mo, coTinMoi }
}
