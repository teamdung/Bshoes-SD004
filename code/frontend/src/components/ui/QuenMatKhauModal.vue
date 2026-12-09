<script setup>
import { ref, computed, watch, onUnmounted } from 'vue'
import { authApi } from '../../api/auth'
import { loiServer } from '../../utils/taiKhoan'

const props = defineProps({
  show: { type: Boolean, default: false },
  loai: { type: String, default: 'KHACH' }, // 'KHACH' | 'NHAN_VIEN'
  kichHoat: { type: Boolean, default: false },   // #271: kích hoạt hồ sơ cửa hàng tạo (chưa có mật khẩu) — cùng luồng OTP
  emailBanDau: { type: String, default: '' },
})

const emit = defineEmits(['close', 'success'])

const step = ref(1) // 1: nhập email, 2: nhập OTP & mật khẩu mới, 3: hoàn tất
const email = ref('')
const otp = ref('')
const matKhauMoi = ref('')
const matKhauXacNhan = ref('')
const hienMatKhau = ref(false)
const dangGui = ref(false)
const loi = ref('')
const thongBao = ref('')
const demNguoc = ref(0)
let timerId = null

const laNhanVien = computed(() => props.loai === 'NHAN_VIEN')
const tieuDeModal = computed(() => props.kichHoat ? 'Kích hoạt tài khoản' : laNhanVien.value ? 'Quên mật khẩu nhân viên' : 'Quên mật khẩu')

function resetState() {
  step.value = 1
  email.value = props.emailBanDau || ''
  otp.value = ''
  matKhauMoi.value = ''
  matKhauXacNhan.value = ''
  hienMatKhau.value = false
  dangGui.value = false
  loi.value = ''
  thongBao.value = ''
  dungDemNguoc()
}

function batDemNguoc(giay = 60) {
  dungDemNguoc()
  demNguoc.value = giay
  timerId = setInterval(() => {
    if (demNguoc.value > 0) demNguoc.value--
    else dungDemNguoc()
  }, 1000)
}

function dungDemNguoc() {
  if (timerId) {
    clearInterval(timerId)
    timerId = null
  }
  demNguoc.value = 0
}

watch(() => props.show, (val) => {
  if (val) resetState()
  else dungDemNguoc()
})

onUnmounted(() => dungDemNguoc())

async function guiOtp() {
  loi.value = ''
  thongBao.value = ''
  const em = email.value.trim()
  if (!em) {
    loi.value = 'Vui lòng nhập địa chỉ email của bạn.'
    return
  }
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(em)) {
    loi.value = 'Địa chỉ email không đúng định dạng.'
    return
  }

  dangGui.value = true
  try {
    const res = await authApi.quenMatKhauGuiOtp(em, props.loai)
    thongBao.value = res?.message || 'Nếu email tồn tại trong hệ thống, mã xác nhận đã được gửi đến email của bạn.'
    step.value = 2
    batDemNguoc(60)
  } catch (err) {
    loi.value = loiServer(err, 'Không gửi được mã OTP, vui lòng thử lại sau.')
  } finally {
    dangGui.value = false
  }
}

async function datLaiMatKhau() {
  loi.value = ''
  thongBao.value = ''
  const code = otp.value.trim()
  if (!code || code.length !== 6 || !/^\d{6}$/.test(code)) {
    loi.value = 'Mã OTP gồm đúng 6 chữ số.'
    return
  }
  if (!matKhauMoi.value || matKhauMoi.value.length < 6) {
    loi.value = 'Mật khẩu mới phải có ít nhất 6 ký tự.'
    return
  }
  if (matKhauMoi.value !== matKhauXacNhan.value) {
    loi.value = 'Mật khẩu xác nhận không khớp.'
    return
  }

  dangGui.value = true
  try {
    const res = await authApi.quenMatKhauDatLai(email.value.trim(), props.loai, code, matKhauMoi.value)
    thongBao.value = res?.message || 'Đặt lại mật khẩu thành công!'
    step.value = 3
    emit('success', email.value.trim())
  } catch (err) {
    loi.value = loiServer(err, 'Không thể đặt lại mật khẩu, vui lòng kiểm tra lại mã OTP.')
  } finally {
    dangGui.value = false
  }
}

function dongModal() {
  emit('close')
}
</script>

<template>
  <div v-if="show" class="qmk-backdrop" @click.self="dongModal">
    <div class="qmk-card card shadow">
      <div class="card-header bg-light d-flex align-items-center justify-content-between py-3">
        <h6 class="mb-0 fw-bold text-dark"><i class="bi bi-shield-lock me-2 text-success"></i>{{ tieuDeModal }}</h6>
        <button type="button" class="btn-close" aria-label="Đóng" @click="dongModal"></button>
      </div>

      <div class="card-body p-4">
        <!-- Thông báo lỗi -->
        <div v-if="loi" class="alert alert-danger py-2 small d-flex align-items-center gap-2 mb-3" role="alert">
          <i class="bi bi-exclamation-circle-fill flex-shrink-0"></i>
          <div>{{ loi }}</div>
        </div>

        <!-- BƯỚC 1: Nhập email để gửi OTP -->
        <div v-if="step === 1">
          <p class="small text-muted mb-3">
            Nhập email tài khoản của bạn để nhận mã xác nhận (OTP) 6 chữ số gồm hiệu lực trong 5 phút.
          </p>
          <form @submit.prevent="guiOtp" novalidate>
            <div class="mb-3">
              <label class="form-label small fw-semibold" for="qmk-email">Email đăng ký</label>
              <div class="input-group">
                <span class="input-group-text"><i class="bi bi-envelope"></i></span>
                <input
                  id="qmk-email"
                  v-model="email"
                  type="email"
                  class="form-control"
                  placeholder="vidu@gmail.com"
                  autocomplete="email"
                  autofocus
                  required
                />
              </div>
            </div>

            <button type="submit" class="btn btn-primary w-100 fw-semibold" :disabled="dangGui">
              <span v-if="dangGui" class="spinner-border spinner-border-sm me-2" role="status"></span>
              {{ dangGui ? 'Đang gửi mã...' : 'Gửi mã xác nhận' }}
            </button>
          </form>
        </div>

        <!-- BƯỚC 2: Nhập OTP & Đặt mật khẩu mới -->
        <div v-else-if="step === 2">
          <div class="alert alert-info py-2 small mb-3">
            <i class="bi bi-info-circle me-1"></i> {{ thongBao }}
          </div>

          <form @submit.prevent="datLaiMatKhau" novalidate>
            <div class="mb-2">
              <label class="form-label small fw-semibold" for="qmk-otp">Mã xác nhận (OTP 6 số)</label>
              <div class="input-group">
                <span class="input-group-text"><i class="bi bi-key"></i></span>
                <input
                  id="qmk-otp"
                  v-model="otp"
                  type="text"
                  maxlength="6"
                  class="form-control text-center letter-spacing fw-bold"
                  placeholder="000000"
                  autocomplete="one-time-code"
                  required
                />
              </div>
            </div>

            <div class="mb-2">
              <label class="form-label small fw-semibold" for="qmk-mk-moi">Mật khẩu mới (tối thiểu 6 ký tự)</label>
              <div class="input-group">
                <span class="input-group-text"><i class="bi bi-lock"></i></span>
                <input
                  id="qmk-mk-moi"
                  v-model="matKhauMoi"
                  :type="hienMatKhau ? 'text' : 'password'"
                  class="form-control"
                  placeholder="Nhập mật khẩu mới"
                  autocomplete="new-password"
                  required
                />
                <button type="button" class="btn btn-outline-secondary" @click="hienMatKhau = !hienMatKhau">
                  <i :class="hienMatKhau ? 'bi bi-eye-slash' : 'bi bi-eye'"></i>
                </button>
              </div>
            </div>

            <div class="mb-3">
              <label class="form-label small fw-semibold" for="qmk-mk-xn">Xác nhận mật khẩu mới</label>
              <div class="input-group">
                <span class="input-group-text"><i class="bi bi-lock-fill"></i></span>
                <input
                  id="qmk-mk-xn"
                  v-model="matKhauXacNhan"
                  :type="hienMatKhau ? 'text' : 'password'"
                  class="form-control"
                  placeholder="Nhập lại mật khẩu mới"
                  autocomplete="new-password"
                  required
                />
              </div>
            </div>

            <button type="submit" class="btn btn-primary w-100 fw-semibold mb-2" :disabled="dangGui">
              <span v-if="dangGui" class="spinner-border spinner-border-sm me-2" role="status"></span>
              {{ dangGui ? 'Đang đổi mật khẩu...' : 'Xác nhận & Đổi mật khẩu' }}
            </button>

            <div class="d-flex justify-content-between align-items-center mt-2 small">
              <button
                type="button"
                class="btn btn-link btn-sm p-0 text-decoration-none text-muted"
                @click="step = 1; dungDemNguoc()"
              >
                ← Đổi email khác
              </button>
              <button
                type="button"
                class="btn btn-link btn-sm p-0 text-decoration-none text-success"
                :disabled="demNguoc > 0 || dangGui"
                @click="guiOtp"
              >
                {{ demNguoc > 0 ? `Gửi lại mã (${demNguoc}s)` : 'Gửi lại mã OTP' }}
              </button>
            </div>
          </form>
        </div>

        <!-- BƯỚC 3: Thành công -->
        <div v-else-if="step === 3" class="text-center py-2">
          <i class="bi bi-check-circle-fill text-success" style="font-size: 48px;"></i>
          <h6 class="fw-bold mt-2 mb-1">Đổi mật khẩu thành công!</h6>
          <p class="small text-muted mb-3">
            Mật khẩu mới đã được cập nhật. Bạn có thể sử dụng mật khẩu này để đăng nhập ngay bây giờ.
          </p>
          <button type="button" class="btn btn-primary px-4 fw-semibold" @click="dongModal">
            Đăng nhập ngay
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.qmk-backdrop {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1080;
  padding: 16px;
}
.qmk-card {
  width: 100%;
  max-width: 440px;
  border-radius: 12px;
  overflow: hidden;
  border: none;
}
.letter-spacing {
  letter-spacing: 4px;
}
</style>
