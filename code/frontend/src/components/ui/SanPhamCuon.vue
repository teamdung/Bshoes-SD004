<script setup>
// Hàng sản phẩm cuộn ngang (UC-AD-59): "Sản phẩm tương tự", "Thường được mua cùng",
// "Đã xem gần đây". Không có sản phẩm nào thì không hiện.
import { useRouter } from 'vue-router'
import { vnd } from '../../utils/format'
import { duongDanSanPham } from '../../utils/slug'

defineProps({
  tieuDe: { type: String, required: true },
  icon: { type: String, default: 'bi-grid' },
  ds: { type: Array, default: () => [] },     // [{ id, ten, thuongHieu, imageUrl, giaTu, giaDen, soDonMuaCung? }]
  xoaDuoc: { type: Boolean, default: false },  // hiện nút "Xóa" (đã xem gần đây)
})
const emit = defineEmits(['xoa'])
const router = useRouter()
const PLACEHOLDER = '/images/shoes/img_shoe_10001.png'
function mo(p) { router.push(duongDanSanPham(p)) }
function anhLoi(e) { if (!e.target.dataset.duPhong) { e.target.dataset.duPhong = '1'; e.target.src = PLACEHOLDER } }
</script>

<template>
  <section v-if="ds.length" class="spc" :aria-label="tieuDe">
    <div class="d-flex align-items-center mb-2">
      <h6 class="fw-bold mb-0"><i class="bi" :class="icon" style="color:#0B895A"></i> {{ tieuDe }}</h6>
      <button v-if="xoaDuoc" type="button" class="btn btn-sm btn-link ms-auto p-0 text-muted" @click="emit('xoa')">Xóa</button>
    </div>
    <div class="spc-row">
      <div v-for="p in ds" :key="p.id" class="spc-card" role="link" tabindex="0" @click="mo(p)" @keydown.enter="mo(p)">
        <div class="spc-thumb"><img :src="p.imageUrl || PLACEHOLDER" :alt="p.ten" loading="lazy" @error="anhLoi"></div>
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
.spc-thumb { aspect-ratio:1/1; background:#f7f9fb; display:flex; align-items:center; justify-content:center; }
.spc-thumb img { width:82%; height:82%; object-fit:contain; }
.spc-body { padding:8px 10px 10px; }
.spc-brand { font-size:11px; color:#9aa4b2; }
.spc-ten { font-size:13px; font-weight:600; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.spc-gia { color:#0B895A; font-weight:800; font-size:14px; }
</style>
