// #151: phân trang phía giao diện cho bảng danh sách ở trang người bán — 15 dòng / trang,
// dùng với thanh <PhanTrang> (≤ 15 dòng thì thanh chỉ hiện dòng đếm).
import { ref, computed, watch } from 'vue'
import { kepTrang } from '../utils/phanTrang'

export const MOI_TRANG_QUAN_LY = 15

/**
 * ds: ref / computed của mảng đầy đủ (đã lọc). Trả về
 * - trang: trang đang xem (gán số mới khi bấm thanh phân trang)
 * - dong: các dòng của trang đó
 * - batDau: số dòng đứng trước trang (STT = batDau + i + 1)
 * Đổi bộ lọc / thêm / xóa (số dòng đổi) → về trang 1.
 */
export function usePhanTrang(ds, moiTrang = MOI_TRANG_QUAN_LY) {
  const chon = ref(1)
  const trang = computed({
    get: () => kepTrang(chon.value, ds.value.length, moiTrang),
    set: (t) => { chon.value = t },
  })
  const batDau = computed(() => (trang.value - 1) * moiTrang)
  const dong = computed(() => ds.value.slice(batDau.value, batDau.value + moiTrang))
  watch(() => ds.value.length, () => { chon.value = 1 })
  return { trang, dong, batDau, moiTrang }
}
