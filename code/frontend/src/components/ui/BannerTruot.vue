<script setup>
// Banner trượt trang chủ (UC-AD-72): tự chuyển 5 giây / slide, dừng khi rê chuột, mũi tên + hàng tab bên dưới
// (mobile: chấm tròn). Slide lấy từ utils/trangChu.js → slideTrangChu().
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'

const props = defineProps({
  slides: { type: Array, default: () => [] },
  khoangMs: { type: Number, default: 5000 },
})
const emit = defineEmits(['chon'])
const i = ref(0)
const dung = ref(false)
let hen = null

const n = computed(() => props.slides.length)
watch(n, v => { if (i.value >= v) i.value = 0 })
function den(k) { if (n.value) i.value = (k + n.value) % n.value }
function chay() {
  clearInterval(hen)
  if (window.matchMedia?.('(prefers-reduced-motion: reduce)').matches) return
  hen = setInterval(() => { if (!dung.value && !document.hidden) den(i.value + 1) }, props.khoangMs)
}
onMounted(chay)
onBeforeUnmount(() => clearInterval(hen))
function bamTab(k) { den(k); chay() }
</script>

<template>
  <div v-if="n" class="bt" @mouseenter="dung = true" @mouseleave="dung = false" @focusin="dung = true" @focusout="dung = false"
       role="region" aria-roledescription="carousel" aria-label="Chương trình nổi bật">
    <div class="bt-khung">
      <div class="bt-ray" :style="{ transform: `translateX(-${i * 100}%)` }">
        <div v-for="(s, k) in slides" :key="s.ma" class="bt-slide" :class="'m-' + s.mau" role="group" aria-roledescription="slide"
             :aria-label="`${k + 1} / ${n}: ${s.tab.ten}`" :aria-hidden="k !== i" :inert="k !== i || undefined">
          <div class="bt-chu">
            <span class="bt-nhan">{{ s.nhan }}</span>
            <h2 class="bt-tieu-de">{{ s.dong1 }}<br>{{ s.dong2 }} <span class="bt-manh">{{ s.nhanManh }}</span></h2>
            <p v-if="s.moTa" class="bt-mo-ta">{{ s.moTa }}</p>
            <button type="button" class="btn bt-nut" @click="emit('chon', s)">{{ s.nut }} <i class="bi bi-arrow-right"></i></button>
          </div>
          <div class="bt-anh"><img :src="s.img" :alt="s.tab.ten" loading="lazy"></div>
        </div>
      </div>
      <button type="button" class="bt-mui trai" aria-label="Slide trước" @click="bamTab(i - 1)"><i class="bi bi-chevron-left"></i></button>
      <button type="button" class="bt-mui phai" aria-label="Slide sau" @click="bamTab(i + 1)"><i class="bi bi-chevron-right"></i></button>
      <div class="bt-cham d-md-none">
        <button v-for="(s, k) in slides" :key="s.ma" type="button" :class="{ on: k === i }" :aria-label="s.tab.ten" @click="bamTab(k)"></button>
      </div>
    </div>
    <div class="bt-tabs d-none d-md-grid" :style="{ gridTemplateColumns: `repeat(${n}, 1fr)` }" role="tablist">
      <button v-for="(s, k) in slides" :key="s.ma" type="button" role="tab" :aria-selected="k === i" :class="{ on: k === i }" @click="bamTab(k)">
        <b>{{ s.tab.ten }}</b><span>{{ s.tab.phu }}</span>
      </button>
    </div>
  </div>
</template>

<style scoped>
.bt { background:#fff; border-radius:16px; overflow:hidden; box-shadow:0 18px 40px -18px rgba(4,20,60,.55); height:100%; display:flex; flex-direction:column; }
.bt-khung { position:relative; overflow:hidden; flex:1; min-height:300px; }
.bt-ray { display:flex; height:100%; transition:transform .6s cubic-bezier(.22,.61,.36,1); }
@media (prefers-reduced-motion: reduce) { .bt-ray { transition:none; } }
.bt-slide { flex:0 0 100%; display:flex; align-items:center; gap:12px; padding:28px 56px 28px 40px; position:relative; isolation:isolate; overflow:hidden; }
.bt-slide::before { content:""; position:absolute; inset:0; z-index:-1; background:var(--honeycomb-sang); background-size:42px 75px; opacity:.9; -webkit-mask-image:linear-gradient(90deg,transparent 35%,#000); mask-image:linear-gradient(90deg,transparent 35%,#000); }
.m-sapphire { color:#fff; background:radial-gradient(380px 260px at 80% 45%, rgba(46,111,214,.85), transparent 70%), linear-gradient(125deg,#0B3485,#0F52BA 60%,#1D63D0); }
.m-vang { color:#2B1F00; background:radial-gradient(360px 240px at 80% 45%, rgba(255,255,255,.65), transparent 70%), linear-gradient(125deg,#FFC21A,#F5B301 55%,#FFD666); }
.m-vang::before { background:var(--honeycomb); background-size:42px 75px; filter:brightness(.4); }
.m-troi { color:#0B3485; background:radial-gradient(360px 240px at 80% 45%, #fff, transparent 70%), linear-gradient(125deg,#DCE8FB,#EEF4FD 60%,#C9DBF7); }
.m-troi::before { background:var(--honeycomb); background-size:42px 75px; }
.m-dem { color:#fff; background:radial-gradient(360px 240px at 80% 45%, rgba(245,179,1,.28), transparent 70%), linear-gradient(125deg,#06173F,#0B3485 70%,#0F52BA); }
.bt-chu { flex:1; min-width:0; }
.bt-nhan { display:inline-block; font-size:11.5px; font-weight:700; letter-spacing:.08em; padding:5px 12px; border-radius:999px; margin-bottom:12px;
  background:rgba(245,179,1,.18); color:#FFD666; border:1px solid rgba(245,179,1,.45); max-width:100%; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.m-vang .bt-nhan { background:rgba(11,52,133,.12); color:#0B3485; border-color:rgba(11,52,133,.3); }
.m-troi .bt-nhan { background:#fff; color:#0F52BA; border-color:rgba(15,82,186,.25); }
.bt-tieu-de { font-size:clamp(22px,2.5vw,36px); font-weight:800; line-height:1.12; letter-spacing:-.02em; margin-bottom:10px; }
.bt-manh { color:#F5B301; }
.m-vang .bt-manh, .m-troi .bt-manh { color:#0F52BA; }
.bt-mo-ta { font-size:14px; opacity:.85; margin-bottom:16px; }
.bt-nut { background:#F5B301; color:#2B1F00; font-weight:700; border-radius:999px; padding:9px 22px; box-shadow:0 8px 20px -6px rgba(245,179,1,.7); }
.bt-nut:hover { background:#FFC21A; color:#2B1F00; }
.m-vang .bt-nut, .m-troi .bt-nut { background:#0F52BA; color:#fff; box-shadow:0 8px 20px -6px rgba(15,82,186,.6); }
.m-vang .bt-nut:hover, .m-troi .bt-nut:hover { background:#0B3485; color:#fff; }
.bt-anh { flex:none; overflow:hidden; width:clamp(140px,17vw,240px); aspect-ratio:1; border-radius:50%; background:#fff; padding:18px; display:flex; align-items:center; justify-content:center;
  border:6px solid rgba(255,255,255,.35); background-clip:padding-box; box-shadow:0 0 0 1px rgba(255,255,255,.5), 0 24px 40px -14px rgba(4,20,60,.55); }
.bt-anh img { width:100%; height:100%; object-fit:contain; }
.bt-mui { position:absolute; top:50%; transform:translateY(-50%); width:34px; height:52px; border:none; background:rgba(0,0,0,.18); color:#fff; font-size:18px; display:flex; align-items:center; justify-content:center; transition:background .15s; }
.bt-mui:hover { background:rgba(0,0,0,.35); }
.bt-mui.trai { left:0; border-radius:0 8px 8px 0; } .bt-mui.phai { right:0; border-radius:8px 0 0 8px; }
.bt-cham { position:absolute; bottom:10px; left:0; right:0; display:flex; justify-content:center; gap:6px; }
.bt-cham button { width:8px; height:8px; border-radius:99px; border:none; background:rgba(255,255,255,.55); padding:0; transition:width .2s; }
.bt-cham button.on { width:22px; background:#F5B301; }
.bt-tabs { display:grid; border-top:1px solid #E5E9EF; }
.bt-tabs button { border:none; background:#fff; padding:9px 8px; display:flex; flex-direction:column; gap:2px; text-align:center; font-size:12.5px; color:#374151; position:relative; min-width:0; }
.bt-tabs button + button { border-left:1px solid #EEF1F4; }
.bt-tabs b { font-weight:600; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.bt-tabs span { font-size:11.5px; color:#6B7280; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.bt-tabs button.on { background:#F3F7FE; color:#0F52BA; }
.bt-tabs button.on::before { content:""; position:absolute; top:-1px; left:0; right:0; height:3px; background:#F5B301; }
@media (max-width: 576px) {
  .bt-khung { min-height:250px; }
  .bt-slide { padding:20px 40px 34px 20px; }
  .bt-anh { width:118px; padding:12px; border-width:4px; }
  .bt-mo-ta { display:none; }
}
</style>
