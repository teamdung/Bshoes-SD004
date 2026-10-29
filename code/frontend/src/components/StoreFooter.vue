<script setup>
// Footer dùng chung cho mọi trang storefront (UC-AD-48): link chính sách, liên hệ. Ngưỡng miễn phí
// ship đọc từ server (bảng phí ship thật) thay vì ghi cứng.
import { ref, onMounted } from 'vue'
import { gioHangApi } from '../api/gioHang'
import { CUA_HANG } from '../config/cuaHang'
import { TRANG_CHINH_SACH, soLieuChinhSach, nguongMienPhiShip } from '../utils/chinhSach'
import { vnd } from '../utils/format'

const soLieu = ref(soLieuChinhSach())
onMounted(async () => {
  try { soLieu.value = soLieuChinhSach(await gioHangApi.chinhSach()) } catch { /* giữ mặc định */ }
})
const link = (slug) => `/chinh-sach/${slug}`
const ten = (slug) => TRANG_CHINH_SACH.find(t => t.slug === slug)?.ten
</script>

<template>
  <footer class="shop-foot pt-4">
    <div class="container">
      <div class="row g-4 pb-4">
        <div class="col-12 col-md-4">
          <div class="foot-brand mb-2">{{ CUA_HANG.ten }}</div>
          <p class="text-muted small mb-2">{{ CUA_HANG.moTa }}</p>
          <div class="small"><i class="bi bi-geo-alt"></i> {{ CUA_HANG.diaChi }}</div>
          <div class="small"><i class="bi bi-telephone"></i> Hotline: <a :href="`tel:${CUA_HANG.hotline.replace(/\s/g, '')}`">{{ CUA_HANG.hotline }}</a></div>
          <div class="small"><i class="bi bi-envelope"></i> <a :href="`mailto:${CUA_HANG.email}`">{{ CUA_HANG.email }}</a></div>
        </div>
        <div class="col-6 col-md-3">
          <h6>Chính sách</h6>
          <router-link :to="link('doi-tra')">Đổi trả trong {{ soLieu.hanTraHangNgay }} ngày</router-link>
          <router-link :to="link('bao-hanh')">{{ ten('bao-hanh') }}</router-link>
          <router-link :to="link('van-chuyen')">{{ ten('van-chuyen') }}</router-link>
          <router-link :to="link('thanh-toan')">{{ ten('thanh-toan') }}</router-link>
        </div>
        <div class="col-6 col-md-3">
          <h6>Hỗ trợ khách hàng</h6>
          <router-link :to="link('bao-mat')">{{ ten('bao-mat') }}</router-link>
          <router-link :to="link('dieu-khoan')">{{ ten('dieu-khoan') }}</router-link>
          <router-link :to="link('lien-he')">{{ ten('lien-he') }}</router-link>
          <router-link to="/doi-tra">Gửi yêu cầu đổi trả</router-link>
        </div>
        <div class="col-12 col-md-2">
          <h6>Mua sắm</h6>
          <router-link to="/gio-hang">Theo dõi đơn hàng</router-link>
          <span v-if="nguongMienPhiShip(soLieu.phiShip)" class="d-block small text-muted">
            Miễn phí ship đơn từ {{ vnd(nguongMienPhiShip(soLieu.phiShip)) }}
          </span>
        </div>
      </div>
    </div>
    <div class="foot-bar text-center py-2">© 2026 {{ CUA_HANG.ten }} — Cửa hàng giày chính hãng</div>
  </footer>
</template>

<style scoped>
.shop-foot { width: 100%; background: #fff; border-top: 1px solid #e5e9ef; margin-top: 24px; }
.shop-foot h6 { font-weight: 700; font-size: 14px; margin-bottom: 8px; }
.shop-foot a { display: block; color: #4b5563; font-size: 13px; padding: 2px 0; text-decoration: none; }
.shop-foot .small a { display: inline; }
.shop-foot a:hover { color: #0B895A; }
.foot-brand { color: #0B895A; font-weight: 800; font-size: 20px; }
.foot-bar { background: #0B895A; color: #fff; font-size: 12px; }
</style>
