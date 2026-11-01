<script setup>
import { ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import AppButton from '../components/ui/AppButton.vue'
import QuenMatKhauModal from '../components/ui/QuenMatKhauModal.vue'
import { useAuth } from '../composables/useAuth'

const router = useRouter()
const route = useRoute()
const { login: doLogin, can, landingRoute } = useAuth()
const username = ref('')
const password = ref('')
const showPw = ref(false)
const err = ref('')
const busy = ref(false)
const hienQuenMatKhau = ref(false)

function onDoiMatKhauThanhCong(emailReset) {
  if (emailReset) username.value = emailReset
  hienQuenMatKhau.value = false
}

function go() {
  const redirect = route.query.redirect
  if (redirect) {
    // The guard only ever sets redirect to a protected screen route, whose name
    // matches a SCREENS key — so can(name) is the right authorization check.
    const resolved = router.resolve(redirect)
    if (resolved?.name && can(resolved.name)) { router.push(redirect); return }
  }
  router.push(landingRoute.value)
}

async function login() {
  err.value = ''
  if (!username.value.trim()) { err.value = 'Nhập tài khoản'; return }
  if (!password.value) { err.value = 'Nhập mật khẩu'; return }
  busy.value = true
  try {
    await doLogin(username.value.trim(), password.value)
    go()
  } catch (e) {
    if (e?.response?.data?.message) err.value = e.response.data.message
    else if (e?.response?.status === 401) err.value = 'Sai tài khoản hoặc mật khẩu'
    else if (e?.response?.status === 423) err.value = 'Tài khoản đang bị tạm khóa'
    else err.value = 'Không kết nối được máy chủ, vui lòng thử lại'
  } finally { busy.value = false }
}
</script>

<template>
  <div class="login-page">
    <!-- Banner thương hiệu: ẩn trên màn hình hẹp -->
    <aside class="login-hero d-none d-lg-flex">
      <div class="hero-brand">
        <span class="brand-mark"><i class="bi bi-bag-heart-fill"></i></span>
        <span class="brand-name">BShoes</span>
      </div>

      <div class="hero-body">
        <img src="/images/shoes/img_shoe_10001.png" alt="" class="hero-shoe" />
        <h2 class="hero-title">Quản lý cửa hàng giày<br />gọn gàng, nhanh chóng.</h2>
        <ul class="hero-points">
          <li><i class="bi bi-check-circle-fill"></i> Bán hàng tại quầy, quét mã QR</li>
          <li><i class="bi bi-check-circle-fill"></i> Theo dõi đơn hàng, bảo hành, khuyến mãi</li>
          <li><i class="bi bi-check-circle-fill"></i> Phân quyền theo vai trò nhân viên</li>
        </ul>
      </div>

      <p class="hero-foot">© BShoes · Khu vực quản trị nội bộ</p>
    </aside>

    <main class="login-main">
      <div class="login-card">
        <div class="d-lg-none mobile-brand">
          <span class="brand-mark"><i class="bi bi-bag-heart-fill"></i></span>
          <span class="brand-name">BShoes</span>
        </div>

        <h1 class="login-title">Đăng nhập</h1>
        <p class="login-sub">Chào mừng trở lại! Đăng nhập bằng tài khoản nhân viên.</p>

        <form @submit.prevent="login" novalidate>
          <label class="form-label" for="login-user">Tài khoản</label>
          <div class="input-icon mb-3">
            <i class="bi bi-person"></i>
            <input id="login-user" v-model="username" type="text" class="form-control"
                   placeholder="vd: dung" autocomplete="username" autofocus />
          </div>

          <div class="d-flex justify-content-between align-items-center mb-1">
            <label class="form-label mb-0" for="login-pw">Mật khẩu</label>
            <a href="#" class="small text-muted text-decoration-none" @click.prevent="hienQuenMatKhau = true">Quên mật khẩu?</a>
          </div>
          <div class="input-icon mb-3">
            <i class="bi bi-lock"></i>
            <input id="login-pw" v-model="password" :type="showPw ? 'text' : 'password'" class="form-control"
                   placeholder="Nhập mật khẩu" autocomplete="current-password" />
            <button type="button" class="pw-toggle" @click="showPw = !showPw"
                    :aria-label="showPw ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'">
              <i :class="showPw ? 'bi bi-eye-slash' : 'bi bi-eye'"></i>
            </button>
          </div>

          <div v-if="err" class="alert alert-danger d-flex align-items-center gap-2 py-2 small mb-3" role="alert">
            <i class="bi bi-exclamation-circle"></i> {{ err }}
          </div>

          <AppButton type="submit" variant="primary" class="w-100 btn-lg-login" :disabled="busy">
            <span v-if="busy" class="spinner-border spinner-border-sm me-2" aria-hidden="true"></span>
            {{ busy ? 'Đang đăng nhập...' : 'Đăng nhập' }}
          </AppButton>
        </form>

        <div class="divider"><span>hoặc</span></div>

        <router-link to="/home" class="btn btn-light w-100 shop-link">
          <i class="bi bi-shop me-1"></i> Tiếp tục mua sắm như khách
          <i class="bi bi-arrow-right ms-1"></i>
        </router-link>

        <p class="hint">
          Tài khoản mẫu: <b>dung / 123456</b> (ADMIN). Quyền theo vai trò được cấu hình ở màn Phân quyền.
        </p>
      </div>

      <QuenMatKhauModal :show="hienQuenMatKhau" loai="NHAN_VIEN" @close="hienQuenMatKhau = false" @success="onDoiMatKhauThanhCong" />
    </main>
  </div>
</template>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  background: var(--c-bg);
}

/* ---- Hero ---- */
.login-hero {
  flex: 1 1 50%;
  flex-direction: column;
  justify-content: space-between;
  padding: var(--sp-6) 48px;
  color: #fff;
  background:
    radial-gradient(circle at 80% 20%, rgba(255,255,255,.12), transparent 45%),
    linear-gradient(145deg, var(--c-primary-light), var(--c-primary-darker));
  overflow: hidden;
}
.hero-brand, .mobile-brand { display: flex; align-items: center; gap: var(--sp-2); }
.brand-mark {
  width: 40px; height: 40px;
  display: inline-flex; align-items: center; justify-content: center;
  border-radius: var(--radius);
  background: rgba(255,255,255,.18);
  font-size: 20px;
}
.brand-name { font-size: 22px; font-weight: 700; letter-spacing: .3px; }
.hero-body { max-width: 460px; }
.hero-shoe {
  width: 100%; max-width: 360px;
  transform: rotate(-12deg);
  filter: drop-shadow(0 24px 32px rgba(0,0,0,.3));
  margin-bottom: var(--sp-5);
}
.hero-title { font-size: 30px; font-weight: 700; line-height: 1.3; margin-bottom: var(--sp-4); }
.hero-points { list-style: none; padding: 0; margin: 0; }
.hero-points li { display: flex; gap: var(--sp-2); margin-bottom: var(--sp-2); opacity: .92; }
.hero-foot { margin: 0; font-size: 13px; opacity: .7; }

/* ---- Form ---- */
.login-main {
  flex: 1 1 50%;
  display: flex; align-items: center; justify-content: center;
  padding: var(--sp-5) var(--sp-4);
}
.login-card {
  width: 100%; max-width: 400px;
  background: var(--c-surface);
  border-radius: var(--radius);
  box-shadow: var(--shadow);
  padding: var(--sp-6) var(--sp-5);
}
.mobile-brand { justify-content: center; margin-bottom: var(--sp-4); color: var(--c-primary); }
.mobile-brand .brand-mark { background: var(--c-primary-subtle); }
.login-title { font-size: 26px; font-weight: 700; color: var(--c-text); margin-bottom: var(--sp-1); }
.login-sub { color: var(--c-text-muted); font-size: 14px; margin-bottom: var(--sp-5); }

.input-icon { position: relative; }
.input-icon > .bi {
  position: absolute; left: 12px; top: 50%; transform: translateY(-50%);
  color: var(--c-text-muted); pointer-events: none;
}
.input-icon .form-control { padding-left: 38px; padding-right: 40px; height: 44px; }
.pw-toggle {
  position: absolute; right: 6px; top: 50%; transform: translateY(-50%);
  border: 0; background: transparent; color: var(--c-text-muted);
  padding: 4px 8px; border-radius: var(--radius-sm);
}
.pw-toggle:hover { color: var(--c-text); }
.pw-toggle:focus-visible { outline: none; box-shadow: var(--focus-ring); }

.btn-lg-login { height: 44px; font-weight: 600; }

.divider {
  display: flex; align-items: center; gap: var(--sp-3);
  margin: var(--sp-4) 0; color: var(--c-text-muted); font-size: 13px;
}
.divider::before, .divider::after { content: ''; flex: 1; height: 1px; background: var(--c-border); }

.shop-link { color: var(--c-primary); font-weight: 500; }
.hint { color: var(--c-text-muted); font-size: 12px; text-align: center; margin: var(--sp-4) 0 0; }
</style>
