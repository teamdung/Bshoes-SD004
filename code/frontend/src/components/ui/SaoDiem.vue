<script setup>
// Hàng 5 sao theo điểm trung bình (UC-AD-44), có nửa sao.
import { computed } from 'vue'
import { oSao } from '../../utils/danhGia'

const props = defineProps({
  diem: { type: [Number, String], default: 0 },
  co: { type: String, default: '13px' },
})
const o = computed(() => oSao(props.diem))
</script>

<template>
  <span class="sao-diem" :style="{ fontSize: co }" role="img" :aria-label="`${Number(diem) || 0} trên 5 sao`">
    <i v-for="(k, i) in o" :key="i" class="bi" :class="k === 'day' ? 'bi-star-fill' : k === 'nua' ? 'bi-star-half' : 'bi-star'"></i>
  </span>
</template>

<style scoped>
.sao-diem { color: #f59f00; letter-spacing: 1px; white-space: nowrap; }
</style>
