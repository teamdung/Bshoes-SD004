<script setup>
// Footer chung của storefront (UC-AD-48): link các trang chính sách, hỗ trợ, liên hệ.
// Số liệu (freeship, đổi trả) lấy từ /api/gio-hang/chinh-sach để khớp luật trong code.
import BrandLogo from './BrandLogo.vue'
import { computed } from 'vue'
import { useChinhSach } from '../../composables/useChinhSach'
import { camKetNgan, TRANG_CHINH_SACH } from '../../utils/chinhSach'
import { CUA_HANG } from '../../config/cuaHang'
import NutHoTro from './NutHoTro.vue'
import BongBongSuKien from '../vong-quay/BongBongSuKien.vue'

const { chinhSach } = useChinhSach()
const camKet = computed(() => camKetNgan(chinhSach.value))
const nam = new Date().getFullYear()
const link = ma => `/chinh-sach/${ma}`
</script>

<template>
  <footer class="sf mt-4" aria-label="Chân trang cửa hàng">
    <div class="container pt-4">
      <div class="row g-4 pb-4">
        <div class="col-12 col-md-4">
          <router-link to="/home" class="sf-brand"><BrandLogo :size="34" khau-hieu="Bee Shoes · giày chính hãng" /></router-link>
          <p class="text-muted small mb-2 mt-1">{{ CUA_HANG.moTa }}</p>
          <p v-if="camKet" class="small mb-0"><i class="bi bi-truck" style="color:#0F52BA"></i> {{ camKet }}</p>
        </div>
        <nav class="col-6 col-md-3" aria-label="Chính sách">
          <h6>Chính sách</h6>
          <router-link v-for="t in TRANG_CHINH_SACH.filter(x => x.ma !== 'lien-he')" :key="t.ma" :to="link(t.ma)">{{ t.ten }}</router-link>
        </nav>
        <nav class="col-6 col-md-2" aria-label="Hỗ trợ khách hàng">
          <h6>Hỗ trợ</h6>
          <router-link to="/hoi-dap">Hỏi đáp thường gặp</router-link>
          <router-link to="/doi-tra">Gửi yêu cầu đổi trả</router-link>
          <router-link :to="{ path: '/tai-khoan', query: { tab: 'don-hang' } }">Đơn hàng của tôi</router-link>
          <router-link to="/gio-hang">Giỏ hàng</router-link>
          <router-link :to="link('lien-he')">Liên hệ</router-link>
        </nav>
        <div class="col-12 col-md-3">
          <h6>Liên hệ</h6>
          <div class="small text-muted"><i class="bi bi-geo-alt"></i> {{ CUA_HANG.diaChi }}</div>
          <a :href="`tel:${CUA_HANG.hotlineTel}`"><i class="bi bi-telephone"></i> {{ CUA_HANG.hotline }}</a>
          <a :href="`mailto:${CUA_HANG.email}`"><i class="bi bi-envelope"></i> {{ CUA_HANG.email }}</a>
          <div class="small text-muted"><i class="bi bi-clock"></i> {{ CUA_HANG.gioLamViec }}</div>
        </div>
      </div>
    </div>
    <div class="sf-bar text-center py-2">© {{ nam }} {{ CUA_HANG.ten }} — Cửa hàng giày chính hãng ·
      <router-link :to="link('dieu-khoan')">Điều khoản</router-link> ·
      <router-link :to="link('bao-mat')">Bảo mật</router-link>
    </div>
    <!-- UC-AD-61: nút hỗ trợ nổi — footer có ở mọi trang cửa hàng nên gắn ở đây -->
    <NutHoTro />
    <BongBongSuKien />   <!-- #230: vòng quay may mắn, nổi trên nút Hỗ trợ -->
  </footer>
</template>

<style scoped>
.sf { background:#fff; border-top:3px solid #F5B301; }
.sf a { text-decoration:none; }
.sf-brand { color:#0F52BA; font-weight:800; font-size:20px; }
.sf h6 { font-weight:700; font-size:14px; }
.sf nav a, .sf .col-md-3 > a { color:#6b7280; font-size:13px; display:block; padding:3px 0; }
.sf nav a:hover, .sf .col-md-3 > a:hover { color:#0F52BA; }
.sf-bar { background:linear-gradient(90deg,#08245C,#0B3485); color:rgba(255,255,255,.7); font-size:12px; }
.sf-bar a { color:#FFD666; }
</style>
