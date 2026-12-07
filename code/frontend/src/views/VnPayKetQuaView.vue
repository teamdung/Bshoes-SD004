<script setup>
// UC-AD-49: VNPay chuyển khách về đây kèm query vnp_*. Server kiểm chữ ký và xác nhận đơn
// (cùng xử lý với IPN, gọi lại nhiều lần không cộng tiền 2 lần), màn chỉ hiện kết quả.
import BrandLogo from '../components/ui/BrandLogo.vue'
import StoreFooter from '../components/ui/StoreFooter.vue'
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { gioHangApi } from '../api/gioHang'
import { useToast } from '../composables/useToast'
import ToastHost from '../components/ui/ToastHost.vue'

const route = useRoute()
const router = useRouter()
const { notify } = useToast()
const dangTai = ref(true)
const kq = ref(null)
const loi = ref('')
const sdt = () => localStorage.getItem('bshoes_sdt') || ''

onMounted(async () => {
  try {
    kq.value = await gioHangApi.vnpayKetQua({ ...route.query })
  } catch (e) {
    loi.value = e?.response?.data?.message || 'Không kiểm tra được kết quả thanh toán.'
  } finally {
    dangTai.value = false
  }
})

async function thanhToanLai() {
  try {
    const { url } = await gioHangApi.vnpayThanhToan(kq.value.idHoaDon, sdt())
    window.location.assign(url)
  } catch (e) {
    notify(e?.response?.data?.message || 'Không mở được cổng VNPay.', 'warning')
  }
}
async function doiCod() {
  try {
    await gioHangApi.vnpayDoiCod(kq.value.idHoaDon, sdt())
    notify(`${kq.value.ma}: đã đổi sang thanh toán khi nhận hàng`, 'success')
    kq.value = { ...kq.value, doiCod: true }
  } catch (e) {
    notify(e?.response?.data?.message || 'Không đổi được hình thức thanh toán.', 'warning')
  }
}
</script>

<template>
  <div class="vnp-page">
    <ToastHost />
    <header class="vnp-head"><div class="container py-3">
      <router-link to="/home" class="brand"><BrandLogo :size="36" /></router-link>
    </div></header>
    <div class="container py-5" style="max-width: 560px">
      <div class="card p-4 text-center">
        <div v-if="dangTai" class="text-muted">Đang kiểm tra kết quả thanh toán...</div>
        <template v-else-if="loi">
          <i class="bi bi-x-circle-fill text-danger" style="font-size:44px"></i>
          <h5 class="fw-bold mt-2">Không xác nhận được thanh toán</h5>
          <p class="text-muted small">{{ loi }}</p>
          <router-link to="/gio-hang" class="btn btn-outline-secondary">Về giỏ hàng</router-link>
        </template>
        <template v-else-if="kq.daThanhToan">
          <i class="bi bi-check-circle-fill" style="font-size:44px;color:#0F52BA"></i>
          <h5 class="fw-bold mt-2">Thanh toán VNPay thành công</h5>
          <p class="text-muted">Đơn <b style="color:#0F52BA">{{ kq.ma }}</b> đã được thanh toán, cửa hàng sẽ sớm giao hàng.</p>
          <div><router-link to="/gio-hang" class="btn btn-primary px-4 me-2">Xem đơn của tôi</router-link>
            <button class="btn btn-outline-secondary px-4" @click="router.push('/home')">Mua tiếp</button></div>
        </template>
        <template v-else-if="kq.doiCod">
          <i class="bi bi-truck" style="font-size:44px;color:#0F52BA"></i>
          <h5 class="fw-bold mt-2">Đã đổi sang thanh toán khi nhận hàng</h5>
          <p class="text-muted">Đơn <b>{{ kq.ma }}</b> sẽ thu tiền khi giao.</p>
          <router-link to="/home" class="btn btn-outline-secondary px-4">Mua tiếp</router-link>
        </template>
        <template v-else>
          <i class="bi bi-exclamation-circle-fill text-warning" style="font-size:44px"></i>
          <h5 class="fw-bold mt-2">Chưa thanh toán được</h5>
          <p class="text-muted">Đơn <b>{{ kq.ma }}</b> vẫn đang chờ thanh toán<span v-if="kq.maLoi"> (mã VNPay {{ kq.maLoi }})</span>.
            Bạn có thể thanh toán lại hoặc đổi sang trả khi nhận hàng.</p>
          <div><button class="btn btn-primary px-4 me-2" @click="thanhToanLai">Thanh toán lại</button>
            <button class="btn btn-outline-secondary px-4" @click="doiCod">Đổi sang COD</button></div>
        </template>
      </div>
    </div>
    <StoreFooter />
  </div>
</template>

<style scoped>
.vnp-page { min-height: 100vh; background: var(--bg-store); }
.vnp-head { background: #fff; border-bottom: 1px solid #e5e9ef; }
.brand { font-weight: 800; font-size: 20px; color: #0F52BA; text-decoration: none; }
</style>
