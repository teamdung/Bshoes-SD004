<template>
  <div class="auth-page">
    <div class="auth-card card shadow-sm">
      <div class="card-body p-4">
        <router-link to="/home" class="brand"><BrandLogo :size="36" /></router-link>
        <h4 class="fw-bold mt-2 mb-3">Đăng nhập</h4>
        <div v-if="tuGioHang" class="alert alert-info py-2 small">
          Vui lòng đăng nhập để tiếp tục. Chưa có tài khoản? <router-link :to="linkDangKy">Đăng ký ngay</router-link>
        </div>
        <!-- UC-AD-70: như Shopee / Tiki — mật khẩu hoặc SMS (OTP), bên dưới Google / Zalo -->
        <div class="dn-tab mb-3" role="tablist">
          <button type="button" role="tab" class="dn-tab-nut" :class="{ on: cach === 'mat-khau' }" :aria-selected="cach === 'mat-khau'" @click="cach = 'mat-khau'">Mật khẩu</button>
          <button type="button" role="tab" class="dn-tab-nut" :class="{ on: cach === 'sms' }" :aria-selected="cach === 'sms'" @click="cach = 'sms'" data-testid="tab-sms">SMS</button>
        </div>
        <DangNhapOtp v-if="cach === 'sms'" @xong="router.push(dich())" />
        <form v-else @submit.prevent="submit" novalidate>
          <div class="mb-2">
            <label class="form-label small mb-1" for="kl-tk">Email, số điện thoại hoặc tên đăng nhập</label>
            <input id="kl-tk" class="form-control" v-model="taiKhoan" autocomplete="username" />
          </div>
          <div class="mb-3">
            <div class="d-flex justify-content-between align-items-center mb-1">
              <label class="form-label small mb-0" for="kl-mk">Mật khẩu</label>
              <a href="#" class="small text-muted text-decoration-none" @click.prevent="hienQuenMatKhau = true">Quên mật khẩu?</a>
            </div>
            <PasswordInput id="kl-mk" v-model="matKhau" autocomplete="current-password" />
          </div>
          <div v-if="error" class="alert alert-danger py-2 small" role="alert">{{ error }}</div>
          <!-- #271: hồ sơ chưa có mật khẩu → hướng dẫn kích hoạt -->
          <div v-if="kichHoat" class="alert alert-warning py-2 small" role="alert" data-testid="kich-hoat">
            <div>{{ kichHoat.message }}</div>
            <button v-if="kichHoat.kichHoat === 'email'" type="button" class="btn btn-sm btn-warning mt-2" data-testid="nut-kich-hoat" @click="moKichHoat(kichHoat.email)">
              <i class="bi bi-envelope-check"></i> Kích hoạt tài khoản</button>
            <button v-else-if="kichHoat.kichHoat === 'sms'" type="button" class="btn btn-sm btn-warning mt-2" data-testid="nut-dang-nhap-sms" @click="kichHoat = null; cach = 'sms'">
              <i class="bi bi-phone"></i> Đăng nhập bằng SMS</button>
          </div>
          <button type="submit" class="btn btn-brand w-100" :disabled="dangGui">
            {{ dangGui ? 'Đang đăng nhập...' : 'Đăng nhập' }}
          </button>
        </form>
        <DangNhapMxh @xong="router.push(dich())" />
        <div class="mt-3 small text-center">Chưa có tài khoản? <router-link :to="linkDangKy">Đăng ký</router-link></div>
        <div class="mt-1 small text-center"><router-link to="/home" class="text-muted">← Về cửa hàng</router-link></div>
      </div>
    </div>
    <QuenMatKhauModal :show="hienQuenMatKhau" loai="KHACH" :kich-hoat="dangKichHoat" :email-ban-dau="emailKichHoat"
                      @close="hienQuenMatKhau = false; dangKichHoat = false" @success="onDoiMatKhauThanhCong" />
    <StoreFooter />
  </div>
</template>

<script setup>
import StoreFooter from '../components/ui/StoreFooter.vue'
import DangNhapMxh from '../components/ui/DangNhapMxh.vue'
import DangNhapOtp from '../components/ui/DangNhapOtp.vue'
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useCustomerAuth } from '../composables/useCustomerAuth'
import PasswordInput from '../components/ui/PasswordInput.vue'
import QuenMatKhauModal from '../components/ui/QuenMatKhauModal.vue'
import { loiServer, duongDanQuayLai } from '../utils/taiKhoan'

const route = useRoute()
const router = useRouter()
const { login } = useCustomerAuth()
const taiKhoan = ref('')
const matKhau = ref('')
const error = ref('')
const dangGui = ref(false)
const hienQuenMatKhau = ref(false)
// #271: kích hoạt hồ sơ cửa hàng tạo (chưa có mật khẩu): cùng luồng OTP qua email của Quên mật khẩu, email điền sẵn
const kichHoat = ref(null)          // { message, kichHoat: 'email' | 'sms' | 'google', email? }
const dangKichHoat = ref(false)
const emailKichHoat = ref('')
function moKichHoat(email) { emailKichHoat.value = email || ''; dangKichHoat.value = true; hienQuenMatKhau.value = true }
// từ trang Đăng ký chuyển sang: /dang-nhap?kichHoat=email&email=… mở sẵn hộp kích hoạt
onMounted(() => { if (route.query.kichHoat === 'email') moKichHoat(String(route.query.email || '')) })
const cach = ref(route.query.cach === 'sms' ? 'sms' : 'mat-khau')

function onDoiMatKhauThanhCong(emailReset) {
  if (emailReset) taiKhoan.value = emailReset
  hienQuenMatKhau.value = false
}

const dich = () => duongDanQuayLai(route.query.redirect)
// Bị chuyển tới từ việc cần tài khoản (đặt trước, lưu voucher): giải thích và giữ redirect khi sang đăng ký.
const tuGioHang = computed(() => !!route.query.redirect)
const linkDangKy = computed(() => ({ path: '/dang-ky', query: route.query.redirect ? { redirect: route.query.redirect } : {} }))

async function submit() {
  error.value = ''
  kichHoat.value = null
  if (!taiKhoan.value.trim() || !matKhau.value) {
    error.value = 'Nhập email / số điện thoại và mật khẩu'
    return
  }
  dangGui.value = true
  try {
    await login(taiKhoan.value.trim(), matKhau.value)
    router.push(dich())
  } catch (err) {
    if (err?.response?.data?.kichHoat) kichHoat.value = err.response.data
    else error.value = loiServer(err, 'Không đăng nhập được, vui lòng thử lại')
  } finally {
    dangGui.value = false
  }
}
</script>

<style scoped>
.auth-page { min-height: 100vh; background: var(--bg-store); display: flex; flex-direction: column; }
/* form ở giữa phần trên, footer chung (StoreFooter) nằm dưới, full ngang */
.auth-page > .auth-card { margin: 32px auto; }
.auth-card { width: calc(100% - 32px); max-width: 400px; border: none; border-radius: 14px; }
.brand { color: #0F52BA; font-weight: 800; font-size: 22px; text-decoration: none; }
.btn-brand { background: #0F52BA; color: #fff; font-weight: 600; }
.btn-brand:hover { background: #0C4399; color: #fff; }
.dn-tab { display: flex; border-bottom: 1px solid #e5e9ef; }
.dn-tab-nut { flex: 1; border: none; background: none; padding: 8px; color: #6b7280; font-weight: 600; border-bottom: 2px solid transparent; }
.dn-tab-nut.on { color: #0F52BA; border-bottom-color: #0F52BA; }
</style>
