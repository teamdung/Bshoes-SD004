<script setup>
// #186: Chương trình giảm giá theo sản phẩm (trước là tab trong màn Khuyến mãi) — trang riêng trong nhóm "Khuyến mãi".
import AppShell from '../components/layout/AppShell.vue'
import ChuongTrinhPanel from '../components/panels/ChuongTrinhPanel.vue'
</script>

<template>
  <AppShell>
    <h5 class="fw-bold mb-3"><i class="bi bi-lightning-charge"></i> Chương trình giảm giá</h5>
    <ChuongTrinhPanel />
  </AppShell>
</template>
