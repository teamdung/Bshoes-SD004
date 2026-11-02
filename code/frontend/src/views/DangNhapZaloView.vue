<script setup>
// /dang-nhap/zalo — Zalo OAuth v4 trả khách về đây kèm ?code=&state= (UC-AD-70, chỉ khi có App ID thật).
// Đổi code + code_verifier (PKCE, lưu lúc bấm nút Zalo) lấy phiên khách ở backend.
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { authApi } from '../api/auth'
import { useCustomerAuth } from '../composables/useCustomerAuth'
import { loiServer, duongDanQuayLai } from '../utils/taiKhoan'

const route = useRoute()
const router = useRouter()
const { persist } = useCustomerAuth()
const loi = ref('')

onMounted(async () => {
  let pkce = null
  try { pkce = JSON.parse(sessionStorage.getItem('bshoes_zalo_pkce') || 'null') } catch { pkce = null }
  sessionStorage.removeItem('bshoes_zalo_pkce')
  if (!route.query.code || !pkce || pkce.state !== route.query.state) {
    loi.value = 'Phiên đăng nhập Zalo không hợp lệ hoặc đã hết hạn, vui lòng thử lại.'
    return
  }
  try {
    persist(await authApi.khachZalo(route.query.code, pkce.verifier))
    router.replace(duongDanQuayLai(pkce.redirect))
  } catch (e) {
    loi.value = loiServer(e, 'Đăng nhập Zalo thất bại, vui lòng thử lại.')
  }
})
</script>

<template>
  <div class="d-flex align-items-center justify-content-center" style="min-height:100vh;background: var(--bg-store)">
    <div class="card p-4 text-center" style="max-width:380px;border:none;border-radius:14px">
      <template v-if="!loi"><div class="spinner-border text-primary mx-auto"></div><div class="mt-2">Đang đăng nhập bằng Zalo…</div></template>
      <template v-else>
        <div class="text-danger mb-3">{{ loi }}</div>
        <router-link to="/dang-nhap" class="btn btn-primary">Về trang đăng nhập</router-link>
      </template>
    </div>
  </div>
</template>
