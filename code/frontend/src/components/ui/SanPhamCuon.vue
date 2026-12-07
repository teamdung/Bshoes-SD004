<script setup>
// Hàng sản phẩm cuộn ngang (UC-AD-59): "Sản phẩm tương tự", "Thường được mua cùng",
// "Đã xem gần đây". Không có sản phẩm nào thì không hiện.
import { useRouter } from 'vue-router'
import { vnd } from '../../utils/format'
import { duongDanSanPham } from '../../utils/slug'
import { ANH_MAC_DINH as PLACEHOLDER, anhDuPhong as anhLoi } from '../../utils/cuaHang'

defineProps({
  tieuDe: { type: String, required: true },
  icon: { type: String, default: 'bi-grid' },
  ds: { type: Array, default: () => [] },     // [{ id, ten, thuongHieu, imageUrl, giaTu, giaDen, soDonMuaCung? }]
  xoaDuoc: { type: Boolean, default: false },  // hiện nút "Xóa" (đã xem gần đây)
  nutGio: { type: Boolean, default: false },   // #180: nút thêm giỏ nhanh trên thẻ còn hàng (coTheMua)
})
const emit = defineEmits(['xoa', 'gio'])
const router = useRouter()
function mo(p) { router.push(duongDanSanPham(p)) }
</script>

<template>
  <section v-if="ds.length" class="spc" :aria-label="tieuDe">
    <div class="d-flex align-items-center mb-2">
      <h6 class="fw-bold mb-0"><i class="bi" :class="icon" style="color:#0F52BA"></i> {{ tieuDe }}</h6>
      <button v-if="xoaDuoc" type="button" class="btn btn-sm btn-link ms-auto p-0 text-muted" @click="emit('xoa')">Xóa</button>
    </div>
    <div class="spc-row">
      <div v-for="p in ds" :key="p.id" class="spc-card" role="link" tabindex="0" @click="mo(p)" data-enter-rieng @keydown.enter="mo(p)">
        <div class="spc-thumb">
          <button v-if="nutGio && p.coTheMua !== false" type="button" class="spc-gio" data-testid="cuon-gio" title="Thêm vào giỏ hàng"
                  :aria-label="`Thêm ${p.ten} vào giỏ hàng`" @click.stop="emit('gio', { idSanPham: p.id, ten: p.ten })" data-enter-rieng @keydown.enter.stop><i class="bi bi-cart-plus"></i></button>
          <img :src="p.imageUrl || PLACEHOLDER" :alt="p.ten" loading="lazy" @error="anhLoi">
        </div>
        <div class="spc-body">
          <div class="spc-brand">{{ p.thuongHieu }}</div>
          <div class="spc-ten" :title="p.ten">{{ p.ten }}</div>
          <div class="spc-gia" v-if="p.giaTu != null">
            <span v-if="p.giaDen != null && Number(p.giaDen) > Number(p.giaTu)" class="small fw-normal text-muted">Từ </span>{{ vnd(p.giaTu) }}
          </div>
          <div v-if="p.soDonMuaCung" class="small text-muted">{{ p.soDonMuaCung }} đơn mua cùng</div>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.spc-row { display:grid; grid-auto-flow:column; grid-auto-columns:minmax(150px, 180px); gap:12px; overflow-x:auto; padding-bottom:6px; }
.spc-card { background:#fff; border:1px solid #eef1f4; border-radius:12px; overflow:hidden; cursor:pointer; transition:.15s; min-width:0; }
.spc-card:hover, .spc-card:focus-visible { box-shadow:0 8px 20px rgba(16,24,40,.12); transform:translateY(-2px); outline:none; }
.spc-gio { position:absolute; top:6px; right:6px; z-index:2; color:#0F52BA; font-size:16px; border:none; background:rgba(255,255,255,.9); border-radius:50%; width:30px; height:30px; line-height:1; padding:0; }
.spc-gio:hover { background:#0F52BA; color:#fff; }
.spc-thumb { position:relative; aspect-ratio:1/1; background:#f7f9fb; display:flex; align-items:center; justify-content:center; }
.spc-thumb img { width:82%; height:82%; object-fit:contain; }
.spc-body { padding:8px 10px 10px; }
.spc-brand { font-size:11px; color:#9aa4b2; }
.spc-ten { font-size:13px; font-weight:600; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.spc-gia { color:#0F52BA; font-weight:800; font-size:14px; }
</style>
