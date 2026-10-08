// Wired to /api/lich-su-hoa-don with a mock fallback when the backend is offline.
import { ref, computed, onMounted } from 'vue'
import { lichSuApi } from '../api/lichSu'
import { lichSu } from '../mock/data'
import { laHoaDonChoQuay } from '../utils/hoaDonTrangThai'

export function useLichSu() {
  const rows = ref([])
  const keyword = ref('')
  const trangThai = ref('')
  // See useCrud(): true while showing the offline mock seed instead of real data.
  const isDemo = ref(false)

  async function load() {
    try {
      // Hóa đơn chờ ở quầy là giỏ tạm, chưa phải lịch sử.
      rows.value = (await lichSuApi.findAll()).filter(r => !laHoaDonChoQuay(r))
      isDemo.value = false
    } catch (e) {
      console.warn('API offline, using mock', e)
      rows.value = JSON.parse(JSON.stringify(lichSu))
      isDemo.value = true
    }
  }
  onMounted(load)

  const filtered = computed(() => {
    const k = keyword.value.toLowerCase()
    return rows.value.filter(r =>
      ((r.ma || '').toLowerCase().includes(k) || (r.khach || '').toLowerCase().includes(k)) &&
      // AppSelect trả về chuỗi ('3'), mã trạng thái là số.
      (trangThai.value === '' || r.trangThaiCode === Number(trangThai.value))
    )
  })

  return { rows, keyword, trangThai, filtered, load, isDemo }
}
