<script setup>
// Đăng nhập bằng số điện thoại + mã OTP qua SMS (UC-AD-70), như Shopee / Tiki: SĐT chưa có tài
// khoản thì xác minh xong là tạo luôn. SMS mô phỏng (đồ án): mã hiện thành "tin nhắn" trên màn hình.
import { ref, computed, onBeforeUnmount } from 'vue'
import { authApi } from '../../api/auth'
import { useCustomerAuth } from '../../composables/useCustomerAuth'
import { loiServer } from '../../utils/taiKhoan'
import { chuanSdt, chuanOtp } from '../../utils/dangNhap'

const emit = defineEmits(['xong'])
const { persist } = useCustomerAuth()
const sdt = ref('')
const otp = ref('')
const daGui = ref(false)
const smsMoPhong = ref('')       // mã trong "tin nhắn" mô phỏng
const conLai = ref(0)            // giây tới khi được gửi lại
const loi = ref('')
const dangGui = ref(false)
let hen = null

const sdtChuan = computed(() => chuanSdt(sdt.value))

function demNguoc(giay) {
  conLai.value = giay
  clearInterval(hen)
  hen = setInterval(() => { conLai.value = Math.max(0, conLai.value - 1); if (!conLai.value) clearInterval(hen) }, 1000)
}
onBeforeUnmount(() => clearInterval(hen))

async function guiMa() {
  loi.value = ''
  if (!sdtChuan.value) { loi.value = 'Số điện thoại không hợp lệ'; return }
  dangGui.value = true
  try {
    const kq = await authApi.khachOtpGui(sdtChuan.value)
    daGui.value = true
    otp.value = ''
    smsMoPhong.value = kq.maMoPhong || ''
    demNguoc(kq.choGuiLaiGiay || 60)
  } catch (e) {
    loi.value = loiServer(e, 'Không gửi được mã, vui lòng thử lại')
  } finally {
    dangGui.value = false
  }
}

async function xacNhan() {
  loi.value = ''
  if (otp.value.length !== 6) { loi.value = 'Nhập đủ 6 số mã xác nhận'; return }
  dangGui.value = true
  try {
    persist(await authApi.khachOtpXacNhan(sdtChuan.value, otp.value))
    emit('xong')
  } catch (e) {
    loi.value = loiServer(e, 'Mã xác nhận không đúng')
  } finally {
    dangGui.value = false
  }
}
</script>

<template>
  <div class="dn-otp">
    <!-- tin nhắn SMS mô phỏng (đồ án) -->
    <div v-if="smsMoPhong" class="sms-mo-phong" role="status" data-testid="sms-mo-phong">
      <div class="small text-muted"><i class="bi bi-chat-dots-fill"></i> Tin nhắn SMS <b>(mô phỏng)</b> · BShoes</div>
      <div>Mã xác nhận đăng nhập BShoes của bạn là <b class="ma">{{ smsMoPhong }}</b>. Mã có hiệu lực 5 phút.</div>
      <button type="button" class="btn btn-link btn-sm p-0" @click="otp = smsMoPhong">Điền mã</button>
    </div>

    <form v-if="!daGui" @submit.prevent="guiMa" novalidate>
      <label class="form-label small mb-1" for="otp-sdt">Số điện thoại</label>
      <div class="input-group mb-3">
        <span class="input-group-text">+84</span>
        <input id="otp-sdt" v-model="sdt" class="form-control" inputmode="tel" autocomplete="tel" placeholder="0912 345 678">
      </div>
      <div v-if="loi" class="alert alert-danger py-2 small" role="alert">{{ loi }}</div>
      <button type="submit" class="btn btn-brand w-100" :disabled="dangGui">{{ dangGui ? 'Đang gửi…' : 'Gửi mã xác nhận' }}</button>
      <div class="small text-muted mt-2 text-center">Số điện thoại chưa có tài khoản sẽ được tạo tài khoản mới.</div>
    </form>

    <form v-else @submit.prevent="xacNhan" novalidate>
      <div class="small mb-2">Mã xác nhận đã gửi tới <b>{{ sdtChuan }}</b>
        <button type="button" class="btn btn-link btn-sm p-0 ms-1" @click="daGui = false; smsMoPhong = ''">Đổi số</button></div>
      <input id="otp-ma" :value="otp" @input="e => (otp = chuanOtp(e.target.value))" class="form-control otp-o mb-2" inputmode="numeric"
             autocomplete="one-time-code" maxlength="6" placeholder="••••••" aria-label="Mã xác nhận 6 số">
      <div class="small mb-3 text-center">
        <span v-if="conLai" class="text-muted">Gửi lại mã sau {{ conLai }} giây</span>
        <button v-else type="button" class="btn btn-link btn-sm p-0" :disabled="dangGui" @click="guiMa">Gửi lại mã</button>
      </div>
      <div v-if="loi" class="alert alert-danger py-2 small" role="alert">{{ loi }}</div>
      <button type="submit" class="btn btn-brand w-100" :disabled="dangGui || otp.length !== 6">{{ dangGui ? 'Đang xác nhận…' : 'Đăng nhập' }}</button>
    </form>
  </div>
</template>

<style scoped>
.btn-brand { background: #0B895A; color: #fff; font-weight: 600; }
.btn-brand:hover { background: #0E9F67; color: #fff; }
.otp-o { font-size: 24px; letter-spacing: 12px; text-align: center; font-variant-numeric: tabular-nums; }
.sms-mo-phong { background: #F1F3F5; border-radius: 12px; padding: 10px 12px; margin-bottom: 14px; font-size: 14px; border-left: 4px solid #0B895A; }
.sms-mo-phong .ma { font-size: 18px; letter-spacing: 2px; color: #0B895A; }
</style>
