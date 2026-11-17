<script setup>
// #166 UC-MH-04: cảnh báo khách / SĐT đã "boom hàng" (đơn không nhận hàng do lỗi khách, dẫn tới hoàn hàng).
// Dùng ở bán hàng tại quầy và hồ sơ khách. Không có lần nào thì không hiện gì.
import { ref, watch } from 'vue'
import { khachHangApi } from '../../api/khachHang'

const props = defineProps({
  idKhachHang: { type: Number, default: null },
  soDienThoai: { type: String, default: '' },
})
const emit = defineEmits(['ket-qua'])
const kq = ref(null)   // { soLan, nguong, chanCod }
let hen = null

async function tai() {
  const sdt = /^0\d{9,10}$/.test((props.soDienThoai || '').trim()) ? props.soDienThoai.trim() : null
  if (!props.idKhachHang && !sdt) { kq.value = null; emit('ket-qua', null); return }
  try {
    kq.value = await khachHangApi.boom(props.idKhachHang, sdt)
  } catch { kq.value = null }
  emit('ket-qua', kq.value)
}
watch(() => [props.idKhachHang, props.soDienThoai], () => { clearTimeout(hen); hen = setTimeout(tai, 400) }, { immediate: true })
defineExpose({ tai })
</script>

<template>
  <div v-if="kq && kq.soLan > 0" class="alert py-1 px-2 small mb-2" :class="kq.chanCod ? 'alert-danger' : 'alert-warning'" data-testid="canh-bao-boom">
    <i class="bi bi-exclamation-octagon-fill"></i> Khách đã <b>boom {{ kq.soLan }} đơn</b> (không nhận hàng)<template v-if="kq.chanCod"> — đang bị <b>chặn COD</b> khi đặt online</template>.
  </div>
</template>
