<script setup>
// #172: ô chọn nhiều dạng thẻ (màu sắc, kích cỡ): gõ để tìm, bấm để thêm, × để bỏ.
import { ref, computed } from 'vue'

const chon = defineModel({ type: Array, default: () => [] })
const props = defineProps({
  luaChon: { type: Array, default: () => [] },
  placeholder: { type: String, default: 'Tìm và chọn' },
  khoa: { type: Array, default: () => [] },   // giá trị không bỏ được (biến thể đã lưu)
})
const tim = ref('')
const mo = ref(false)
const goiY = computed(() => {
  const k = tim.value.trim().toLowerCase()
  return [...new Set(props.luaChon)].filter(x => !chon.value.includes(x) && (!k || String(x).toLowerCase().includes(k))).slice(0, 50)
})
function them(x) { chon.value = [...chon.value, x]; tim.value = '' }
function bo(x) { if (!props.khoa.includes(x)) chon.value = chon.value.filter(y => y !== x) }
function enter() { if (goiY.value.length) them(goiY.value[0]) }
function xoaLui() { if (!tim.value && chon.value.length) bo(chon.value[chon.value.length - 1]) }
</script>

<template>
  <div class="cn" :class="{ mo }" @focusout="e => { if (!e.currentTarget.contains(e.relatedTarget)) mo = false }">
    <div class="cn-o form-control" @click="$refs.o.focus()">
      <span v-for="x in chon" :key="x" class="cn-the">
        {{ x }}<button v-if="!khoa.includes(x)" type="button" class="cn-x" :aria-label="`Bỏ ${x}`" @click.stop="bo(x)">×</button>
      </span>
      <input ref="o" v-model="tim" class="cn-nhap" :placeholder="chon.length ? '' : placeholder"
             @focus="mo = true" data-enter-rieng @keydown.enter.prevent="enter" @keydown.backspace="xoaLui" @keydown.esc="mo = false">
    </div>
    <ul v-if="mo && goiY.length" class="cn-ds">
      <li v-for="x in goiY" :key="x"><button type="button" class="cn-muc" @mousedown.prevent="them(x)">{{ x }}</button></li>
    </ul>
  </div>
</template>

<style scoped>
.cn { position: relative; }
.cn-o { display: flex; flex-wrap: wrap; gap: 6px; align-items: center; min-height: 38px; cursor: text; padding: 4px 8px; }
.cn-the { display: inline-flex; align-items: center; gap: 4px; background: #E8F0FC; color: #0B3E8F; border-radius: 6px; padding: 2px 8px; font-size: 13px; font-weight: 600; }
.cn-x { border: 0; background: none; color: inherit; padding: 0 2px; line-height: 1; font-size: 15px; }
.cn-nhap { border: 0; outline: 0; flex: 1; min-width: 120px; font-size: 14px; padding: 2px 0; }
.cn-ds { position: absolute; left: 0; right: 0; top: calc(100% + 2px); z-index: 30; max-height: 240px; overflow: auto; list-style: none; margin: 0; padding: 4px;
  background: #fff; border: 1px solid var(--c-border); border-radius: 8px; box-shadow: 0 8px 24px rgba(0,0,0,.12); }
.cn-muc { width: 100%; text-align: left; border: 0; background: none; padding: 6px 10px; border-radius: 6px; font-size: 14px; }
.cn-muc:hover { background: #F1F5F9; }
</style>
