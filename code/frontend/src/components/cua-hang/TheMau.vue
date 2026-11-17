<script setup>
// Thẻ một mẫu (sản phẩm cha) ở cửa hàng (UC-AD-76): lưới sản phẩm và khối hàng đặt trước dùng chung.
// `p`: thẻ đã chuyển từ server (utils/cuaHang.theTuServer). Khách chọn size / màu ở trang chi tiết.
import SaoDiem from '../ui/SaoDiem.vue'
import { diemVN } from '../../utils/danhGia'
import { ngayVN } from '../../utils/bienThe'
import { tienCocToiThieu } from '../../utils/datTruoc'
import { vnd } from '../../utils/format'
import { anhDuPhong } from '../../utils/cuaHang'

defineProps({
  p: { type: Object, required: true },
  // 'luoi': thẻ lưới (tim, đánh giá, giá gạch); 'dat-truoc': thẻ khối hàng đặt trước (màu / size, tiền cọc)
  kieu: { type: String, default: 'luoi' },
  thich: { type: Boolean, default: false },
})
const emit = defineEmits(['xem', 'tim', 'gio'])
</script>

<template>
  <div v-if="kieu === 'dat-truoc'" class="p-card">
    <div class="p-thumb" @click="emit('xem', p)" style="cursor:pointer">
      <span class="tag-pre dt">ĐẶT TRƯỚC</span>
      <img :src="p.img" :alt="p.ten" loading="lazy" @error="anhDuPhong">
    </div>
    <div class="p-body">
      <div class="p-brand">{{ p.brand }}</div>
      <div class="p-name p-link" @click="emit('xem', p)">{{ p.ten }}</div>
      <div class="text-muted small" v-if="p.maus.length > 1">Màu: {{ p.maus.join(' · ') }}</div>
      <div class="text-muted small" v-if="p.sizes.length">Size: {{ p.sizes.join(' · ') }}</div>
      <div class="p-price mt-1"><span v-if="p.nhieuGia" class="small fw-normal text-muted">Từ </span>{{ vnd(p.giaTu) }}</div>
      <div class="small text-muted">Cọc từ <b>{{ vnd(tienCocToiThieu(p.giaTu)) }}</b></div>
      <button class="btn btn-pre w-100 mt-2" @click="emit('xem', p)">
        <i class="bi bi-bookmark-star"></i> Chọn size &amp; đặt trước
      </button>
      <div v-if="p.ngayDuKienCoHang" class="small text-muted mt-1 text-center">
        Dự kiến có hàng {{ ngayVN(p.ngayDuKienCoHang) }}
      </div>
    </div>
  </div>

  <div v-else class="p-card" :class="{ soldout: !p.coTheMua }">
    <div class="p-thumb" @click="emit('xem', p)" style="cursor:pointer">
      <span class="sale" v-if="p.saleToiDa && p.coTheMua">-{{ p.saleToiDa }}%</span>
      <span class="tag-pre" v-if="!p.coTheMua">{{ p.datTruoc ? 'ĐẶT TRƯỚC' : 'HẾT HÀNG' }}</span>
      <!-- #178: thêm vào giỏ nhanh (bên trái tim) — chỉ thẻ đang bán -->
      <button v-if="p.coTheMua" type="button" class="nut-gio" data-testid="the-gio" @click.stop="emit('gio', p)"
              :aria-label="`Thêm ${p.ten} vào giỏ hàng`" title="Thêm vào giỏ hàng">
        <i class="bi bi-cart-plus"></i>
      </button>
      <button type="button" class="wish" :class="{ on: thich }" @click.stop="emit('tim', p)"
              :aria-pressed="thich" :aria-label="thich ? `Bỏ ${p.ten} khỏi Yêu thích` : `Thêm ${p.ten} vào Yêu thích`">
        <i class="bi" :class="thich ? 'bi-heart-fill' : 'bi-heart'"></i>
      </button>
      <img :src="p.img" :alt="p.ten" loading="lazy" @error="anhDuPhong">
    </div>
    <div class="p-body">
      <div class="p-brand">{{ p.brand }}</div>
      <div class="p-name p-link" @click="emit('xem', p)">{{ p.ten }}</div>
      <div class="p-bien-the text-truncate" :title="`Màu: ${p.maus.join(', ')} · Size: ${p.sizes.join(', ')}`">
        <span v-if="p.maus.length">{{ p.maus.length }} màu</span><span v-if="p.maus.length && p.sizes.length"> · </span><span v-if="p.sizes.length">Size {{ p.sizes.length > 1 ? `${p.sizes[0]}–${p.sizes[p.sizes.length - 1]}` : p.sizes[0] }}</span>
      </div>
      <div class="p-star my-1" v-if="p.soDanhGia">
        <SaoDiem :diem="p.diem" co="12px" />
        <span class="text-muted ms-1" style="font-size:11px">{{ diemVN(p.diem) }} ({{ p.soDanhGia }})</span>
      </div>
      <div class="p-star my-1 text-muted" v-else style="font-size:11px">Chưa có đánh giá</div>
      <div class="d-flex align-items-baseline gap-2 flex-wrap">
        <span class="p-price"><span v-if="p.nhieuGia" class="p-tu">Từ </span>{{ vnd(p.giaTu) }}</span>
        <!-- giá gạch ngang: đơn giá gốc của biến thể đang giảm (dữ liệu demo đã tính sẵn) -->
        <span class="p-old" v-if="p.sale && p.coTheMua">{{ vnd(p.gia) }}</span>
      </div>
      <div v-if="p.km && p.coTheMua" class="p-km small text-truncate" :title="p.km.tenChuongTrinh">
        <i class="bi bi-lightning-charge-fill"></i> {{ p.km.tenChuongTrinh }}
      </div>
      <button v-if="p.datTruoc" type="button" class="btn btn-pre w-100 mt-2" @click="emit('xem', p)">
        <i class="bi bi-bookmark-star"></i> Chọn size &amp; đặt trước
      </button>
      <div v-if="p.datTruoc && p.ngayDuKienCoHang" class="small text-muted mt-1 text-center">
        Dự kiến có hàng {{ ngayVN(p.ngayDuKienCoHang) }}
      </div>
    </div>
  </div>
</template>

<style scoped>
.p-card { background:#fff; border:1px solid #eef1f4; border-radius:14px; overflow:hidden; transition:.15s; height:100%; }
.p-card:hover { border-color:rgba(15,82,186,.25); box-shadow:0 14px 30px -12px rgba(11,52,133,.3); transform:translateY(-4px); }
.p-thumb { position:relative; aspect-ratio:1/1; background:radial-gradient(circle at 50% 40%, #fff, #F1F5FB); display:flex; align-items:center; justify-content:center; }
.p-thumb img { width:82%; height:82%; object-fit:contain; }
.p-thumb .sale { position:absolute; top:8px; left:8px; background:#E5484D; color:#fff; font-size:11px; font-weight:700; padding:2px 7px; border-radius:6px; }
.p-thumb .wish { position:absolute; top:6px; right:6px; z-index:2; color:#9aa4b2; font-size:18px; border:none; background:rgba(255,255,255,.85); border-radius:50%; width:32px; height:32px; line-height:1; padding:0; }
.p-thumb .wish:hover { color:#e03131; }
.p-thumb .nut-gio { position:absolute; top:6px; right:44px; z-index:2; color:#0F52BA; font-size:17px; border:none; background:rgba(255,255,255,.85); border-radius:50%; width:32px; height:32px; line-height:1; padding:0; }
.p-thumb .nut-gio:hover { background:#0F52BA; color:#fff; }
.p-thumb .wish.on { color:#e03131; }
.p-body { padding:10px 12px 12px; }
.p-name { font-size:13.5px; font-weight:600; line-height:1.3; height:2.6em; overflow:hidden; }
.p-brand { font-size:11px; color:#9aa4b2; }
.p-price { color:#0F52BA; font-weight:800; font-size:15px; }
.p-old { color:#aab; text-decoration:line-through; font-size:12px; }
.p-km { color:#d9480f; font-size:11px; font-weight:600; }
.p-star { color:#E8A317; font-size:12px; }
.p-bien-the { font-size:11.5px; color:#6B7280; margin-top:2px; }
.p-tu { font-size:12px; font-weight:500; color:#6B7280; }
/* hết hàng → đặt trước */
.p-card.soldout .p-thumb img { filter:grayscale(.75); opacity:.75; }
.p-thumb .tag-pre { position:absolute; top:8px; left:8px; background:#556; color:#fff; font-size:10px; font-weight:700; padding:2px 7px; border-radius:6px; }
.p-thumb .tag-pre.dt { background:#0F52BA; }
.btn-pre { background:#fff; color:#0F52BA; border:1.5px solid #0F52BA; border-radius:8px; font-size:12px; font-weight:600; }
.btn-pre:hover { background:#0F52BA; color:#fff; }
.p-link { cursor:pointer; }
.p-link:hover { color:#0F52BA; }
</style>
