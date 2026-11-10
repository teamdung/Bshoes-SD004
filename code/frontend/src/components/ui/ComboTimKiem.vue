<script setup>
// Ô chọn có tìm kiếm (combobox): gõ không dấu để lọc, bấm hoặc Enter để chọn.
// options: [{ ma, ten }]; v-model là `ma` đang chọn (null = chưa chọn).
import { ref, computed, watch } from 'vue'
import { locTheoTen } from '../../utils/diaChiHanhChinh'

const props = defineProps({
  id: { type: String, required: true },
  options: { type: Array, default: () => [] },
  placeholder: { type: String, default: '' },
  disabled: { type: Boolean, default: false },
  size: { type: String, default: '' },   // 'sm' cho form gọn
})
const model = defineModel({ type: [Number, null], default: null })
const emit = defineEmits(['chon'])

const dangChon = computed(() => props.options.find(o => o.ma === model.value) || null)
const q = ref('')
const mo = ref(false)
const viTri = ref(0)
const ketQua = computed(() => locTheoTen(props.options, q.value))

// Hiện tên đang chọn trong ô khi không gõ.
watch(dangChon, v => { if (!mo.value) q.value = v ? v.ten : '' }, { immediate: true })

function moDanhSach() {
  if (props.disabled) return
  mo.value = true
  q.value = ''
  viTri.value = 0
}
function chon(o) {
  model.value = o.ma
  emit('chon', o)
  mo.value = false
  q.value = o.ten
}
function dong() {
  // Đợi click vào dòng xử lý xong rồi mới đóng.
  setTimeout(() => { mo.value = false; q.value = dangChon.value ? dangChon.value.ten : '' }, 150)
}
function phim(e) {
  if (!mo.value && (e.key === 'ArrowDown' || e.key === 'Enter')) { moDanhSach(); e.preventDefault(); return }
  if (e.key === 'ArrowDown') { viTri.value = Math.min(viTri.value + 1, ketQua.value.length - 1); e.preventDefault() }
  else if (e.key === 'ArrowUp') { viTri.value = Math.max(viTri.value - 1, 0); e.preventDefault() }
  else if (e.key === 'Enter') { if (ketQua.value[viTri.value]) chon(ketQua.value[viTri.value]); e.preventDefault() }
  else if (e.key === 'Escape') { mo.value = false; q.value = dangChon.value ? dangChon.value.ten : '' }
}
</script>

<template>
  <div class="combo">
    <input :id="id" v-model="q" class="form-control" :class="size === 'sm' ? 'form-control-sm' : ''"
           :placeholder="placeholder" :disabled="disabled" autocomplete="off" role="combobox"
           :aria-expanded="mo" :aria-controls="id + '-ds'"
           @focus="moDanhSach" @input="mo = true; viTri = 0" @blur="dong" @keydown="phim" />
    <i class="bi bi-chevron-down combo-mui"></i>
    <ul v-if="mo" :id="id + '-ds'" class="combo-ds" role="listbox">
      <li v-for="(o, i) in ketQua" :key="o.ma" role="option" :aria-selected="o.ma === model"
          :class="{ hl: i === viTri, chon: o.ma === model }" @mousedown.prevent="chon(o)">{{ o.ten }}</li>
      <li v-if="!ketQua.length" class="trong">Không tìm thấy</li>
    </ul>
  </div>
</template>

<style scoped>
.combo { position: relative; }
.combo .form-control { padding-right: 28px; }
.combo-mui { position: absolute; right: 10px; top: 50%; transform: translateY(-50%); font-size: 12px; color: #6b7280; pointer-events: none; }
.combo-ds { position: absolute; z-index: 1050; left: 0; right: 0; top: 100%; margin: 2px 0 0; padding: 4px 0; list-style: none;
  max-height: 240px; overflow-y: auto; background: #fff; border: 1px solid #d0d7de; border-radius: 8px; box-shadow: 0 6px 16px rgba(16,24,40,.12);
  /* màu chữ riêng: đặt trong khối nền màu (vd bảng Thanh toán chữ trắng ở quầy) không bị chữ trắng trên nền trắng */
  color: #1F2933; text-align: left; }
.combo-ds li { padding: 6px 10px; font-size: 13px; cursor: pointer; }
.combo-ds li.hl { background: #E8F0FC; }
.combo-ds li.chon { font-weight: 600; color: #0F52BA; }
.combo-ds li.trong { color: #6b7280; cursor: default; }
</style>
