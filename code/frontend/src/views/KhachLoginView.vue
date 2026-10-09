<template>
  <div class="container mt-5" style="max-width: 400px;">
    <h2>Đăng nhập Khách hàng</h2>
    <form @submit.prevent="submit">
      <div class="mb-3">
        <label class="form-label">Email hoặc Số điện thoại</label>
        <input type="text" class="form-control" v-model="taiKhoan" required />
      </div>
      <div class="mb-3">
        <label class="form-label">Mật khẩu</label>
        <input type="password" class="form-control" v-model="matKhau" required />
      </div>
      <button type="submit" class="btn btn-primary">Đăng nhập</button>
      <div class="mt-2 text-danger" v-if="error">{{ error }}</div>
    </form>
    <div class="mt-3">Chưa có tài khoản? <router-link to="/dang-ky">Đăng ký</router-link></div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useCustomerAuth } from '../composables/useCustomerAuth'

const router = useRouter()
const { login } = useCustomerAuth()
const taiKhoan = ref('')
const matKhau = ref('')
const error = ref('')

async function submit() {
  error.value = ''
  try {
    await login(taiKhoan.value, matKhau.value)
    router.push('/tai-khoan')
  } catch (err) {
    error.value = err.response?.data?.message || 'Lỗi đăng nhập'
  }
}
</script>
