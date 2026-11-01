// Ví voucher (UC-AD-54): chỉ khách đã đăng nhập; danh sách nằm ở server, tải lại khi đổi phiên.
import { ref, computed, watch } from 'vue'
import { useCustomerAuth } from './useCustomerAuth'
import { viVoucherApi } from '../api/viVoucher'

const dsVi = ref([])
const { customer, hetPhien } = useCustomerAuth()

function loiPhien(e) { if (e?.response?.status === 401) hetPhien() }

async function taiVi() {
  const token = customer.value?.token
  if (!token) { dsVi.value = []; return dsVi.value }
  try { dsVi.value = (await viVoucherApi.lay(token)) || [] } catch (e) { loiPhien(e); throw e }
  return dsVi.value
}

watch(() => customer.value?.token, (token) => {
  if (!token) { dsVi.value = []; return }
  taiVi().catch(() => {})
}, { immediate: true })

export function useViVoucher() {
  const idDaLuu = computed(() => new Set(dsVi.value.map(p => p.id)))
  const daLuu = (idPhieu) => idDaLuu.value.has(idPhieu)

  async function luu(idPhieu) {
    try { dsVi.value = await viVoucherApi.luu(idPhieu, customer.value?.token) } catch (e) { loiPhien(e); throw e }
  }

  async function bo(idPhieu) {
    try { dsVi.value = await viVoucherApi.bo(idPhieu, customer.value?.token) } catch (e) { loiPhien(e); throw e }
  }

  return { dsVi, daLuu, luu, bo, taiVi }
}
