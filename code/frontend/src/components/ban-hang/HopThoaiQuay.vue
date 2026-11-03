<script setup>
// Hộp thoại nhẹ của màn bán tại quầy (VietQR, nhập mã, thêm khách): nền mờ, bấm ra ngoài để đóng.
const open = defineModel('open', { type: Boolean, default: false })
</script>

<template>
  <div v-if="open" class="bs-overlay" @click.self="open = false">
    <div class="bs-modal"><slot /></div>
  </div>
</template>

<style scoped>
.bs-overlay { position: fixed; inset: 0; background: rgba(15,23,20,.5); display: flex; align-items: center; justify-content: center; z-index: 1080; }
.bs-modal { background: #fff; border-radius: 12px; padding: 20px; width: 340px; max-width: 92vw; box-shadow: 0 20px 50px rgba(0,0,0,.3); }
</style>
