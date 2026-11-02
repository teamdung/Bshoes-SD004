<template>
  <div class="auth-page">
    <div class="auth-card card shadow-sm">
      <div class="card-body p-4">
        <router-link to="/home" class="brand"><i class="bi bi-bag-heart-fill"></i> BShoes</router-link>
        <h4 class="fw-bold mt-2 mb-3">Đăng nhập</h4>
        <div v-if="tuGioHang" class="alert alert-info py-2 small">
          Vui lòng đăng nhập để mua hàng. Chưa có tài khoản? <router-link :to="linkDangKy">Đăng ký ngay</router-link>
        </div>
        <form @submit.prevent="submit" novalidate>
          <div class="mb-2">
            <label class="form-label small mb-1" for="kl-tk">Email hoặc số điện thoại</label>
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
          <button type="submit" class="btn btn-brand w-100" :disabled="dangGui">
            {{ dangGui ? 'Đang đăng nhập...' : 'Đăng nhập' }}
          </button>
        </form>
        <NutDangNhapGoogle @xong="router.push(dich())" />
        <div class="mt-3 small text-center">Chưa có tài khoản? <router-link :to="linkDangKy">Đăng ký</router-link></div>
        <div class="mt-1 small text-center"><router-link to="/home" class="text-muted">← Về cửa hàng</router-link></div>
      </div>
    </div>
    <QuenMatKhauModal :show="hienQuenMatKhau" loai="KHACH" @close="hienQuenMatKhau = false" @success="onDoiMatKhauThanhCong" />
    <StoreFooter />
  </div>
</template>

<script setup>
import StoreFooter from '../components/ui/StoreFooter.vue'
import NutDangNhapGoogle from '../components/ui/NutDangNhapGoogle.vue'
import { ref, computed } from 'vue'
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

function onDoiMatKhauThanhCong(emailReset) {
  if (emailReset) taiKhoan.value = emailReset
  hienQuenMatKhau.value = false
}

const dich = () => duongDanQuayLai(route.query.redirect)
// Bị chuyển tới từ "Thêm vào giỏ" (UC-AD-27): giải thích và giữ redirect khi sang đăng ký.
const tuGioHang = computed(() => !!route.query.redirect)
const linkDangKy = computed(() => ({ path: '/dang-ky', query: route.query.redirect ? { redirect: route.query.redirect } : {} }))

async function submit() {
  error.value = ''
  if (!taiKhoan.value.trim() || !matKhau.value) {
    error.value = 'Nhập email / số điện thoại và mật khẩu'
    return
  }
  dangGui.value = true
  try {
    await login(taiKhoan.value.trim(), matKhau.value)
    router.push(dich())
  } catch (err) {
    error.value = loiServer(err, 'Không đăng nhập được, vui lòng thử lại')
  } finally {
    dangGui.value = false
  }
}
</script>

<style scoped>
.auth-page { min-height: 100vh; background: #f4f6f8; display: flex; align-items: center; justify-content: center; padding: 24px 16px; }
.auth-card { width: 100%; max-width: 400px; border: none; border-radius: 14px; }
.brand { color: #0B895A; font-weight: 800; font-size: 22px; text-decoration: none; }
.btn-brand { background: #0B895A; color: #fff; font-weight: 600; }
.btn-brand:hover { background: #0E9F67; color: #fff; }
</style>
