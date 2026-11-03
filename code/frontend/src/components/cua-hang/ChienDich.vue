<script setup>
// Vùng chiến dịch đầu trang chủ (UC-AD-72): xu hướng mua sắm | banner trượt | thẻ khuyến mãi,
// rồi dải danh mục nhanh. Mọi dữ liệu do trang chủ tải từ server và truyền vào.
import { useRouter } from 'vue-router'
import BannerTruot from '../ui/BannerTruot.vue'
import { duongDanSanPham, duongDanDanhMuc } from '../../utils/slug'
import { vnd } from '../../utils/format'
import { anhDuPhong } from '../../utils/cuaHang'

defineProps({
  xuHuong: { type: Array, default: () => [] },      // [{ hang, khoa, ten, brand, giaTu, p }]
  theKm: { type: Array, default: () => [] },        // [{ khoa, ten, img, giaTu, sale, p }]
  slides: { type: Array, default: () => [] },
  danhMuc: { type: Array, default: () => [] },      // [{ id, name, img }]
  dangChon: { type: Number, default: 0 },
  loiTat: { type: Array, default: () => [] },       // lối tắt cuối dải danh mục nhanh
  soMau: { type: Function, default: () => 0 },      // id danh mục → số mẫu
  anhDanhMuc: { type: Function, default: () => null },
})
const emit = defineEmits(['den', 'chon-danh-muc'])
const router = useRouter()
const hrefDanhMuc = c => router.resolve(duongDanDanhMuc(c?.name)).href
</script>

<template>
  <!-- nền sapphire tràn màn hình, xu hướng | banner trượt | thẻ khuyến mãi -->
  <section class="chien-dich">
    <img class="cd-tia trai d-none d-xxl-block" src="/tia-vang.svg" alt="">
    <img class="cd-tia phai d-none d-xxl-block" src="/tia-vang.svg" alt="">
    <div class="container">
      <div class="cd-luoi">
        <aside class="xu-huong d-none d-lg-flex" aria-labelledby="xh-tieu-de">
          <h6 id="xh-tieu-de"><i class="bi bi-fire"></i> XU HƯỚNG MUA SẮM</h6>
          <ol>
            <li v-for="x in xuHuong" :key="x.khoa">
              <router-link :to="duongDanSanPham(x.p)">
                <span class="xh-so">#{{ x.hang }}</span>
                <span class="xh-chu"><b>{{ x.ten }}</b><small>{{ x.brand }} · từ {{ vnd(x.giaTu) }}</small></span>
              </router-link>
            </li>
          </ol>
        </aside>
        <BannerTruot :slides="slides" @chon="s => emit('den', s.den)" />
        <div class="the-km">
          <router-link v-for="t in theKm" :key="t.khoa" :to="duongDanSanPham(t.p)" class="tk">
            <span class="tk-chu">
              <span class="tk-giam" :class="{ hot: !t.sale }">{{ t.sale ? `-${t.sale}%` : 'BÁN CHẠY' }}</span>
              <b>{{ t.ten }}</b><span class="tk-gia">{{ vnd(t.giaTu) }}</span>
            </span>
            <img :src="t.img" :alt="t.ten" loading="lazy" @error="anhDuPhong">
          </router-link>
        </div>
      </div>
      <!-- dải danh mục nhanh -->
      <nav class="dai-nhanh" aria-label="Danh mục nhanh">
        <a v-for="c in danhMuc" :key="c.id" :href="hrefDanhMuc(c)" :class="{ on: dangChon === c.id }" @click.prevent="emit('chon-danh-muc', c.id)">
          <span class="dn-anh"><img :src="anhDanhMuc(c.id) || c.img" :alt="c.name" loading="lazy" @error="anhDuPhong"></span>
          <b>{{ c.name }}</b><small>{{ soMau(c.id) }} mẫu</small>
        </a>
        <a v-for="l in loiTat" :key="l.ten" href="#" @click.prevent="emit('den', l.den)">
          <span class="dn-anh icon"><i class="bi" :class="l.icon"></i></span><b>{{ l.ten }}</b><small>{{ l.phu }}</small>
        </a>
      </nav>
    </div>
  </section>
</template>

<style scoped>
a { text-decoration:none; }
.chien-dich { position:relative; isolation:isolate; overflow-x:clip; padding-top:20px;
  background:
    radial-gradient(620px 320px at 10% 0%, rgba(245,179,1,.24), transparent 70%),
    radial-gradient(720px 380px at 92% 12%, rgba(46,111,214,.65), transparent 70%),
    url("/nen-giay-sang.svg") 0 0 / 680px 560px,
    var(--honeycomb-sang),
    linear-gradient(180deg,#0B3485 0%,#0F52BA 70%,#1A5FCB 100%);
  border-bottom-left-radius:50% 56px; border-bottom-right-radius:50% 56px; }
.cd-tia { position:absolute; z-index:-1; top:24px; width:210px; opacity:.85; pointer-events:none; }
.cd-tia.trai { left:max(-80px, calc(50% - 660px - 230px)); }
.cd-tia.phai { right:max(-80px, calc(50% - 660px - 230px)); top:200px; width:170px; }
.cd-luoi { display:grid; grid-template-columns:250px minmax(0,1fr) 250px; gap:14px; }
.xu-huong { flex-direction:column; background:#fff; border-radius:16px; padding:12px 6px 6px; box-shadow:0 18px 40px -18px rgba(4,20,60,.55); }
.xu-huong h6 { margin:0 8px 4px; padding-bottom:8px; border-bottom:2px solid #F5B301; font-size:12.5px; font-weight:800; letter-spacing:.06em; color:#0B3485; }
.xu-huong h6 i { color:#E5484D; }
.xu-huong ol { list-style:none; margin:0; padding:0; display:flex; flex-direction:column; flex:1; justify-content:space-between; }
.xu-huong li a { display:flex; gap:8px; padding:6px 8px; border-radius:10px; color:#1F2933; }
.xu-huong li a:hover { background:#F3F7FE; }
.xh-so { flex:none; width:24px; font-weight:800; font-size:13px; color:#0F52BA; }
.xu-huong li:nth-child(-n+3) .xh-so { color:#E8A317; }
.xh-chu { min-width:0; display:flex; flex-direction:column; }
.xh-chu b { font-size:13px; font-weight:600; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.xh-chu small { font-size:11.5px; color:#6B7280; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.the-km { display:flex; flex-direction:column; gap:12px; }
.tk { flex:1; display:flex; align-items:center; gap:8px; min-height:104px; padding:12px 12px 12px 16px; border-radius:16px; overflow:hidden;
  color:#fff; background:linear-gradient(135deg,#0F52BA,#06173F); border:1px solid rgba(255,255,255,.18);
  box-shadow:0 18px 36px -18px rgba(4,20,60,.6); transition:transform .15s; }
.tk:nth-child(2) { color:#2B1F00; background:linear-gradient(135deg,#F5B301,#FFD666); }
.tk:nth-child(3) { color:#0B3485; background:linear-gradient(135deg,#fff,#E8F0FC); }
.tk:hover { transform:translateY(-2px); color:inherit; }
.tk:nth-child(1):hover { color:#fff; }
.tk-chu { flex:1; min-width:0; display:flex; flex-direction:column; align-items:flex-start; gap:3px; }
.tk-chu b { font-size:13.5px; line-height:1.25; display:-webkit-box; -webkit-line-clamp:2; -webkit-box-orient:vertical; overflow:hidden; }
.tk-giam { background:#E5484D; color:#fff; font-weight:800; font-size:11.5px; border-radius:6px; padding:1px 7px; }
.tk-giam.hot { background:#F5B301; color:#2B1F00; }
.tk:nth-child(2) .tk-giam.hot { background:#0B3485; color:#fff; }
.tk-gia { font-weight:800; font-size:15px; }
.tk:nth-child(1) .tk-gia { color:#FFD666; }
.tk:nth-child(3) .tk-gia { color:#0F52BA; }
.tk img { flex:none; width:82px; height:82px; object-fit:contain; background:#fff; border-radius:50%; padding:6px; box-shadow:0 8px 18px -8px rgba(0,0,0,.45); }
.dai-nhanh { position:relative; z-index:2; display:flex; gap:4px; margin:16px 0 -52px; padding:12px; overflow-x:auto; scrollbar-width:none;
  background:#fff; border-radius:16px; border:1px solid rgba(15,82,186,.08); box-shadow:0 18px 40px -20px rgba(4,20,60,.45); }
.dai-nhanh::-webkit-scrollbar { display:none; }
.dai-nhanh a { flex:1 0 96px; display:flex; flex-direction:column; align-items:center; gap:2px; padding:6px 4px; border-radius:12px; text-align:center; color:#1F2933; }
.dai-nhanh a:hover, .dai-nhanh a.on { background:#F3F7FE; }
.dai-nhanh a.on b { color:#0F52BA; }
.dn-anh { width:58px; height:58px; margin-bottom:4px; border-radius:50%; display:flex; align-items:center; justify-content:center;
  background:radial-gradient(circle at 50% 35%,#fff,#E8F0FC 65%,#D6E3F8); }
.dn-anh img { width:48px; height:48px; object-fit:contain; }
.dn-anh.icon { background:linear-gradient(135deg,#F5B301,#FFD666); color:#2B1F00; font-size:24px; }
.dai-nhanh b { font-size:12.5px; font-weight:600; white-space:nowrap; }
.dai-nhanh small { font-size:11px; color:#6B7280; white-space:nowrap; }
@media (max-width: 991.98px) {
  .cd-luoi { grid-template-columns:minmax(0,1fr); }
  .the-km { flex-direction:row; overflow-x:auto; scrollbar-width:none; }
  .the-km::-webkit-scrollbar { display:none; }
  .tk { flex:0 0 260px; }
}
@media (max-width: 576px) {
  .chien-dich { padding-top:12px; border-bottom-left-radius:50% 28px; border-bottom-right-radius:50% 28px; }
  .dai-nhanh { padding:8px; }
  .dai-nhanh a { flex-basis:80px; }
}
</style>
