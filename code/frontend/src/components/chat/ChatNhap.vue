<script setup>
// #211: ô nhập chat kiểu Messenger — nút gửi ảnh, ô "Aa" bo tròn tự giãn, emoji, nút gửi.
// Enter gửi, Shift+Enter xuống dòng; đang gõ tiếng Việt (bộ gõ đang ghép chữ) thì Enter không gửi.
import { ref, nextTick } from 'vue'
import EmojiChon from './EmojiChon.vue'
import { loiAnh } from '../../utils/chat'

const props = defineProps({
  dangGui: { type: Boolean, default: false },
  goiY: { type: String, default: 'Aa' },
  testid: { type: String, default: 'chat' },
  ganAnh: { type: Boolean, default: false },   // #245: ảnh chọn xong giữ lại gửi kèm chữ (thay vì gửi ngay)
})
const emit = defineEmits(['gui', 'gui-anh', 'loi'])
const nhap = ref('')
const o = ref(null)
const chonFile = ref(null)
const anh = ref(null)        // #245: { file, url } ảnh đang gắn kèm
function boAnh() { if (anh.value) URL.revokeObjectURL(anh.value.url); anh.value = null }

function gian() {
  const el = o.value
  if (!el) return
  el.style.height = 'auto'
  el.style.height = Math.min(el.scrollHeight, 120) + 'px'
}
function gui() {
  const s = nhap.value.trim()
  if ((!s && !anh.value) || props.dangGui) return
  emit('gui', s, () => { nhap.value = ''; boAnh(); nextTick(gian) }, anh.value?.file || null)
}
function phim(e) {
  if (e.key === 'Enter' && !e.shiftKey && !e.isComposing) { e.preventDefault(); gui() }
}
function themEmoji(em) {
  const el = o.value
  const s = nhap.value, a = el ? el.selectionStart : s.length, b = el ? el.selectionEnd : s.length
  nhap.value = s.slice(0, a) + em + s.slice(b)
  nextTick(() => { if (el) { el.focus(); el.selectionStart = el.selectionEnd = a + em.length } gian() })
}
function daChon(e) {
  const f = e.target.files?.[0]
  e.target.value = ''
  if (!f) return
  const loi = loiAnh(f)
  if (loi) { emit('loi', loi); return }
  if (props.ganAnh) { boAnh(); anh.value = { file: f, url: URL.createObjectURL(f) }; nextTick(() => o.value?.focus()); return }
  emit('gui-anh', f)
}
defineExpose({ focus: () => o.value?.focus(), datChu: (x) => { nhap.value = x; nextTick(gian) }, chonAnh: () => chonFile.value?.click() })
</script>

<template>
  <div v-if="anh" class="cn-gan" :data-testid="testid + '-gan-anh'">
    <img :src="anh.url" alt="Ảnh gửi kèm">
    <button type="button" class="cn-bo" aria-label="Bỏ ảnh" :disabled="dangGui" @click="boAnh"><i class="bi bi-x"></i></button>
  </div>
  <div class="cn">
    <button type="button" class="nut-tron" title="Gửi ảnh" aria-label="Gửi ảnh" :disabled="dangGui"
            :data-testid="testid + '-anh'" @click="chonFile.click()">
      <i class="bi bi-image"></i>
    </button>
    <input ref="chonFile" type="file" accept="image/jpeg,image/png,image/webp" class="d-none" :data-testid="testid + '-file'" @change="daChon">
    <div class="cn-o">
      <textarea ref="o" v-model="nhap" rows="1" maxlength="1000" :placeholder="goiY" :data-testid="testid + '-nhap'"
                @keydown="phim" @input="gian"></textarea>
      <EmojiChon @chon="themEmoji" />
    </div>
    <button type="button" class="nut-tron gui" :disabled="dangGui || (!nhap.trim() && !anh)" aria-label="Gửi" :data-testid="testid + '-gui'" @click="gui">
      <i class="bi bi-send-fill"></i>
    </button>
  </div>
</template>

<style scoped>
.cn-gan { position:relative; display:inline-block; margin:0 0 6px 42px; }
.cn-gan img { width:64px; height:64px; object-fit:cover; border-radius:10px; border:1px solid #e4e6eb; }
.cn-bo { position:absolute; top:-6px; right:-6px; width:22px; height:22px; border-radius:50%; border:none; background:rgba(0,0,0,.65); color:#fff; font-size:14px; padding:0; }
.cn { display:flex; align-items:flex-end; gap:6px; }
.cn-o { flex:1; display:flex; align-items:flex-end; background:#f0f2f5; border-radius:20px; padding:2px 2px 2px 14px; min-width:0; }
.cn-o textarea { flex:1; border:none; background:transparent; resize:none; outline:none; padding:8px 0; font-size:15px; line-height:20px;
  max-height:120px; min-width:0; }
.nut-tron { width:36px; height:36px; flex-shrink:0; border:none; border-radius:50%; background:none; color:#0F52BA; font-size:20px;
  display:inline-flex; align-items:center; justify-content:center; }
.nut-tron:hover:not(:disabled) { background:#e7f0ff; }
.nut-tron:disabled { color:#adb5bd; }
.nut-tron.gui { font-size:18px; }
</style>
