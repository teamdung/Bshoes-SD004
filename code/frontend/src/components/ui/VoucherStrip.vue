<script setup>
// Dải mã giảm giá ở trang chủ / chi tiết (UC-AD-54): mỗi mã hiện điều kiện, nút "Lưu" vào ví.
// Chưa đăng nhập bấm "Lưu" thì chuyển sang đăng nhập rồi quay lại.
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { gioHangApi } from '../../api/gioHang'
import { useCustomerAuth } from '../../composables/useCustomerAuth'
import { useViVoucher } from '../../composables/useViVoucher'
import { useToast } from '../../composables/useToast'
import { moTaPhieu, dieuKienPhieu, laFreeship } from '../../utils/voucher'
import { vnd } from '../../utils/format'

const props = defineProps({
  toiDa: { type: Number, default: 8 },
})
const router = useRouter()
const { canDangNhap } = useCustomerAuth()
const { daLuu, luu } = useViVoucher()
const { notify } = useToast()

const ds = ref([])
onMounted(async () => {
  try { ds.value = (await gioHangApi.dsPhieu()) || [] } catch { ds.value = [] }
})
const dsHien = computed(() => ds.value.filter(p => p.conHieuLuc).slice(0, props.toiDa))
const dangLuu = ref(null)

function tieuDe(p) {
  if (laFreeship(p)) return Number(p.giaTri) > 0 ? `Freeship ${vnd(p.giaTri)}` : 'Freeship'
  return Number(p.loai) === 0 ? `Giảm ${Number(p.giaTri)}%` : `Giảm ${vnd(p.giaTri)}`
}

async function bamLuu(p) {
  if (!canDangNhap(router)) return
  dangLuu.value = p.id
  try {
    await luu(p.id)
    notify(`Đã lưu mã ${p.ma} vào ví voucher`, 'success')
  } catch (e) {
    notify(e?.response?.data?.message || 'Không lưu được mã, thử lại sau', 'warning')
  } finally {
    dangLuu.value = null
  }
}
</script>

<template>
  <section v-if="dsHien.length" class="vs" aria-label="Mã giảm giá">
    <div class="d-flex align-items-center mb-2">
      <h6 class="fw-bold mb-0"><i class="bi bi-ticket-perforated" style="color:#0B895A"></i> Mã giảm giá</h6>
      <router-link :to="{ path: '/tai-khoan', query: { tab: 'vi-voucher' } }" class="ms-auto small">Ví voucher của tôi</router-link>
    </div>
    <div class="vs-row">
      <div v-for="p in dsHien" :key="p.id" class="vs-card" :class="{ ship: laFreeship(p) }">
        <div class="vs-stub">
          <i class="bi" :class="laFreeship(p) ? 'bi-truck' : 'bi-percent'"></i>
        </div>
        <div class="vs-body">
          <div class="vs-title">{{ tieuDe(p) }}</div>
          <div class="vs-ma" :title="moTaPhieu(p)">{{ p.ma }} · {{ p.ten }}</div>
          <div class="vs-dk">{{ dieuKienPhieu(p).join(' · ') }}</div>
          <button v-if="daLuu(p.id)" type="button" class="btn btn-sm btn-light vs-btn" disabled>
            <i class="bi bi-check2"></i> Đã lưu
          </button>
          <button v-else type="button" class="btn btn-sm btn-success vs-btn" :disabled="dangLuu === p.id" @click="bamLuu(p)">
            Lưu
          </button>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.vs-row { display:grid; grid-auto-flow:column; grid-auto-columns:minmax(260px, 290px); gap:12px; overflow-x:auto; padding-bottom:6px; }
.vs-card { display:flex; background:#fff; border:1px solid #d3eadf; border-radius:10px; overflow:hidden; min-width:0; }
.vs-stub { flex:none; width:58px; display:flex; align-items:center; justify-content:center; background:#0B895A; color:#fff; font-size:22px;
  -webkit-mask: radial-gradient(circle 6px at right 0 top 50%, transparent 98%, #000); mask: radial-gradient(circle 6px at right 0 top 50%, transparent 98%, #000); }
.vs-card.ship { border-color:#c5e3ef; }
.vs-card.ship .vs-stub { background:#1c7ed6; }
.vs-body { padding:8px 10px; min-width:0; flex:1; display:flex; flex-direction:column; }
.vs-title { font-weight:800; font-size:15px; }
.vs-ma { font-size:12px; color:#4b5563; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.vs-dk { font-size:11px; color:#6b7280; margin:2px 0 6px; }
.vs-btn { align-self:flex-end; margin-top:auto; min-width:76px; }
</style>
