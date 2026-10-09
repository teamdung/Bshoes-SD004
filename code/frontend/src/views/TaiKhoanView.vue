<template>
  <div class="container mt-5">
    <h2>Tài khoản của tôi</h2>
    <div class="mt-3">
      <h4>Thông tin cá nhân</h4>
      <div v-if="profile">
        <p>Tên: {{ profile.ten }}</p>
        <p>Email: {{ profile.email }}</p>
        <p>SĐT: {{ profile.sdt }}</p>
      </div>
      <h4>Sổ địa chỉ</h4>
      <ul>
        <li v-for="dc in diachis" :key="dc.id">{{ dc.thanhPho }} - {{ dc.phuong }} - {{ dc.diaChiThem }}</li>
      </ul>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { authApi } from '../api/auth'
import { useCustomerAuth } from '../composables/useCustomerAuth'
import { useRouter } from 'vue-router'

const { isAuthed, getToken } = useCustomerAuth()
const router = useRouter()

const profile = ref(null)
const diachis = ref([])

onMounted(async () => {
  if (!isAuthed.value) {
    router.push('/dang-nhap')
    return
  }
  const token = getToken()
  profile.value = await authApi.khachMe(token)
  diachis.value = await authApi.khachGetDiaChi(token)
})
</script>
