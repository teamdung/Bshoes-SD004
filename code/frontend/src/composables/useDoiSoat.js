// #161 UC-AD-95: đơn COD đang giao quá hạn mà còn tiền chưa thu — job không tự hoàn thành, nhân viên
// cần đối soát. Dùng chung cho huy hiệu số ở menu "Đơn giao hàng" và bộ lọc / dải cảnh báo của màn đó.
import { ref } from 'vue'
import { hoaDonApi } from '../api/hoaDon'

const ds = ref([])          // HoaDonDto[] cần đối soát

async function taiLai() {
  try { ds.value = await hoaDonApi.canDoiSoat() } catch { /* không có quyền / offline: giữ như cũ */ }
  return ds.value
}

export function useDoiSoat() {
  return { ds, taiLai }
}
