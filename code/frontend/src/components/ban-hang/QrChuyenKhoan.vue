<script setup>
// Mã VietQR cho thanh toán chuyển khoản / kết hợp ở quầy. Thu ngân bấm "Đã chuyển khoản" sau khi thấy tiền về.
import { computed } from 'vue'
import HopThoaiQuay from './HopThoaiQuay.vue'
import { vnd } from '../../utils/format'

const open = defineModel('open', { type: Boolean, default: false })
const props = defineProps({
  soTien: { type: Number, default: 0 },
  nhan: { type: String, default: '' },        // vd "Chuyển khoản phần còn lại"
  maDon: { type: String, default: '' },
})
const emit = defineEmits(['xac-nhan'])
const qrUrl = computed(() =>
  `https://img.vietqr.io/image/970436-1234567890-compact2.png?amount=${props.soTien}&addInfo=${encodeURIComponent(props.maDon || 'BShoes')}&accountName=BShoes`)
</script>

<template>
  <HopThoaiQuay v-model:open="open">
    <div class="text-center">
      <h5 class="mb-1">Chuyển khoản VietQR</h5>
      <div class="text-muted small mb-2">Quét mã để thanh toán <b>{{ vnd(soTien) }}</b></div>
      <div v-if="nhan" class="small mb-2" style="color:#0F52BA">{{ nhan }}</div>
      <img :src="qrUrl" alt="VietQR" style="width:240px;height:240px;object-fit:contain" @error="e => e.target.style.opacity = .2" />
      <div class="small text-muted mb-3">BShoes • VCB • 1234567890 • ND: {{ maDon }}</div>
      <div class="d-flex gap-2">
        <button class="btn btn-outline-secondary flex-fill" @click="open = false">Huỷ</button>
        <button class="btn btn-primary flex-fill" @click="emit('xac-nhan')">Đã chuyển khoản</button>
      </div>
    </div>
  </HopThoaiQuay>
</template>
