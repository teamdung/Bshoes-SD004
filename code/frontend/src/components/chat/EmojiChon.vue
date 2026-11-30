<script setup>
// #211: bảng emoji nhỏ trong ô nhập chat (không dùng thư viện ngoài).
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { EMOJI } from '../../utils/chat'

const emit = defineEmits(['chon'])
const mo = ref(false)
const goc = ref(null)

function ngoai(e) { if (goc.value && !goc.value.contains(e.target)) mo.value = false }
onMounted(() => document.addEventListener('mousedown', ngoai))
onBeforeUnmount(() => document.removeEventListener('mousedown', ngoai))
</script>

<template>
  <div ref="goc" class="ec">
    <button type="button" class="nut-tron" :class="{ dang: mo }" title="Chọn biểu tượng cảm xúc" aria-label="Chọn biểu tượng cảm xúc"
            data-testid="emoji-mo" @click="mo = !mo">
      <i class="bi bi-emoji-smile"></i>
    </button>
    <div v-if="mo" class="ec-bang" role="listbox" aria-label="Biểu tượng cảm xúc" data-testid="emoji-bang">
      <button v-for="e in EMOJI" :key="e" type="button" class="ec-o" :aria-label="e" @click="emit('chon', e); mo = false">{{ e }}</button>
    </div>
  </div>
</template>

<style scoped>
.ec { position:relative; }
.ec-bang { position:absolute; bottom:44px; right:-8px; z-index:20; width:288px; max-height:220px; overflow-y:auto; padding:8px;
  background:#fff; border-radius:12px; box-shadow:0 8px 28px rgba(16,24,40,.22); display:grid; grid-template-columns:repeat(8, 1fr); gap:2px; }
.ec-o { border:none; background:none; font-size:22px; line-height:1; padding:5px 0; border-radius:8px; }
.ec-o:hover { background:#f0f2f5; }
.nut-tron { width:36px; height:36px; border:none; border-radius:50%; background:none; color:#0F52BA; font-size:20px;
  display:inline-flex; align-items:center; justify-content:center; }
.nut-tron:hover, .nut-tron.dang { background:#e7f0ff; }
</style>
