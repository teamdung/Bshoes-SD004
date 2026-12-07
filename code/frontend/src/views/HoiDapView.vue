<script setup>
// /hoi-dap — Hỏi đáp thường gặp (UC-AD-61). Câu trả lời dựng từ tham số chính sách (UC-AD-48)
// nên đổi hạn đổi trả / phí ship / tỉ lệ cọc ở hệ thống thì trang này tự đổi theo.
import BrandLogo from '../components/ui/BrandLogo.vue'
import { ref, computed } from 'vue'
import { useRoute } from 'vue-router'
import StoreFooter from '../components/ui/StoreFooter.vue'
import { useChinhSach } from '../composables/useChinhSach'
import { useHoTro } from '../composables/useHoTro'
import { hoiDap, locHoiDap, kenhHoTro } from '../utils/hoTro'

const route = useRoute()
const { chinhSach } = useChinhSach()
const { hoTro } = useHoTro()
const kw = ref('')
const chuDe = ref(route.query.chu_de || '')
const ds = computed(() => locHoiDap(hoiDap(chinhSach.value), kw.value).filter(c => !chuDe.value || c.ma === chuDe.value || kw.value))
const tatCa = computed(() => hoiDap(chinhSach.value))
const kenh = computed(() => kenhHoTro(hoTro.value))
const moCau = ref(new Set())
function batTat(id) {
  const s = new Set(moCau.value)
  s.has(id) ? s.delete(id) : s.add(id)
  moCau.value = s
}
</script>

<template>
  <div class="store">
    <header class="shop-head py-3"><div class="container d-flex align-items-center gap-4">
      <router-link to="/home" class="brand text-nowrap"><BrandLogo :size="36" /></router-link>
      <div class="flex-grow-1"></div>
      <router-link to="/home" class="btn btn-sm btn-outline-primary"><i class="bi bi-arrow-left"></i> Tiếp tục mua sắm</router-link>
    </div></header>

    <div class="container py-4" style="max-width:900px">
      <h4 class="fw-bold mb-1">Hỏi đáp thường gặp</h4>
      <p class="text-muted small mb-3">Không thấy câu trả lời? Liên hệ ngay qua các kênh bên dưới.</p>
      <input v-model="kw" class="form-control mb-3" placeholder="Tìm câu hỏi: size, giao hàng, đổi trả, cọc..." aria-label="Tìm câu hỏi">
      <div class="hd-chu-de mb-3" role="group" aria-label="Chủ đề">
        <button type="button" class="btn btn-sm" :class="!chuDe ? 'btn-primary' : 'btn-outline-secondary'" @click="chuDe = ''">Tất cả</button>
        <button v-for="c in tatCa" :key="c.ma" type="button" class="btn btn-sm" :class="chuDe === c.ma ? 'btn-primary' : 'btn-outline-secondary'"
                @click="chuDe = c.ma"><i class="bi" :class="c.icon"></i> {{ c.ten }}</button>
      </div>

      <div v-if="!ds.length" class="sec p-4 text-center text-muted">Không tìm thấy câu hỏi phù hợp.</div>
      <section v-for="c in ds" :key="c.ma" class="sec p-3 mb-3" :id="`hd-${c.ma}`">
        <h6 class="fw-bold mb-2"><i class="bi" :class="c.icon" style="color:#0F52BA"></i> {{ c.ten }}</h6>
        <div v-for="(q, i) in c.cau" :key="i" class="hd-cau">
          <button type="button" class="hd-hoi" :aria-expanded="moCau.has(`${c.ma}-${i}`) || !!kw" @click="batTat(`${c.ma}-${i}`)">
            <span>{{ q.hoi }}</span>
            <i class="bi" :class="moCau.has(`${c.ma}-${i}`) || kw ? 'bi-chevron-up' : 'bi-chevron-down'"></i>
          </button>
          <div v-if="moCau.has(`${c.ma}-${i}`) || kw" class="hd-dap">
            {{ q.dap }}
            <router-link v-if="q.link" :to="q.link.to" class="d-inline-block ms-1">{{ q.link.nhan }} →</router-link>
          </div>
        </div>
      </section>

      <div v-if="kenh.length" class="sec p-3 text-center">
        <div class="fw-semibold mb-2">Cần tư vấn thêm?</div>
        <div class="d-flex flex-wrap gap-2 justify-content-center">
          <a v-for="k in kenh" :key="k.ma" :href="k.href" class="btn btn-outline-primary btn-sm"
             :target="k.ngoai ? '_blank' : null" :rel="k.ngoai ? 'noopener noreferrer' : null"><i class="bi" :class="k.icon"></i> {{ k.nhan }}</a>
        </div>
      </div>
    </div>
    <StoreFooter />
  </div>
</template>

<style scoped>
.store { background: var(--bg-store); min-height:100vh; }
.shop-head { background:#fff; border-bottom:1px solid #e5e9ef; }
.brand { color:#0F52BA; font-weight:800; font-size:24px; text-decoration:none; }
.sec { background:rgba(255,255,255,.86); backdrop-filter:blur(3px); -webkit-backdrop-filter:blur(3px); border-radius:12px; box-shadow:0 1px 2px rgba(16,24,40,.06); }
.hd-chu-de { display:flex; flex-wrap:wrap; gap:6px; }
.hd-cau { border-top:1px solid #f0f2f5; }
.hd-hoi { width:100%; display:flex; justify-content:space-between; align-items:center; gap:12px; background:none; border:none; padding:10px 2px; text-align:left; font-weight:600; font-size:14.5px; }
.hd-dap { padding:0 2px 12px; color:#4b5563; font-size:14px; line-height:1.6; }
</style>
