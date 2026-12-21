<script setup>
// #282: cổng VNPay giả lập — máy chưa cài khóa VNPay (VNPAY_TMN_CODE / VNPAY_HASH_SECRET) thì nút "Thanh toán VNPay"
// mở trang này thay cho cổng sandbox. Khách bấm Thanh toán / Hủy → server kiểm link, ký kết quả như VNPay rồi
// chuyển về /thanh-toan/vnpay (trang kết quả dùng chung với VNPay thật). Không trừ tiền thật.
import BrandLogo from '../components/ui/BrandLogo.vue'
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import { gioHangApi } from '../api/gioHang'
import { vnd } from '../utils/format'

const route = useRoute()
const q = computed(() => Object.fromEntries(Object.entries(route.query).map(([k, v]) => [k, Array.isArray(v) ? v[0] : v])))
const soTien = computed(() => Number(q.value.vnp_Amount || 0) / 100)
const noiDung = computed(() => q.value.vnp_OrderInfo || '')
const hopLe = computed(() => !!(q.value.vnp_SecureHash && q.value.vnp_TxnRef && soTien.value > 0))

// vnp_ExpireDate = yyyyMMddHHmmss giờ Việt Nam
function thoiDiem(s) {
  const m = /^(\d{4})(\d{2})(\d{2})(\d{2})(\d{2})(\d{2})$/.exec(s || '')
  return m ? new Date(`${m[1]}-${m[2]}-${m[3]}T${m[4]}:${m[5]}:${m[6]}+07:00`).getTime() : null
}
const het = computed(() => thoiDiem(q.value.vnp_ExpireDate))
const bayGio = ref(Date.now())
let dongHo = null
onMounted(() => { dongHo = setInterval(() => { bayGio.value = Date.now() }, 1000) })
onUnmounted(() => clearInterval(dongHo))
const conLai = computed(() => (het.value == null ? null : Math.max(0, Math.floor((het.value - bayGio.value) / 1000))))
const quaHan = computed(() => conLai.value === 0)
const dongHoText = computed(() => {
  const s = conLai.value ?? 0
  return `${String(Math.floor(s / 60)).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}`
})

const dangGui = ref(false)
const loi = ref('')
async function ketThuc(thanhToan) {
  dangGui.value = true
  loi.value = ''
  try {
    const { url } = await gioHangApi.vnpayGiaLap(q.value, thanhToan)
    window.location.assign(url)
  } catch (e) {
    loi.value = e?.response?.data?.message || 'Không xử lý được giao dịch, vui lòng thử lại.'
    dangGui.value = false
  }
}
</script>

<template>
  <div class="gl-page">
    <header class="gl-head"><div class="container py-3 d-flex align-items-center justify-content-between">
      <BrandLogo :size="36" />
      <span class="badge text-bg-warning" data-testid="vnpay-gia-lap-nhan"><i class="bi bi-cone-striped"></i> Cổng thanh toán mô phỏng</span>
    </div></header>
    <div class="container py-5" style="max-width: 520px">
      <div class="card p-4">
        <template v-if="!hopLe">
          <div class="text-center">
            <i class="bi bi-x-circle-fill text-danger" style="font-size:44px"></i>
            <h5 class="fw-bold mt-2">Link thanh toán không hợp lệ</h5>
            <p class="text-muted small">Vui lòng quay lại đơn hàng và bấm Thanh toán VNPay lần nữa.</p>
            <router-link to="/gio-hang" class="btn btn-outline-secondary">Về giỏ hàng</router-link>
          </div>
        </template>
        <template v-else>
          <h5 class="fw-bold mb-1"><i class="bi bi-wallet2"></i> Thanh toán VNPay</h5>
          <p class="small text-muted mb-3">Máy này chưa cài khóa VNPay sandbox nên dùng cổng mô phỏng — không trừ tiền thật.
            Kết quả được ghi nhận vào đơn giống hệt khi thanh toán qua VNPay.</p>
          <div class="gl-dong"><span>Đơn vị</span><b>BShoes</b></div>
          <div class="gl-dong"><span>Nội dung</span><b data-testid="vnpay-gia-lap-noi-dung">{{ noiDung }}</b></div>
          <div class="gl-dong"><span>Số tiền</span><b class="gl-tien" data-testid="vnpay-gia-lap-tien">{{ vnd(soTien) }}</b></div>
          <div class="gl-dong" v-if="conLai != null"><span>Thời gian còn lại</span>
            <b :class="quaHan ? 'text-danger' : 'text-warning'" data-testid="vnpay-gia-lap-han">{{ quaHan ? 'Đã hết hạn' : dongHoText }}</b></div>
          <div class="alert alert-danger py-2 px-3 small mt-3 mb-0" v-if="loi" data-testid="vnpay-gia-lap-loi">{{ loi }}</div>
          <div class="d-flex gap-2 mt-4">
            <button class="btn btn-primary flex-grow-1" data-testid="vnpay-gia-lap-thanh-toan" :disabled="dangGui || quaHan"
                    @click="ketThuc(true)"><i class="bi bi-check2-circle"></i> Xác nhận thanh toán</button>
            <button class="btn btn-outline-secondary" data-testid="vnpay-gia-lap-huy" data-khong-enter :disabled="dangGui"
                    @click="ketThuc(false)">Hủy giao dịch</button>
          </div>
        </template>
      </div>
    </div>
  </div>
</template>

<style scoped>
.gl-page { min-height: 100vh; background: var(--bg-store); }
.gl-head { background: #fff; border-bottom: 1px solid #e5e9ef; }
.gl-dong { display: flex; justify-content: space-between; gap: 12px; padding: 8px 0; border-bottom: 1px dashed #e5e9ef; font-size: 14px; }
.gl-dong span { color: #6b7280; }
.gl-dong b { text-align: right; }
.gl-tien { color: #0F52BA; font-size: 18px; }
</style>
