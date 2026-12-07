<script setup>
// #215: thanh toán đơn bằng ngân hàng / thẻ liên kết — nhập OTP (mô phỏng: mã hiện ngay trong hộp như tin nhắn ngân hàng).
import { ref, watch, onBeforeUnmount } from 'vue'
import AppModal from './AppModal.vue'
import { lienKetApi } from '../../api/lienKet'
import { useCustomerAuth } from '../../composables/useCustomerAuth'
import { vnd } from '../../utils/format'

const props = defineProps({ don: { type: Object, default: null } })   // null = đóng
const emit = defineEmits(['close', 'xong'])
const { getToken } = useCustomerAuth()

const mo = ref(false)
const thongTin = ref(null)   // { otpMoPhong, moTa, soTien, hetHan }
const ma = ref('')
const loi = ref('')
const dangGui = ref(false)
const choGuiLai = ref(0)
let dem = null

async function guiMa() {
  loi.value = ''
  try {
    thongTin.value = await lienKetApi.guiOtp(getToken(), props.don.id)
    choGuiLai.value = 30
    clearInterval(dem)
    dem = setInterval(() => { if (--choGuiLai.value <= 0) clearInterval(dem) }, 1000)
  } catch (e) {
    thongTin.value = null
    loi.value = e?.response?.data?.message || 'Không gửi được mã OTP'
  }
}
watch(() => props.don, d => {
  mo.value = !!d
  ma.value = ''
  loi.value = ''
  thongTin.value = null
  if (d) guiMa()
}, { immediate: true })
onBeforeUnmount(() => clearInterval(dem))

function dong(v) { if (!v) { mo.value = false; emit('close') } }

async function xacNhan() {
  if (!/^\d{6}$/.test(ma.value.trim())) { loi.value = 'Mã OTP gồm 6 chữ số'; return }
  dangGui.value = true
  loi.value = ''
  try {
    const kq = await lienKetApi.xacNhanOtp(getToken(), props.don.id, ma.value.trim())
    mo.value = false
    emit('xong', kq)
  } catch (e) {
    loi.value = e?.response?.data?.message || 'Thanh toán không thành công'
  } finally { dangGui.value = false }
}
</script>

<template>
  <!-- #215: gắn vào body — mở từ trong khung giỏ hàng / chi tiết đơn vẫn nổi giữa màn hình -->
  <Teleport to="body">
  <AppModal :open="mo" title="Xác thực thanh toán" @update:open="dong">
    <div v-if="don" class="otp" data-testid="otp-thanh-toan">
      <div class="otp-so-tien">{{ vnd(thongTin?.soTien ?? don.tongTien) }}</div>
      <div class="text-muted small text-center mb-3">Đơn {{ don.ma }}<template v-if="thongTin"> · {{ thongTin.moTa?.replace('Chờ xác thực OTP — ', '') }}</template></div>
      <div v-if="thongTin" class="otp-sms" data-testid="otp-sms">
        <i class="bi bi-chat-square-text"></i>
        <div><b>Tin nhắn ngân hàng (mô phỏng)</b><br>Mã OTP xác thực giao dịch BShoes: <b data-testid="otp-ma-mo-phong">{{ thongTin.otpMoPhong }}</b>. Có hiệu lực 5 phút.</div>
      </div>
      <label class="form-label small mb-1" for="otp-o">Nhập mã OTP</label>
      <input id="otp-o" v-model="ma" class="form-control form-control-lg text-center otp-o" inputmode="numeric" maxlength="6" placeholder="••••••"
             autocomplete="one-time-code" data-testid="otp-nhap" data-enter-rieng @keyup.enter="xacNhan">
      <button type="button" class="btn btn-link btn-sm px-0" :disabled="choGuiLai > 0" data-testid="otp-gui-lai" @click="guiMa">
        {{ choGuiLai > 0 ? `Gửi lại mã sau ${choGuiLai}s` : 'Gửi lại mã' }}</button>
      <div v-if="loi" class="alert alert-danger py-1 px-2 small mt-1 mb-0" role="alert" data-testid="otp-loi">{{ loi }}</div>
    </div>
    <template #footer>
      <button class="btn btn-outline-secondary" @click="dong(false)">Để sau</button>
      <button class="btn btn-shopee" :disabled="dangGui || !thongTin" data-testid="otp-xac-nhan" @click="xacNhan">{{ dangGui ? 'Đang thanh toán…' : 'Xác nhận thanh toán' }}</button>
    </template>
  </AppModal>
  </Teleport>
</template>

<style scoped>
.otp-so-tien { text-align:center; font-size:28px; font-weight:700; color:#0F52BA; }
.otp-sms { display:flex; gap:10px; background:#f1f3f5; border-radius:10px; padding:10px 12px; font-size:13px; margin-bottom:12px; }
.otp-sms .bi { font-size:20px; color:#0F52BA; }
.otp-o { letter-spacing:8px; font-weight:600; }
.btn-shopee { background:#0F52BA; color:#fff; }
.btn-shopee:hover { background:#0C4399; color:#fff; }
</style>
