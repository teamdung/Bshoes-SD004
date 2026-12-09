<template>
  <div class="auth-page">
    <div class="auth-card card shadow-sm">
      <div class="card-body p-4">
        <router-link to="/home" class="brand"><BrandLogo :size="36" /></router-link>
        <h4 class="fw-bold mt-2 mb-1">Tạo tài khoản</h4>
        <p class="text-muted small mb-3">Đăng nhập bằng email hoặc số điện thoại — cần ít nhất một trong hai.</p>

        <!-- #198: vừa tạo tài khoản có email → nhập mã xác thực (để dùng COD); bỏ qua được, xác thực sau -->
        <div v-if="choXacThuc" data-testid="dk-xac-thuc">
          <div class="alert alert-success py-2 small">Đã tạo tài khoản. Nhập mã 6 số vừa gửi tới email để xác thực — cần để dùng thanh toán khi nhận hàng (COD).</div>
          <XacThucEmail tu-gui @xong="xongXacThuc" />
          <button type="button" class="btn btn-link btn-sm px-0 mt-2" data-testid="dk-bo-qua" @click="tiepTuc">Để sau</button>
        </div>
        <form v-else @submit.prevent="submit" novalidate>
          <div class="mb-2">
            <label class="form-label small mb-1" for="dk-ten">Họ tên <span class="text-danger">*</span></label>
            <input id="dk-ten" class="form-control" v-model="form.ten" autocomplete="name" />
          </div>
          <div class="mb-2">
            <label class="form-label small mb-1" for="dk-gt">Giới tính</label>
            <select id="dk-gt" class="form-select" v-model="form.gioiTinh">
              <option value="">— Không chọn —</option>
              <option>Nam</option>
              <option>Nữ</option>
            </select>
          </div>
          <div class="mb-2">
            <label class="form-label small mb-1" for="dk-email">Email</label>
            <input id="dk-email" type="email" class="form-control" v-model="form.email" autocomplete="email" />
          </div>
          <div class="mb-2">
            <label class="form-label small mb-1" for="dk-sdt">Số điện thoại</label>
            <input id="dk-sdt" type="tel" class="form-control" v-model="form.sdt" placeholder="0xxxxxxxxx" autocomplete="tel" />
          </div>
          <div class="mb-2">
            <label class="form-label small mb-1" for="dk-mk">Mật khẩu <span class="text-danger">*</span></label>
            <PasswordInput id="dk-mk" v-model="form.matKhau" autocomplete="new-password" />
            <div class="form-text">Ít nhất {{ MAT_KHAU_TOI_THIEU }} ký tự.</div>
          </div>
          <div class="mb-3">
            <label class="form-label small mb-1" for="dk-mk2">Nhập lại mật khẩu <span class="text-danger">*</span></label>
            <PasswordInput id="dk-mk2" v-model="form.nhapLai" autocomplete="new-password" />
          </div>

          <div v-if="error" class="alert alert-danger py-2 small" role="alert">{{ error }}</div>
          <!-- #271: email / SĐT trùng hồ sơ cửa hàng tạo (chưa có mật khẩu) → hướng dẫn kích hoạt thay vì đăng ký mới -->
          <div v-if="kichHoat" class="alert alert-warning py-2 small" role="alert" data-testid="kich-hoat">
            <div>{{ kichHoat.message }}</div>
            <router-link v-if="kichHoat.kichHoat === 'email'" class="btn btn-sm btn-warning mt-2" data-testid="nut-kich-hoat"
                         :to="{ path: '/dang-nhap', query: { ...route.query, kichHoat: 'email', email: kichHoat.email || undefined } }">
              <i class="bi bi-envelope-check"></i> Kích hoạt tài khoản</router-link>
            <router-link v-else-if="kichHoat.kichHoat === 'sms'" class="btn btn-sm btn-warning mt-2" data-testid="nut-dang-nhap-sms"
                         :to="{ path: '/dang-nhap', query: { ...route.query, cach: 'sms' } }">
              <i class="bi bi-phone"></i> Đăng nhập bằng SMS</router-link>
          </div>
          <button type="submit" class="btn btn-brand w-100" :disabled="dangGui">
            {{ dangGui ? 'Đang tạo tài khoản...' : 'Đăng ký' }}
          </button>
        </form>
        <div class="small text-center mt-2">Đăng ký nhanh bằng <router-link :to="{ path: '/dang-nhap', query: { ...route.query, cach: 'sms' } }">số điện thoại (SMS)</router-link></div>
        <DangNhapMxh @xong="router.push(duongDanQuayLai(route.query.redirect))" />
        <div class="mt-3 small text-center">Đã có tài khoản? <router-link :to="linkDangNhap">Đăng nhập</router-link></div>
      </div>
    </div>
    <StoreFooter />
  </div>
</template>

<script setup>
import StoreFooter from '../components/ui/StoreFooter.vue'
import DangNhapMxh from '../components/ui/DangNhapMxh.vue'
import { ref, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { authApi } from '../api/auth'
import { useCustomerAuth } from '../composables/useCustomerAuth'
import PasswordInput from '../components/ui/PasswordInput.vue'
import XacThucEmail from '../components/ui/XacThucEmail.vue'
import { loiDangKy, loiServer, duongDanQuayLai, MAT_KHAU_TOI_THIEU } from '../utils/taiKhoan'

const route = useRoute()
const router = useRouter()
// Đến từ việc cần tài khoản (đặt trước, lưu voucher): đăng ký xong quay lại đúng trang đang xem.
const linkDangNhap = computed(() => ({ path: '/dang-nhap', query: route.query.redirect ? { redirect: route.query.redirect } : {} }))
const { login } = useCustomerAuth()
const form = ref({ ten: '', gioiTinh: '', email: '', sdt: '', matKhau: '', nhapLai: '' })
const error = ref('')
const kichHoat = ref(null)   // #271: { message, kichHoat: 'email' | 'sms' | 'google', email? }
const dangGui = ref(false)
const choXacThuc = ref(false)   // #198
const tiepTuc = () => router.push(duongDanQuayLai(route.query.redirect))
function xongXacThuc() {
  choXacThuc.value = false
  tiepTuc()
}

async function submit() {
  kichHoat.value = null
  error.value = loiDangKy(form.value)
  if (error.value) return
  dangGui.value = true
  try {
    const { nhapLai, ...body } = form.value
    await authApi.khachRegister(body)
    // Đăng ký xong đăng nhập luôn bằng chính tên đăng nhập vừa khai.
    await login(body.email?.trim() || body.sdt.trim(), body.matKhau)
    if (body.email?.trim()) choXacThuc.value = true   // #198
    else tiepTuc()
  } catch (err) {
    if (err?.response?.data?.kichHoat) kichHoat.value = err.response.data
    else error.value = loiServer(err, 'Đăng ký thất bại, vui lòng thử lại')
  } finally {
    dangGui.value = false
  }
}
</script>

<style scoped>
.auth-page { min-height: 100vh; background: var(--bg-store); display: flex; flex-direction: column; }
/* form ở giữa phần trên, footer chung (StoreFooter) nằm dưới, full ngang */
.auth-page > .auth-card { margin: 32px auto; }
.auth-card { width: calc(100% - 32px); max-width: 420px; border: none; border-radius: 14px; }
.brand { color: #0F52BA; font-weight: 800; font-size: 22px; text-decoration: none; }
.btn-brand { background: #0F52BA; color: #fff; font-weight: 600; }
.btn-brand:hover { background: #0C4399; color: #fff; }
</style>
