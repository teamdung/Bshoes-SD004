<script setup>
// #192: "Xem trước hóa đơn (in nhiệt)" — hiện bản in của hóa đơn trong khung, nút In / Lưu PDF (hộp in của trình duyệt).
import { computed } from 'vue'
import AppModal from './AppModal.vue'
import { buildReceiptHtml, printReceipt } from '../../utils/receipt'
import { useToast } from '../../composables/useToast'

const props = defineProps({ receipt: { type: Object, default: null } })
const emit = defineEmits(['dong'])
const { notify } = useToast()
const html = computed(() => (props.receipt ? buildReceiptHtml(props.receipt) : ''))
function inNgay() {
  if (!printReceipt(props.receipt)) notify('In hoá đơn thất bại — vui lòng thử lại', 'danger')
}
</script>

<template>
  <AppModal :open="!!receipt" title="Xem trước hóa đơn (in nhiệt)" @update:open="v => { if (!v) emit('dong') }">
    <iframe v-if="receipt" class="xt-khung" :srcdoc="html" title="Xem trước hóa đơn" data-testid="xem-truoc-hd"></iframe>
    <template #footer>
      <button class="btn btn-light" @click="emit('dong')">Đóng</button>
      <button class="btn btn-warning fw-semibold" @click="inNgay" data-testid="xt-in">In / Lưu PDF</button>
    </template>
  </AppModal>
</template>

<style scoped>
.xt-khung { display: block; width: 340px; max-width: 100%; height: 62vh; margin: 0 auto; border: 0; background: #fff; }
</style>
