<script setup>
// Nút hỗ trợ nổi góc phải màn hình (UC-AD-61): Zalo, Messenger, gọi hotline, Hỏi đáp.
// Không che nút mua hàng: nút nào có thuộc tính data-cta (Mua ngay, Thêm vào giỏ, Đặt hàng) mà
// đang nằm dưới vị trí nút hỗ trợ thì nút hỗ trợ tạm ẩn đi.
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useHoTro } from '../../composables/useHoTro'
import { kenhHoTro } from '../../utils/hoTro'

const { hoTro } = useHoTro()
const kenh = computed(() => kenhHoTro(hoTro.value))
const mo = ref(false)
const bi = ref(false)          // đang đè lên nút mua hàng → ẩn
const goc = ref(null)

function chong(a, b) {
  return a.left < b.right && a.right > b.left && a.top < b.bottom && a.bottom > b.top
}
function kiemTra() {
  if (!goc.value) return
  const r = goc.value.getBoundingClientRect()
  const vung = { left: r.left - 8, right: r.right + 8, top: r.top - 8, bottom: r.bottom + 8 }
  bi.value = [...document.querySelectorAll('[data-cta]')].some(el => {
    const b = el.getBoundingClientRect()
    return b.width > 0 && chong(vung, b)
  })
  if (bi.value) mo.value = false
}
let hen = null
function henKiemTra() { cancelAnimationFrame(hen); hen = requestAnimationFrame(kiemTra) }
onMounted(() => {
  window.addEventListener('scroll', henKiemTra, { passive: true })
  window.addEventListener('resize', henKiemTra)
  setTimeout(kiemTra, 300)
})
onBeforeUnmount(() => {
  window.removeEventListener('scroll', henKiemTra)
  window.removeEventListener('resize', henKiemTra)
})
</script>

<template>
  <div v-if="hoTro && hoTro.hien" ref="goc" class="nht" :class="{ bi }" :aria-hidden="bi ? 'true' : null">
    <div v-if="mo" class="nht-menu" role="menu" aria-label="Kênh hỗ trợ">
      <a v-for="k in kenh" :key="k.ma" :href="k.href" class="nht-muc" :class="k.ma" role="menuitem"
         :target="k.ngoai ? '_blank' : null" :rel="k.ngoai ? 'noopener noreferrer' : null">
        <i class="bi" :class="k.icon"></i> {{ k.nhan }}
      </a>
      <router-link to="/hoi-dap" class="nht-muc hoi-dap" role="menuitem" @click="mo = false">
        <i class="bi bi-question-circle-fill"></i> Hỏi đáp thường gặp
      </router-link>
    </div>
    <button type="button" class="nht-nut" :aria-expanded="mo" :tabindex="bi ? -1 : 0"
            :aria-label="mo ? 'Đóng hỗ trợ' : 'Mở hỗ trợ khách hàng'" @click="mo = !mo">
      <i class="bi" :class="mo ? 'bi-x-lg' : 'bi-headset'"></i>
      <span class="nht-chu">Hỗ trợ</span>
    </button>
  </div>
</template>

<style scoped>
.nht { position:fixed; right:16px; bottom:16px; z-index:1040; display:flex; flex-direction:column; align-items:flex-end; gap:8px; transition:opacity .15s; }
.nht.bi { opacity:0; pointer-events:none; }
.nht-nut { display:flex; align-items:center; gap:6px; border:none; border-radius:999px; padding:10px 16px; background:#0F52BA; color:#fff;
  font-weight:600; box-shadow:0 6px 18px rgba(15,82,186,.35); }
.nht-nut .bi { font-size:18px; }
.nht-menu { background:#fff; border-radius:12px; box-shadow:0 10px 30px rgba(16,24,40,.18); padding:6px; min-width:220px; }
.nht-muc { display:flex; align-items:center; gap:10px; padding:9px 12px; border-radius:8px; color:#1f2937; text-decoration:none; font-size:14px; }
.nht-muc:hover { background:#f3f4f6; }
.nht-muc .bi { font-size:18px; }
.nht-muc.zalo .bi { color:#0068FF; } .nht-muc.messenger .bi { color:#A033FF; }
.nht-muc.hotline .bi { color:#0F52BA; } .nht-muc.hoi-dap .bi { color:#f59f00; }
/* điện thoại: nút tròn gọn, chỉ còn biểu tượng */
@media (max-width: 767.98px) {
  .nht { right:12px; bottom:12px; }
  .nht-nut { width:48px; height:48px; padding:0; justify-content:center; }
  .nht-chu { display:none; }
}
</style>
