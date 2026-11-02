<script setup>
// "Hoặc tiếp tục với" Google / Zalo (UC-AD-70), như Shopee / Tiki.
// - Google: có Client ID → nút Google Identity Services thật; chưa có → hộp "Chọn tài khoản" mô phỏng.
// - Zalo: có App ID → chuyển sang Zalo OAuth v4 (PKCE), quay về /dang-nhap/zalo; chưa có → hộp Zalo mô phỏng.
import { ref, onMounted, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { authApi } from '../../api/auth'
import { useCustomerAuth } from '../../composables/useCustomerAuth'
import { loiServer } from '../../utils/taiKhoan'
import { chuanSdt, taoVerifier, taoChallenge, linkZalo, taiKhoanDaDung, nhoTaiKhoan } from '../../utils/dangNhap'
import AppModal from './AppModal.vue'

const emit = defineEmits(['xong'])
const route = useRoute()
const { persist } = useCustomerAuth()
const ch = ref(null)                // cấu hình từ /auth/khach/dang-nhap/cau-hinh
const khungGoogle = ref(null)
const loi = ref('')
const dangGui = ref(false)

async function xong(promise, nho) {
  loi.value = ''
  dangGui.value = true
  try {
    persist(await promise)
    if (nho) nhoTaiKhoan(nho.loai, nho.tk)
    // không tự đóng hộp trước khi chuyển trang: đóng (có hiệu ứng) rồi unmount ngay làm bootstrap lỗi;
    // AppModal tự dọn khi trang đổi
    emit('xong')
  } catch (e) {
    loi.value = loiServer(e, 'Đăng nhập thất bại, vui lòng thử lại')
  } finally {
    dangGui.value = false
  }
}

// ---------- Google ----------
const moGoogle = ref(false)
const gg = ref({ email: '', ten: '' })
const ggDaDung = ref([])
function batGoogle() {
  if (!ch.value?.google?.giaLap) return
  ggDaDung.value = taiKhoanDaDung('google')
  gg.value = { email: '', ten: '' }
  loi.value = ''
  moGoogle.value = true
}
function chonGoogle(email, ten) {
  const e = String(email || '').trim().toLowerCase()
  if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(e)) { loi.value = 'Nhập địa chỉ Gmail hợp lệ'; return }
  xong(authApi.khachGoogle(`gia-lap:${e}:${String(ten || '').trim()}`), { loai: 'google', tk: { id: e, ten: ten || e } })
}

function taiGis() {
  if (window.google?.accounts?.id) return Promise.resolve()
  return new Promise((resolve, reject) => {
    const s = document.createElement('script')
    s.src = 'https://accounts.google.com/gsi/client'
    s.async = true
    s.onload = resolve
    s.onerror = () => reject(new Error('Không tải được Google'))
    document.head.appendChild(s)
  })
}

// ---------- Zalo ----------
const moZalo = ref(false)
const zl = ref({ sdt: '', ten: '' })
const zlDaDung = ref([])
async function batZalo() {
  const z = ch.value?.zalo
  if (!z?.bat) return
  if (z.giaLap) {
    zlDaDung.value = taiKhoanDaDung('zalo')
    zl.value = { sdt: '', ten: '' }
    loi.value = ''
    moZalo.value = true
    return
  }
  // Zalo thật: PKCE, giữ verifier + chỗ quay lại trong sessionStorage cho trang /dang-nhap/zalo
  const verifier = taoVerifier()
  const state = taoVerifier().slice(0, 16)
  sessionStorage.setItem('bshoes_zalo_pkce', JSON.stringify({ verifier, state, redirect: route.query.redirect || '' }))
  window.location.href = linkZalo(z.appId, `${window.location.origin}/dang-nhap/zalo`, await taoChallenge(verifier), state)
}
function chonZalo(sdt, ten) {
  const s = chuanSdt(sdt)
  if (!s) { loi.value = 'Nhập số điện thoại Zalo hợp lệ'; return }
  xong(authApi.khachZaloGiaLap(s, String(ten || '').trim()), { loai: 'zalo', tk: { id: s, ten: ten || s } })
}

onMounted(async () => {
  try { ch.value = await authApi.khachDangNhapCauHinh() } catch { ch.value = null }
  const g = ch.value?.google
  if (g?.bat && !g.giaLap && g.clientId) {
    try {
      await taiGis()
      await nextTick()
      window.google.accounts.id.initialize({ client_id: g.clientId, callback: r => xong(authApi.khachGoogle(r.credential)) })
      // nút GIS rộng tối thiểu 200px và chữ tiếng Việt dài → đặt cả hàng, rộng bằng khung
      const rong = Math.min(400, Math.max(200, khungGoogle.value?.offsetWidth || 320))
      window.google.accounts.id.renderButton(khungGoogle.value, { theme: 'outline', size: 'large', text: 'continue_with', width: rong, locale: 'vi' })
    } catch {
      loi.value = 'Không tải được nút đăng nhập Google.'
    }
  }
})
</script>

<template>
  <div v-if="ch && (ch.google.bat || ch.zalo.bat)" class="mxh">
    <div class="mxh-hoac"><span>HOẶC</span></div>
    <div class="mxh-nut" :class="{ doc: ch.google.bat && !ch.google.giaLap }">
      <template v-if="ch.google.bat">
        <div v-if="!ch.google.giaLap" ref="khungGoogle" class="gg-that" data-testid="google-that"></div>
        <button v-else type="button" class="btn-mxh" data-testid="nut-google" @click="batGoogle">
          <svg width="18" height="18" viewBox="0 0 48 48" aria-hidden="true"><path fill="#FFC107" d="M43.6 20.5H42V20H24v8h11.3C33.7 32.7 29.2 36 24 36c-6.6 0-12-5.4-12-12s5.4-12 12-12c3.1 0 5.8 1.2 7.9 3.1l5.7-5.7C34 6.1 29.3 4 24 4 12.9 4 4 12.9 4 24s8.9 20 20 20 20-8.9 20-20c0-1.3-.1-2.4-.4-3.5z"/><path fill="#FF3D00" d="m6.3 14.7 6.6 4.8C14.7 15.1 19 12 24 12c3.1 0 5.8 1.2 7.9 3.1l5.7-5.7C34 6.1 29.3 4 24 4 16.3 4 9.7 8.3 6.3 14.7z"/><path fill="#4CAF50" d="M24 44c5.2 0 9.9-2 13.4-5.2l-6.2-5.2C29.2 35.1 26.7 36 24 36c-5.2 0-9.6-3.3-11.3-8l-6.5 5C9.5 39.6 16.2 44 24 44z"/><path fill="#1976D2" d="M43.6 20.5H42V20H24v8h11.3c-.8 2.2-2.2 4.2-4.1 5.6l6.2 5.2C37 39.2 44 34 44 24c0-1.3-.1-2.4-.4-3.5z"/></svg>
          Google
        </button>
      </template>
      <button v-if="ch.zalo.bat" type="button" class="btn-mxh" data-testid="nut-zalo" @click="batZalo">
        <span class="zalo-logo">Zalo</span> Zalo
      </button>
    </div>
    <div v-if="loi && !moGoogle && !moZalo" class="alert alert-danger py-1 px-2 small mt-2 mb-0" role="alert">{{ loi }}</div>

    <!-- hộp chọn tài khoản Google mô phỏng -->
    <AppModal :open="moGoogle" @update:open="v => (moGoogle = v)" title="Đăng nhập bằng Google">
      <div class="gg-hop">
        <div class="text-center mb-2">
          <div class="fs-5">Chọn tài khoản</div>
          <div class="small text-muted">để tiếp tục tới <b>BShoes</b></div>
        </div>
        <button v-for="t in ggDaDung" :key="t.id" type="button" class="gg-tk" :disabled="dangGui" @click="chonGoogle(t.id, t.ten)">
          <span class="gg-av">{{ (t.ten || t.id).charAt(0).toUpperCase() }}</span>
          <span class="text-start"><span class="d-block fw-semibold">{{ t.ten }}</span><span class="small text-muted">{{ t.id }}</span></span>
        </button>
        <div class="small fw-semibold mt-2 mb-1">{{ ggDaDung.length ? 'Sử dụng một tài khoản khác' : 'Tài khoản Google' }}</div>
        <input v-model="gg.email" class="form-control form-control-sm mb-2" placeholder="Email hoặc số điện thoại Gmail" aria-label="Email Google" data-testid="gg-email">
        <input v-model="gg.ten" class="form-control form-control-sm" placeholder="Họ tên (như trên tài khoản Google)" aria-label="Tên Google" data-testid="gg-ten">
        <div v-if="loi" class="alert alert-danger py-1 px-2 small mt-2 mb-0">{{ loi }}</div>
      </div>
      <template #footer>
        <button class="btn btn-outline-secondary" @click="moGoogle = false">Hủy</button>
        <button class="btn btn-primary" :disabled="dangGui" data-testid="gg-tiep" @click="chonGoogle(gg.email, gg.ten)">Tiếp tục</button>
      </template>
    </AppModal>

    <!-- hộp đăng nhập Zalo mô phỏng -->
    <AppModal :open="moZalo" @update:open="v => (moZalo = v)" title="Đăng nhập với Zalo">
      <div class="zl-hop">
        <div class="zl-dau"><span class="zalo-logo lon">Zalo</span><div class="small">BShoes muốn truy cập <b>tên</b> và <b>ảnh đại diện</b> Zalo của bạn</div></div>
        <button v-for="t in zlDaDung" :key="t.id" type="button" class="gg-tk" :disabled="dangGui" @click="chonZalo(t.id, t.ten)">
          <span class="gg-av zl">{{ (t.ten || 'Z').charAt(0).toUpperCase() }}</span>
          <span class="text-start"><span class="d-block fw-semibold">{{ t.ten }}</span><span class="small text-muted">{{ t.id }}</span></span>
        </button>
        <input v-model="zl.sdt" class="form-control form-control-sm mb-2 mt-2" inputmode="tel" placeholder="Số điện thoại Zalo" aria-label="Số điện thoại Zalo" data-testid="zl-sdt">
        <input v-model="zl.ten" class="form-control form-control-sm" placeholder="Tên Zalo" aria-label="Tên Zalo" data-testid="zl-ten">
        <div v-if="loi" class="alert alert-danger py-1 px-2 small mt-2 mb-0">{{ loi }}</div>
      </div>
      <template #footer>
        <button class="btn btn-outline-secondary" @click="moZalo = false">Từ chối</button>
        <button class="btn btn-zalo" :disabled="dangGui" data-testid="zl-cho-phep" @click="chonZalo(zl.sdt, zl.ten)">Cho phép</button>
      </template>
    </AppModal>
  </div>
</template>

<style scoped>
.mxh { margin-top: 16px; }
.mxh-hoac { display: flex; align-items: center; gap: 10px; color: #9aa4b2; font-size: 12px; margin-bottom: 12px; }
.mxh-hoac::before, .mxh-hoac::after { content: ''; flex: 1; border-top: 1px solid #e5e9ef; }
.mxh-nut { display: flex; gap: 10px; justify-content: center; }
/* Google thật: hai nút xếp dọc, mỗi nút rộng hết khung */
.mxh-nut.doc { flex-direction: column; align-items: stretch; }
.gg-that { display: flex; justify-content: center; min-height: 44px; }
.mxh-nut.doc .btn-mxh { flex: none; padding: 9px 10px; }
.btn-mxh { flex: 1; display: flex; align-items: center; justify-content: center; gap: 8px; border: 1px solid #dadce0; background: #fff; border-radius: 6px; padding: 8px 10px; font-weight: 500; }
.btn-mxh:hover { background: #f8f9fa; }
.zalo-logo { background: #0068FF; color: #fff; font-weight: 800; font-size: 10px; border-radius: 4px; padding: 2px 4px; }
.zalo-logo.lon { font-size: 16px; padding: 4px 8px; border-radius: 8px; }
.gg-tk { width: 100%; display: flex; align-items: center; gap: 10px; border: none; border-bottom: 1px solid #eee; background: none; padding: 8px 4px; }
.gg-tk:hover { background: #f8f9fa; }
.gg-av { width: 32px; height: 32px; border-radius: 50%; background: #8E24AA; color: #fff; display: flex; align-items: center; justify-content: center; font-weight: 700; flex: none; }
.gg-av.zl { background: #0068FF; }
.zl-dau { display: flex; gap: 10px; align-items: center; background: #E8F1FF; border-radius: 8px; padding: 8px; }
.btn-zalo { background: #0068FF; color: #fff; }
.btn-zalo:hover { background: #0057d6; color: #fff; }
</style>
