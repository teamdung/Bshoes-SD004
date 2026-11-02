<script setup>
// M-20 /doi-tra/:ma — khách theo dõi một yêu cầu trả hàng / bảo hành (UC-DT-02).
// Xác thực bằng mã phiếu + SĐT trên hóa đơn; SĐT lấy sẵn từ lần tra cứu trước.
import BrandLogo from '../components/ui/BrandLogo.vue'
import StoreFooter from '../components/ui/StoreFooter.vue'
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import ToastHost from '../components/ui/ToastHost.vue'
import PhieuTraHangCard from '../components/ui/PhieuTraHangCard.vue'
import { traHangKhachApi } from '../api/traHang'

const route = useRoute()
const PHONE_KEY = 'bshoes_sdt'
const sdt = ref(localStorage.getItem(PHONE_KEY) || '')
const phieu = ref(null)
const loi = ref('')
const dangTai = ref(false)

async function tai() {
  if (!/^0\d{8,10}$/.test(sdt.value.replace(/\D/g, ''))) { loi.value = 'Nhập số điện thoại mua hàng.'; return }
  loi.value = ''
  dangTai.value = true
  try {
    phieu.value = await traHangKhachApi.chiTiet(route.params.ma, sdt.value.trim())
    localStorage.setItem(PHONE_KEY, sdt.value.trim())
  } catch (e) {
    phieu.value = null
    loi.value = e?.response?.data?.message || 'Không tải được yêu cầu.'
  } finally {
    dangTai.value = false
  }
}

onMounted(() => { if (sdt.value) tai() })
</script>

<template>
  <div class="store">
    <ToastHost />
    <header class="shop-head py-3"><div class="container d-flex align-items-center gap-4">
      <router-link to="/home" class="brand text-nowrap"><BrandLogo :size="36" /></router-link>
      <div class="flex-grow-1"></div>
      <router-link to="/doi-tra" class="btn btn-sm btn-outline-primary"><i class="bi bi-arrow-left"></i> Đổi trả &amp; bảo hành</router-link>
    </div></header>

    <div class="container py-4" style="max-width:760px">
      <h5 class="fw-bold mb-3">Theo dõi yêu cầu {{ route.params.ma }}</h5>

      <div v-if="!phieu" class="sec p-3 mb-3">
        <label class="lbl">Số điện thoại mua hàng</label>
        <div class="input-group input-group-sm" style="max-width:360px">
          <input class="form-control" v-model="sdt" placeholder="09xxxxxxxx" @keyup.enter="tai">
          <button class="btn btn-primary" :disabled="dangTai" @click="tai">
            <i class="bi bi-search"></i> {{ dangTai ? 'Đang tải...' : 'Xem' }}
          </button>
        </div>
        <div class="alert alert-danger py-1 px-2 small mt-2 mb-0" v-if="loi">{{ loi }}</div>
      </div>

      <template v-else>
        <PhieuTraHangCard :phieu="phieu" />
        <div class="text-end mt-2">
          <button class="btn btn-sm btn-outline-secondary" :disabled="dangTai" @click="tai">
            <i class="bi bi-arrow-clockwise"></i> Làm mới
          </button>
        </div>
      </template>
    </div>
    <StoreFooter />
  </div>
</template>

<style scoped>
.store { background: var(--bg-store); min-height:100vh; }
.store a { text-decoration:none; }
.shop-head { background:#fff; border-bottom:1px solid #e5e9ef; }
.brand { color:#0F52BA; font-weight:800; font-size:24px; }
.sec { background:rgba(255,255,255,.86); backdrop-filter:blur(3px); -webkit-backdrop-filter:blur(3px); border-radius:12px; box-shadow:0 1px 2px rgba(16,24,40,.06); }
.lbl { font-size:12px; font-weight:600; color:#6b7280; margin-bottom:2px; }
</style>
