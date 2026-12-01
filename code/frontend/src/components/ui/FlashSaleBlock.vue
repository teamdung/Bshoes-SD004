<script setup>
// Khối Flash Sale trang chủ (UC-AD-55): dữ liệu thật từ chương trình giảm giá đang / sắp chạy,
// đồng hồ đếm ngược theo giờ server, giá gốc gạch ngang, % giảm, thanh "đã bán / còn suất".
// Hết giờ hoặc tới giờ mở bán thì báo cho trang cha (`doi-gio`) để tải lại giá — không cần F5.
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { vnd } from '../../utils/format'
import { trangThaiCt, conLaiMs, nhanDemNguoc, lechGio, tienDo, conMuaDuoc } from '../../utils/flashSale'
import { duongDanSanPham } from '../../utils/slug'
import { ANH_MAC_DINH as PLACEHOLDER, anhDuPhong as anhLoi } from '../../utils/cuaHang'

const props = defineProps({
  duLieu: { type: Object, default: null },   // FlashSaleDto: { gioServer, chuongTrinh: [...] }
})
const emit = defineEmits(['doi-gio', 'gio'])
const router = useRouter()

const lech = ref(0)
const now = ref(Date.now())
let timer = null
watch(() => props.duLieu, d => { lech.value = lechGio(d?.gioServer) }, { immediate: true })

// Chỉ giữ chương trình chưa kết thúc theo đồng hồ hiện tại.
const ds = computed(() => (props.duLieu?.chuongTrinh || []).filter(ct => trangThaiCt(ct, now.value) !== 'het'))
const chon = ref(null)
const ct = computed(() => ds.value.find(x => x.id === chon.value) || ds.value[0] || null)
const tt = computed(() => ct.value ? trangThaiCt(ct.value, now.value) : 'het')
const dem = computed(() => ct.value ? nhanDemNguoc(conLaiMs(ct.value, now.value)) : '')

// Mỗi giây: cập nhật đồng hồ; chương trình nào vừa đổi trạng thái thì báo trang cha.
let truoc = ''
function tick() {
  now.value = Date.now() + lech.value
  const dau = (props.duLieu?.chuongTrinh || []).map(x => `${x.id}:${trangThaiCt(x, now.value)}`).join('|')
  if (truoc && dau !== truoc) emit('doi-gio')
  truoc = dau
}
onMounted(() => { tick(); timer = setInterval(tick, 1000) })
onBeforeUnmount(() => clearInterval(timer))

function moChiTiet(h) { if (h.idSanPham) router.push(duongDanSanPham(h)) }
</script>

<template>
  <section v-if="ct" id="flash-sale" class="fs sec p-3 p-md-4 mb-4" aria-labelledby="fs-title">
    <div class="fs-head d-flex align-items-center gap-2 flex-wrap mb-3">
      <h5 id="fs-title" class="fs-title mb-0"><i class="bi bi-lightning-charge-fill"></i> FLASH SALE</h5>
      <div class="fs-clock" role="timer" aria-live="off">
        <span class="small">{{ tt === 'sap' ? 'Bắt đầu sau' : 'Kết thúc sau' }}</span>
        <b class="fs-time">{{ dem }}</b>
      </div>
      <div v-if="ds.length > 1" class="fs-tabs ms-md-auto d-flex gap-1 flex-wrap" role="tablist">
        <button v-for="x in ds" :key="x.id" type="button" role="tab" :aria-selected="x.id === ct.id"
                class="fs-tab" :class="{ on: x.id === ct.id }" @click="chon = x.id">
          {{ x.ten }}<small v-if="trangThaiCt(x, now) === 'sap'"> · sắp diễn ra</small>
        </button>
      </div>
    </div>
    <div class="fs-name small text-muted mb-2">{{ ct.ten }}<template v-if="ct.phanTramToiDa"> · giảm đến <b class="text-danger">{{ ct.phanTramToiDa }}%</b></template></div>

    <div class="fs-row">
      <div v-for="h in ct.hang" :key="h.idSanPhamChiTiet" class="fs-card" :class="{ het: !conMuaDuoc(h) }"
           role="link" tabindex="0" @click="moChiTiet(h)" data-enter-rieng @keydown.enter="moChiTiet(h)">
        <div class="fs-thumb">
          <span class="fs-off" v-if="h.phanTram">-{{ h.phanTram }}%</span>
          <!-- #180: thẻ flash sale là đúng 1 biến thể → thêm thẳng biến thể đó -->
          <button v-if="conMuaDuoc(h) && h.idSanPham" type="button" class="fs-gio" data-testid="fs-gio" title="Thêm vào giỏ hàng"
                  :aria-label="`Thêm ${h.ten} ${[h.mau, h.size].filter(Boolean).join(' ')} vào giỏ hàng`"
                  @click.stop="emit('gio', { idSanPham: h.idSanPham, ten: h.ten, idSanPhamChiTiet: h.idSanPhamChiTiet })" data-enter-rieng @keydown.enter.stop><i class="bi bi-cart-plus"></i></button>
          <img :src="h.imageUrl || PLACEHOLDER" :alt="`${h.ten} ${h.mau || ''}`" loading="lazy" @error="anhLoi">
          <span v-if="!conMuaDuoc(h)" class="fs-het">{{ h.conLai === 0 ? 'HẾT SUẤT' : 'HẾT HÀNG' }}</span>
        </div>
        <div class="fs-body">
          <div class="fs-ten" :title="h.ten">{{ h.ten }}</div>
          <div class="small text-muted">{{ [h.mau, h.size && 'size ' + h.size].filter(Boolean).join(' · ') }}</div>
          <div class="d-flex align-items-baseline gap-2 flex-wrap">
            <span class="fs-gia">{{ vnd(conMuaDuoc(h) ? h.giaSauGiam : h.giaGoc) }}</span>
            <span v-if="conMuaDuoc(h)" class="fs-goc">{{ vnd(h.giaGoc) }}</span>
          </div>
          <div class="fs-bar mt-1" v-if="tienDo(h.daBan, h.gioiHan) != null" :aria-label="`Đã bán ${h.daBan} trên ${h.gioiHan} suất`">
            <span :style="{ width: Math.max(8, tienDo(h.daBan, h.gioiHan)) + '%' }"></span>
            <em>{{ h.conLai > 0 ? `Đã bán ${h.daBan} · còn ${h.conLai} suất` : 'Đã hết suất' }}</em>
          </div>
          <div v-else class="small text-muted mt-1">Đã bán {{ h.daBan }}</div>
        </div>
      </div>
    </div>
    <p v-if="tt === 'sap'" class="small text-muted mt-2 mb-0">Giá flash sale áp dụng khi chương trình bắt đầu.</p>
  </section>
</template>

<style scoped>
.fs { border:1.5px solid #ffd2c2; background:linear-gradient(180deg,rgba(255,244,239,.94),rgba(255,255,255,.86) 120px); backdrop-filter:blur(3px); -webkit-backdrop-filter:blur(3px); }
.fs-title { color:#e5484d; font-weight:800; letter-spacing:.5px; }
.fs-clock { display:flex; align-items:center; gap:6px; color:#374151; }
.fs-time { background:#1f2933; color:#fff; border-radius:6px; padding:2px 8px; font-variant-numeric:tabular-nums; }
.fs-tab { border:1px solid #f3c2b3; background:#fff; color:#b42318; border-radius:999px; padding:3px 12px; font-size:12.5px; font-weight:600; }
.fs-tab.on { background:#e5484d; border-color:#e5484d; color:#fff; }
.fs-row { display:grid; grid-auto-flow:column; grid-auto-columns:minmax(170px, 200px); gap:12px; overflow-x:auto; padding-bottom:6px; }
.fs-card { background:#fff; border:1px solid #f1e3dd; border-radius:12px; overflow:hidden; cursor:pointer; transition:.15s; min-width:0; }
.fs-card:hover, .fs-card:focus-visible { box-shadow:0 8px 20px rgba(229,72,77,.15); transform:translateY(-2px); outline:none; }
.fs-thumb { position:relative; aspect-ratio:1/1; background:#f7f9fb; display:flex; align-items:center; justify-content:center; }
.fs-thumb img { width:82%; height:82%; object-fit:contain; }
.fs-gio { position:absolute; top:6px; right:6px; z-index:2; color:#e5484d; font-size:16px; border:none; background:rgba(255,255,255,.9); border-radius:50%; width:30px; height:30px; line-height:1; padding:0; }
.fs-gio:hover { background:#e5484d; color:#fff; }
.fs-off { position:absolute; top:8px; left:8px; background:#e5484d; color:#fff; font-size:12px; font-weight:800; padding:2px 7px; border-radius:6px; }
.fs-het { position:absolute; inset:auto 0 0 0; background:rgba(31,41,51,.78); color:#fff; font-size:12px; font-weight:700; text-align:center; padding:4px; }
.fs-card.het img { filter:grayscale(.8); opacity:.7; }
.fs-body { padding:8px 10px 10px; }
.fs-ten { font-size:13.5px; font-weight:600; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.fs-gia { color:#e5484d; font-weight:800; font-size:15px; }
.fs-goc { color:#9aa4b2; text-decoration:line-through; font-size:12px; }
.fs-bar { position:relative; height:18px; background:#ffe1d6; border-radius:999px; overflow:hidden; }
.fs-bar span { position:absolute; inset:0 auto 0 0; background:linear-gradient(90deg,#ff8a5b,#e5484d); border-radius:999px; }
.fs-bar em { position:relative; display:block; text-align:center; font-style:normal; font-size:11px; font-weight:700; color:#fff; line-height:18px; text-shadow:0 1px 1px rgba(0,0,0,.25); }
</style>
