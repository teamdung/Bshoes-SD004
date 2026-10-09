<template>
  <div class="container mt-5" style="max-width: 400px;">
    <h2>Đăng ký</h2>
    <form @submit.prevent="submit">
      <div class="mb-3">
        <label class="form-label">Tên khách hàng</label>
        <input type="text" class="form-control" v-model="form.ten" required />
      </div>
      <div class="mb-3">
        <label class="form-label">Email</label>
        <input type="email" class="form-control" v-model="form.email" required />
      </div>
      <div class="mb-3">
        <label class="form-label">Số điện thoại</label>
        <input type="text" class="form-control" v-model="form.sdt" required />
      </div>
      <div class="mb-3">
        <label class="form-label">Mật khẩu</label>
        <input type="password" class="form-control" v-model="form.matKhau" required />
      </div>
      <button type="submit" class="btn btn-primary">Đăng ký</button>
      <div class="mt-2 text-danger" v-if="error">{{ error }}</div>
    </form>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { authApi } from '../api/auth'

const router = useRouter()
const form = ref({ ten: '', email: '', sdt: '', matKhau: '' })
const error = ref('')

async function submit() {
  error.value = ''
  try {
    await authApi.khachRegister(form.value)
    router.push('/dang-nhap')
  } catch (err) {
    error.value = err.response?.data?.message || 'Lỗi đăng ký'
  }
}
</script>
