import { ref } from 'vue'

// #203: trạng thái chung của khung chat khách — nút Hỗ trợ mở khung, khung báo có tin mới khi đang đóng.
const mo = ref(false)
const coTinMoi = ref(false)
// #249: khung đang mở là 'cua-hang' (Chat với cửa hàng) hay 'thu-giay' (Thử giày cùng BShoes) — 2 mục riêng trong menu Hỗ trợ
const che = ref('cua-hang')

export function useChatKhach() {
  return { mo, coTinMoi, che }
}
