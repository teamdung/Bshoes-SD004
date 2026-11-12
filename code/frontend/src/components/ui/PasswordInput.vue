<script setup>
// Ô mật khẩu có nút hiện / ẩn — dùng cho các form tài khoản (đăng nhập, đăng ký, đổi mật khẩu, nhân viên).
import { ref } from 'vue'

defineProps({
  id: { type: String, required: true },
  autocomplete: { type: String, default: 'current-password' },
  placeholder: { type: String, default: '' },
  sm: { type: Boolean, default: false },   // cỡ nhỏ cho inspector
})
const model = defineModel({ type: String, default: '' })
const hien = ref(false)
</script>

<template>
  <div class="input-group" :class="{ 'input-group-sm': sm }">
    <input :id="id" v-model="model" :type="hien ? 'text' : 'password'" class="form-control"
           :autocomplete="autocomplete" :placeholder="placeholder" />
    <button type="button" class="btn btn-outline-secondary pw-toggle" @click="hien = !hien"
            :aria-label="hien ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'" :title="hien ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'">
      <i :class="hien ? 'bi bi-eye-slash' : 'bi bi-eye'"></i>
    </button>
  </div>
</template>

<style scoped>
.pw-toggle { border-color: var(--bs-border-color); color: #6c757d; background: #fff; }
.pw-toggle:hover { background: #f1f3f5; color: #212529; }
</style>
