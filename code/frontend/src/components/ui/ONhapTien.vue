<script setup>
// #158: ô nhập tiền — gõ tới đâu tự chèn dấu chấm tới đó (2.000.000), con trỏ giữ đúng chỗ.
// v-model vẫn là số (ô trống = '' như input number cũ) nên logic tính tiền không đổi.
// class / placeholder / disabled / aria-label… truyền thẳng xuống <input>.
import { computed } from 'vue'
import { nhomSo, docSo, viTriSauSo } from '../../utils/format'

const model = defineModel({ type: [Number, String], default: '' })
const hienThi = computed(() => nhomSo(model.value))

function nhap(e) {
  const el = e.target
  const soTruocConTro = el.value.slice(0, el.selectionStart ?? el.value.length).replace(/\D/g, '').length
  const v = docSo(el.value)
  model.value = v
  // Gán lại ngay: gõ chữ / số 0 đầu không làm model đổi thì Vue không vẽ lại ô.
  el.value = nhomSo(v)
  const c = viTriSauSo(el.value, soTruocConTro)
  el.setSelectionRange(c, c)
}
</script>

<template>
  <input type="text" inputmode="numeric" autocomplete="off" :value="hienThi" @input="nhap">
</template>
