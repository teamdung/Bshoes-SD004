<script setup>
// Nút "Đăng nhập bằng Google" (UC-AD-62) cho trang đăng nhập / đăng ký khách.
// Google Identity Services trả ID token → backend xác minh với Google → phiên khách như đăng nhập
// thường. Chưa cấu hình Client ID (GOOGLE_CLIENT_ID) thì nút không hiện. Chế độ giả lập (chỉ khi
// backend bật bshoes.google.gia-lap) thay nút Google bằng ô nhập email @gia-lap.test để chạy thử.
import { ref, onMounted, nextTick } from 'vue'
import { authApi } from '../../api/auth'
import { useCustomerAuth } from '../../composables/useCustomerAuth'
import { loiServer } from '../../utils/taiKhoan'

const emit = defineEmits(['xong'])
const { persist } = useCustomerAuth()
const cauHinh = ref(null)
const khung = ref(null)
const loi = ref('')
const dangGui = ref(false)
const giaLap = ref({ email: '', ten: '' })

async function guiToken(idToken) {
  loi.value = ''
  dangGui.value = true
  try {
    persist(await authApi.khachGoogle(idToken))
    emit('xong')
  } catch (e) {
    loi.value = loiServer(e, 'Đăng nhập Google thất bại, vui lòng thử lại')
  } finally {
    dangGui.value = false
  }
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

onMounted(async () => {
  try { cauHinh.value = await authApi.khachGoogleCauHinh() } catch { cauHinh.value = null }
  if (!cauHinh.value?.bat || cauHinh.value.giaLap || !cauHinh.value.clientId) return
  try {
    await taiGis()
    await nextTick()
    window.google.accounts.id.initialize({ client_id: cauHinh.value.clientId, callback: r => guiToken(r.credential) })
    window.google.accounts.id.renderButton(khung.value, { theme: 'outline', size: 'large', text: 'continue_with', width: 340, locale: 'vi' })
  } catch {
    loi.value = 'Không tải được nút đăng nhập Google.'
  }
})

function guiGiaLap() {
  const email = giaLap.value.email.trim()
  guiToken(`gia-lap:${email}:${email}:${giaLap.value.ten.trim() || 'Khách Google'}`)
}
</script>

<template>
  <div v-if="cauHinh?.bat" class="ggl">
    <div class="ggl-hoac"><span>hoặc</span></div>
    <div v-if="!cauHinh.giaLap" ref="khung" class="d-flex justify-content-center" data-testid="google-btn"></div>
    <div v-else class="ggl-gia-lap">
      <div class="small text-muted mb-1"><i class="bi bi-google"></i> Đăng nhập Google — <b>chế độ giả lập</b> (chỉ để chạy thử)</div>
      <div class="input-group input-group-sm">
        <input v-model="giaLap.email" class="form-control" placeholder="ten@gia-lap.test" aria-label="Email Google giả lập">
        <input v-model="giaLap.ten" class="form-control" placeholder="Tên" aria-label="Tên Google giả lập">
        <button type="button" class="btn btn-outline-secondary" :disabled="dangGui || !giaLap.email" @click="guiGiaLap">Tiếp tục với Google</button>
      </div>
    </div>
    <div v-if="loi" class="alert alert-danger py-1 px-2 small mt-2 mb-0" role="alert">{{ loi }}</div>
  </div>
</template>

<style scoped>
.ggl { margin-top: 14px; }
.ggl-hoac { display: flex; align-items: center; gap: 10px; color: #9aa4b2; font-size: 12px; margin-bottom: 12px; }
.ggl-hoac::before, .ggl-hoac::after { content: ''; flex: 1; border-top: 1px solid #e5e9ef; }
.ggl-gia-lap { border: 1px dashed #ced4da; border-radius: 8px; padding: 8px; }
</style>
