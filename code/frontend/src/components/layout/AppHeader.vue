<script setup>
import BrandLogo from '../ui/BrandLogo.vue'
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { useLayout } from '../../composables/useLayout'
import { useAuth } from '../../composables/useAuth'
const { toggleSidebar } = useLayout()
const { user, allowed } = useAuth()
const route = useRoute()
const router = useRouter()

// #224: bấm ô tên người dùng → menu có "Hệ thống" (bỏ khỏi menu trái), chỉ với người có quyền màn he-thong
const coHeThong = computed(() => allowed.value.includes('he-thong'))
const moMenu = ref(false)
const khung = ref(null)
const trongHeThong = computed(() => route.path.startsWith('/he-thong'))
function bamTen() { if (coHeThong.value) moMenu.value = !moMenu.value }
function den(duong) { moMenu.value = false; router.push(duong) }
function ngoai(e) { if (moMenu.value && khung.value && !khung.value.contains(e.target)) moMenu.value = false }
function phim(e) { if (e.key === 'Escape') moMenu.value = false }
onMounted(() => { document.addEventListener('click', ngoai); document.addEventListener('keydown', phim) })
onBeforeUnmount(() => { document.removeEventListener('click', ngoai); document.removeEventListener('keydown', phim) })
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
      <div ref="khung" class="position-relative">
        <component :is="coHeThong ? 'button' : 'div'" :type="coHeThong ? 'button' : undefined"
                   class="user-chip d-flex align-items-center gap-2" :class="{ 'co-menu': coHeThong, 'dang-o': trongHeThong || moMenu }"
                   :aria-expanded="coHeThong ? moMenu : undefined" aria-haspopup="menu" data-testid="user-chip" @click="bamTen">
          <i class="bi bi-person-circle"></i>
          <span>{{ user?.ten || 'Khách' }}</span>
          <span v-if="user?.vaiTro" class="badge bg-light text-dark ms-1">{{ user.vaiTro }}</span>
          <i v-if="coHeThong" class="bi mui" :class="moMenu ? 'bi-chevron-up' : 'bi-chevron-down'"></i>
        </component>
        <div v-if="moMenu" class="user-menu shadow" role="menu" data-testid="user-menu">
          <button type="button" class="user-menu-item" :class="{ active: trongHeThong }" role="menuitem" data-testid="menu-he-thong" @click="den('/he-thong')">
            <i class="bi bi-gear"></i> Hệ thống
          </button>
        </div>
      </div>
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
.user-chip .mui { font-size: 0.75rem; }
.user-menu {
  position: absolute; right: 0; top: calc(100% + 6px); min-width: 200px; z-index: 1050;
  background: #fff; border-radius: var(--radius-sm, 6px); padding: 6px;
}
.user-menu-item {
  display: flex; align-items: center; gap: 10px; width: 100%; border: 0; background: none; text-align: left;
  padding: 8px 12px; border-radius: var(--radius-sm, 6px); color: #1F2933; font-size: 0.9rem;
}
.user-menu-item:hover { background: #EEF3FC; }
.user-menu-item.active { background: #E3ECFB; color: var(--c-primary); font-weight: 600; }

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
