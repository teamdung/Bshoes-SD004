<script setup>
// Chọn hãng vận chuyển cho đơn giao tạo tại quầy (UC-AD-91). Báo giá do server tính (mô phỏng GHTK /
// GHN / Grab Express / Ahamove); hãng không giao được tới địa chỉ hiện mờ kèm lý do. Server tính lại
// phí theo hãng đã chọn khi chốt đơn.
import { computed } from 'vue'
import { vnd } from '../../utils/format'
import { reNhat, nhanhNhat } from '../../utils/vanChuyen'

const props = defineProps({
  ds: { type: Array, default: () => [] },   // [{ ma, ten, phucVu, lyDo, phi, thoiGian, ngayGiaoDuKien, tuyen }]
  dangTai: { type: Boolean, default: false },
  loi: { type: String, default: '' },
})
const chon = defineModel({ type: String, default: null })   // mã hãng đang chọn
const re = computed(() => reNhat(props.ds)?.ma)
const nhanh = computed(() => nhanhNhat(props.ds)?.ma)
</script>

<template>
  <div class="hvc" role="radiogroup" aria-label="Hãng vận chuyển">
    <div v-if="loi" class="hvc-loi">{{ loi }}</div>
    <div v-else-if="dangTai && !ds.length" class="hvc-trong">Đang lấy báo giá các hãng…</div>
    <div v-else-if="!ds.length" class="hvc-trong">Chọn tỉnh / phường để xem phí các hãng</div>
    <label v-for="h in ds" :key="h.ma" class="hvc-dong" :class="{ chon: chon === h.ma, het: !h.phucVu }" :data-hang="h.ma">
      <input type="radio" class="form-check-input" name="hang-van-chuyen" :value="h.ma" :disabled="!h.phucVu"
             :checked="chon === h.ma" @change="chon = h.ma">
      <span class="flex-grow-1 min-w-0">
        <span class="d-flex align-items-center gap-1 flex-wrap">
          <b>{{ h.ten }}</b>
          <span v-if="h.ma === re" class="badge text-bg-success">Rẻ nhất</span>
          <span v-if="h.ma === nhanh && nhanh !== re" class="badge text-bg-warning">Nhanh nhất</span>
        </span>
        <small v-if="h.phucVu" class="d-block text-muted">{{ h.tuyen }} · {{ h.thoiGian }}</small>
        <small v-else class="d-block text-danger">Không giao được: {{ h.lyDo }}</small>
      </span>
      <b v-if="h.phucVu" class="text-nowrap">{{ vnd(h.phi) }}</b>
    </label>
    <div class="hvc-chu">Báo giá mô phỏng theo bảng giá công khai của hãng</div>
  </div>
</template>

<style scoped>
.hvc { background: #fff; color: var(--c-text); border-radius: var(--radius-sm); padding: 6px; display: flex; flex-direction: column; gap: 4px; }
.hvc-dong { display: flex; align-items: center; gap: 8px; padding: 6px 8px; border: 1px solid var(--c-border); border-radius: 8px; cursor: pointer; font-size: 13px; margin: 0; }
.hvc-dong .form-check-input { margin: 0; flex: none; }
.hvc-dong.chon { border-color: var(--c-primary); background: #EEF3FC; }
.hvc-dong.het { opacity: .6; cursor: not-allowed; }
.hvc-trong, .hvc-loi { font-size: 12.5px; padding: 6px; color: var(--c-text-muted); }
.hvc-loi { color: var(--c-danger); }
.hvc-chu { font-size: 11px; color: var(--c-text-muted); text-align: right; }
.min-w-0 { min-width: 0; }
</style>
