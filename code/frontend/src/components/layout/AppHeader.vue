<script setup>
import BrandLogo from '../ui/BrandLogo.vue'
import ChuongNhanVien from '../ca/ChuongNhanVien.vue'
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { useLayout } from '../../composables/useLayout'
import { useAuth } from '../../composables/useAuth'
const { toggleSidebar } = useLayout()
const { user, allowed } = useAuth()
const route = useRoute()

// #224: bấm ô tên người dùng → vào thẳng màn Hệ thống (bỏ khỏi menu trái), chỉ với người có quyền màn he-thong
const coHeThong = computed(() => allowed.value.includes('he-thong'))
const trongHeThong = computed(() => route.path.startsWith('/he-thong'))
</script>

<template>
  <header class="app-header d-flex align-items-center justify-content-between px-3">
    <div class="d-flex align-items-center gap-2">
      <button class="hamburger" type="button" title="Thu gọn / mở menu" @click="toggleSidebar">
        <i class="bi bi-list"></i>
      </button>
      <RouterLink to="/" class="text-decoration-none"><BrandLogo :size="32" toi khau-hieu="Quản lý cửa hàng giày" /></RouterLink>
    </div>

    <div class="d-flex align-items-center gap-2">
      <RouterLink to="/home" class="store-link d-none d-sm-inline-flex align-items-center gap-1" title="Xem cửa hàng">
        <i class="bi bi-shop"></i> <span>Xem cửa hàng</span>
      </RouterLink>
      <ChuongNhanVien v-if="user" />   <!-- #226 -->
      <!-- #270: Admin bấm tên → Hệ thống (như cũ); quản lý / nhân viên bấm tên → thông tin tài khoản của mình -->
      <component :is="user ? RouterLink : 'div'" :to="user ? (coHeThong ? '/he-thong' : '/tai-khoan-cua-toi') : undefined"
                 class="user-chip d-flex align-items-center gap-2 text-decoration-none" :class="{ 'co-menu': !!user, 'dang-o': coHeThong ? trongHeThong : route.path === '/tai-khoan-cua-toi' }"
                 :title="user ? (coHeThong ? 'Hệ thống' : 'Thông tin tài khoản của tôi') : undefined" data-testid="user-chip">
        <i class="bi bi-person-circle"></i>
        <span>{{ user?.ten || 'Khách' }}</span>
        <span v-if="user?.vaiTro" class="badge bg-light text-dark ms-1">{{ user.vaiTro }}</span>
      </component>
    </div>
  </header>
</template>

<style scoped>
.app-header {
  height: var(--header-h);
  min-height: var(--header-h);
  background: var(--c-primary);
  box-shadow: var(--shadow-sm);
  z-index: 20;
}

.hamburger {
  border: none;
  background: transparent;
  color: #fff;
  font-size: 1.4rem;
  line-height: 1;
  padding: 4px 8px;
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: background-color var(--transition);
}
.hamburger:hover { background: rgba(255, 255, 255, 0.15); }

.user-chip {
  color: rgba(255, 255, 255, 0.9);
  font-size: 0.85rem;
  background: rgba(255, 255, 255, 0.12);
  padding: 4px 12px;
  border-radius: var(--radius-pill);
}

.user-chip i {
  font-size: 1rem;
}
.user-chip.co-menu { border: 0; cursor: pointer; transition: background-color var(--transition); }
.user-chip.co-menu:hover, .user-chip.dang-o { background: rgba(255, 255, 255, 0.22); }

.store-link {
  color: #fff;
  text-decoration: none;
  font-size: 0.82rem;
  background: rgba(255, 255, 255, 0.12);
  padding: 4px 12px;
  border-radius: var(--radius-pill);
  transition: background-color var(--transition);
}
.store-link:hover { background: rgba(255, 255, 255, 0.22); }
</style>
