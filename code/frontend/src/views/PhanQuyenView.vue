<script setup>
// #182: Phân quyền + Vai trò (trước là 2 tab trong màn Nhân viên) — trang riêng trong nhóm "Tài khoản" ở menu trái,
// theo quyền màn Nhân viên.
import { ref } from 'vue'
import AppShell from '../components/layout/AppShell.vue'
import PhanQuyenPanel from '../components/panels/PhanQuyenPanel.vue'
import VaiTroPanel from '../components/panels/VaiTroPanel.vue'

const tab = ref('quyen')
</script>

<template>
  <AppShell>
    <h5 class="fw-bold mb-3"><i class="bi bi-shield-lock"></i> Phân quyền</h5>
    <div class="pq-tabs mb-3">
      <button class="pq-tab" :class="{ active: tab === 'quyen' }" @click="tab = 'quyen'">Quyền theo nhân viên</button>
      <button class="pq-tab" :class="{ active: tab === 'vaitro' }" @click="tab = 'vaitro'">Vai trò (template)</button>
    </div>
    <PhanQuyenPanel v-if="tab === 'quyen'" />
    <VaiTroPanel v-if="tab === 'vaitro'" />
  </AppShell>
</template>

<style scoped>
.pq-tabs { display: flex; gap: 4px; }
.pq-tab { border: 1px solid #e5e9ef; background: #eef1f4; color: #6b7280; border-radius: 8px; padding: 8px 20px; font-size: 13px; font-weight: 600; cursor: pointer; }
.pq-tab.active { background: var(--c-primary, #0F52BA); color: #fff; border-color: var(--c-primary, #0F52BA); }
</style>
