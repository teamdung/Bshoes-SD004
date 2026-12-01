<script setup>
// #198: khách đã đăng nhập xác thực email bằng mã OTP gửi qua email — điều kiện dùng thanh toán khi nhận hàng (COD).
// tuGui: gửi mã ngay khi hiện (trang đăng ký vừa tạo tài khoản).
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { authApi } from '../../api/auth'
import { useCustomerAuth } from '../../composables/useCustomerAuth'

const props = defineProps({ tuGui: { type: Boolean, default: false } })
const emit = defineEmits(['xong'])
const { getToken } = useCustomerAuth()

const daGui = ref(false)
const thongBao = ref('')
const loi = ref('')
const ma = ref('')
const dangGui = ref(false)
const choGuiLai = ref(0)
let dem = null

function batDemNguoc() {
  choGuiLai.value = 60
  clearInterval(dem)
  dem = setInterval(() => { if (--choGuiLai.value <= 0) clearInterval(dem) }, 1000)
}

async function guiMa() {
  loi.value = ''
  dangGui.value = true
  try {
    const r = await authApi.khachGuiMaXacThuc(getToken())
    if (r?.daXacThuc) { emit('xong'); return }
    daGui.value = true
    thongBao.value = r?.message || 'Đã gửi mã xác thực.'
    batDemNguoc()
  } catch (e) {
    loi.value = e?.response?.data?.message || 'Không gửi được mã — vui lòng thử lại'
  } finally { dangGui.value = false }
}

async function xacNhan() {
  loi.value = ''
  if (!/^\d{6}$/.test(ma.value.trim())) { loi.value = 'Mã gồm 6 chữ số'; return }
  dangGui.value = true
  try {
    await authApi.khachXacThucEmail(getToken(), ma.value.trim())
    emit('xong')
  } catch (e) {
    loi.value = e?.response?.data?.message || 'Xác thực thất bại — vui lòng thử lại'
  } finally { dangGui.value = false }
}

onMounted(() => { if (props.tuGui) guiMa() })
onBeforeUnmount(() => clearInterval(dem))
</script>

<template>
  <div class="xac-thuc-email" data-testid="xac-thuc-email">
    <div v-if="!daGui">
      <button type="button" class="btn btn-sm btn-primary" :disabled="dangGui" data-testid="xt-gui-ma" @click="guiMa">
        <i class="bi bi-envelope-check"></i> {{ dangGui ? 'Đang gửi...' : 'Gửi mã xác thực email' }}
      </button>
    </div>
    <div v-else>
      <div class="small text-success mb-1">{{ thongBao }} Mã có hiệu lực 10 phút.</div>
      <div class="d-flex gap-2 align-items-center flex-wrap">
        <input v-model="ma" class="form-control form-control-sm" style="max-width:140px" inputmode="numeric" maxlength="6"
               placeholder="Mã 6 số" data-testid="xt-ma" data-enter-rieng @keyup.enter="xacNhan">
        <button type="button" class="btn btn-sm btn-primary" :disabled="dangGui" data-testid="xt-xac-nhan" @click="xacNhan">Xác nhận</button>
        <button type="button" class="btn btn-sm btn-link p-0" :disabled="dangGui || choGuiLai > 0" @click="guiMa">
          {{ choGuiLai > 0 ? `Gửi lại sau ${choGuiLai}s` : 'Gửi lại mã' }}
        </button>
      </div>
    </div>
    <div v-if="loi" class="small text-danger mt-1" data-testid="xt-loi">{{ loi }}</div>
  </div>
</template>
