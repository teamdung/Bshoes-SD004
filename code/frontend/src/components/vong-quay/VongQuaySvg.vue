<script setup>
// #230: vòng quay may mắn (SVG). Kết quả do server quyết định — component chỉ quay tới ô `viTri` server trả về.
// Dùng: <VongQuaySvg ref="w" :o="o" :khoa="!conLuot" @quay="bamQuay" />; trong bamQuay gọi API rồi await w.quayDen(viTri).
import { ref, computed } from 'vue'
import { duongO, gocGiua, gocDich, mauO, mauChu, ngatDong } from '../../utils/vongQuay'

const props = defineProps({
  o: { type: Array, default: () => [] },     // [{ id, ten, loai, mau }]
  khoa: { type: Boolean, default: false },   // hết lượt / chưa nhập SĐT
  kichThuoc: { type: Number, default: 320 },
})
const emit = defineEmits(['quay'])
const R = 150
const goc = ref(0)
const dangQuay = ref(false)
const THOI_GIAN = 5200
const n = computed(() => Math.max(1, props.o.length))
// #234: tên quà hiện đầy đủ, ngắt dòng theo từ (nhiều ô → chữ chạy dọc bán kính, mỗi dòng tối đa 13 ký tự)
const chu = computed(() => props.o.map(x => {
  const dong = ngatDong(x.ten, n.value > 4 ? 13 : 12)
  const co = dong.length >= 4 ? 9 : dong.length === 3 ? 10 : 11.5
  return { dong, co, lh: co * 1.15 }
}))

function quayDen(viTri) {
  dangQuay.value = true
  const lech = (Math.random() - 0.5) * 0.6
  goc.value = gocDich(goc.value, viTri, n.value, 6, lech)
  return new Promise(res => setTimeout(() => { dangQuay.value = false; res() }, THOI_GIAN + 150))
}
function bam() { if (!props.khoa && !dangQuay.value && props.o.length) emit('quay') }
defineExpose({ quayDen, dangQuay })
</script>

<template>
  <div class="vq" :style="{ width: kichThuoc + 'px', height: kichThuoc + 'px' }">
    <div class="vq-kim" aria-hidden="true"></div>
    <svg viewBox="-170 -170 340 340" class="vq-svg" role="img" aria-label="Vòng quay may mắn">
      <circle r="166" fill="#B71C1C" />
      <circle r="158" fill="#FFD54F" />
      <g class="vq-banh" :style="{ transform: `rotate(${goc}deg)`, transition: dangQuay ? `transform ${THOI_GIAN}ms cubic-bezier(.12,.67,.12,1)` : 'none' }">
        <g v-for="(x, i) in o" :key="x.id" :data-testid="'vq-o-' + i">
          <path :d="duongO(i, n, R)" :fill="mauO(x, i)" stroke="#fff" stroke-width="2" />
          <text :transform="`rotate(${gocGiua(i, n)}) translate(0 ${-R * 0.62}) rotate(${n > 4 ? 90 : 0})`" text-anchor="middle"
                :fill="mauChu(mauO(x, i))" :font-size="chu[i].co" font-weight="700" :data-testid="'vq-chu-' + i">
            <tspan v-for="(d, k) in chu[i].dong" :key="k" x="0" dominant-baseline="middle"
                   :dy="k === 0 ? -(chu[i].dong.length - 1) / 2 * chu[i].lh : chu[i].lh">{{ d }}</tspan>
          </text>
        </g>
      </g>
      <g v-for="k in 16" :key="'d' + k" :transform="`rotate(${k * 22.5})`"><circle cy="-162" r="3" :fill="k % 2 ? '#fff' : '#FFF59D'" /></g>
    </svg>
    <button type="button" class="vq-nut" :style="{ fontSize: Math.round(kichThuoc * 0.052) + 'px' }" :disabled="khoa || dangQuay || !o.length" data-testid="vq-quay" @click="bam">
      {{ dangQuay ? '...' : 'QUAY' }}
    </button>
  </div>
</template>

<style scoped>
.vq { position:relative; margin:0 auto; }
.vq-svg { width:100%; height:100%; filter:drop-shadow(0 6px 14px rgba(183,28,28,.35)); }
.vq-banh { transform-origin:0 0; }
.vq-kim { position:absolute; left:50%; top:-6px; transform:translateX(-50%); width:0; height:0; z-index:2;
  border-left:16px solid transparent; border-right:16px solid transparent; border-top:30px solid #B71C1C; filter:drop-shadow(0 2px 2px rgba(0,0,0,.3)); }
.vq-nut { position:absolute; left:50%; top:50%; transform:translate(-50%, -50%); width:22%; height:22%; border-radius:50%;
  border:4px solid #FFD54F; background:radial-gradient(circle at 35% 30%, #EF5350, #B71C1C); color:#fff; font-weight:800; white-space:nowrap; padding:0; letter-spacing:.5px;
  box-shadow:0 3px 10px rgba(0,0,0,.35); cursor:pointer; transition:transform .15s; }
.vq-nut:hover:not(:disabled) { transform:translate(-50%, -50%) scale(1.06); }
.vq-nut:disabled { filter:grayscale(.6); cursor:not-allowed; }
</style>
