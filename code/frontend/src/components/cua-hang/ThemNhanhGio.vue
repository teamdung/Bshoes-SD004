<script setup>
// #178: hộp "Thêm vào giỏ" nhanh từ thẻ sản phẩm ở trang chủ — chọn màu, size, số lượng mà không rời trang.
// Màn cha gọi mo(the): mẫu chỉ có 1 biến thể mua được thì thêm thẳng, không mở hộp.
import { ref, computed } from 'vue'
import AppModal from '../ui/AppModal.vue'
import { sanPhamPublicApi } from '../../api/sanPham'
import { gioHangApi } from '../../api/gioHang'
import { useCart } from '../../composables/useCart'
import { useToast } from '../../composables/useToast'
import { vnd } from '../../utils/format'
import { anhTheoMau } from '../../utils/anhSanPham'
import { apGiaKhuyenMai } from '../../utils/chuongTrinh'
import { kepSoLuong } from '../../utils/gioHang'
import { anhDuPhong, ANH_MAC_DINH } from '../../utils/cuaHang'
import { bienTheMuaDuoc, themThangDuoc, timBienThe, doiMau } from '../../utils/themNhanh'

const { add } = useCart()
const { notify } = useToast()
const mo = ref(false)
const dangTai = ref(false)
const sp = ref(null)
const km = ref({})
const mau = ref(null)
const size = ref(null)
const qty = ref(1)

const bienThe = computed(() => sp.value?.bienThe || [])
const maus = computed(() => [...new Set(bienThe.value.map(b => b.mau).filter(Boolean))])
const sizes = computed(() => [...new Set(bienThe.value.filter(b => !mau.value || b.mau === mau.value).map(b => b.size).filter(Boolean))])
const chon = computed(() => timBienThe(bienThe.value, mau.value, size.value))
const mauMuaDuoc = (m) => !!timBienThe(bienThe.value, m, null)
const sizeMuaDuoc = (s) => !!timBienThe(bienThe.value, mau.value, s)
const anh = computed(() => anhTheoMau(sp.value?.anh, mau.value, [chon.value?.imageUrl, sp.value?.imageUrl])[0] || ANH_MAC_DINH)
function giaBan(v) {
  if (!v) return null
  const [d] = apGiaKhuyenMai([{ id: v.id, gia: v.gia, soLuong: 1 }], km.value).dong
  return d?.giaBan ?? v.gia
}

function dongGio(v) {
  return {
    // giá gốc như trang chi tiết — giỏ hàng tự áp giá khuyến mãi
    id: v.id, ten: sp.value.ten, gia: v.gia, img: anhTheoMau(sp.value.anh, v.mau, [v.imageUrl, sp.value.imageUrl])[0] || ANH_MAC_DINH,
    mauSize: [v.mau, v.size].filter(Boolean).join(' / '), ton: v.ton, trangThai: v.trangThai,
  }
}
function themVao(v, n) {
  const r = add(dongGio(v), n)
  notify(r.ok ? `Đã thêm ${n} × "${sp.value.ten}"${v.mau || v.size ? ` (${[v.mau, v.size].filter(Boolean).join(' / ')})` : ''} vào giỏ` : r.message, r.ok ? 'success' : 'warning')
  return r.ok
}

/** the: thẻ ở trang chủ ({ idSanPham, ten, idSanPhamChiTiet? }) — có idSanPhamChiTiet (thẻ flash sale) thì thêm thẳng biến thể đó. */
async function moHop(the) {
  if (dangTai.value) return
  dangTai.value = true
  try {
    sp.value = await sanPhamPublicApi.findById(the.idSanPham)
    try { km.value = (await gioHangApi.giaKhuyenMai(bienThe.value.map(b => b.id).filter(id => id != null).slice(0, 100))) || {} } catch { km.value = {} }
    if (the.idSanPhamChiTiet != null) {
      const v = bienTheMuaDuoc(bienThe.value).find(b => b.id === the.idSanPhamChiTiet)
      if (v) themVao(v, 1)
      else notify(`"${the.ten}" đã hết hàng`, 'warning')
      return
    }
    const thang = themThangDuoc(bienThe.value)
    if (thang) { themVao(thang, 1); return }
    const dau = bienTheMuaDuoc(bienThe.value)[0]
    if (!dau) { notify(`"${the.ten}" hiện đã hết hàng`, 'warning'); return }
    mau.value = dau.mau ?? null
    size.value = dau.size ?? null
    qty.value = 1
    mo.value = true
  } catch {
    notify('Không tải được sản phẩm, thử lại sau.', 'warning')
  } finally {
    dangTai.value = false
  }
}
function chonMau(m) {
  if (!mauMuaDuoc(m)) return
  const kq = doiMau(bienThe.value, m, size.value)
  mau.value = kq.mau; size.value = kq.size; qty.value = 1
}
function chonSize(s) { if (sizeMuaDuoc(s)) { size.value = s; qty.value = 1 } }
function nhapQty(e) {
  const r = kepSoLuong(e.target.value, chon.value?.ton)
  qty.value = r.soLuong; e.target.value = r.soLuong
  if (r.message) notify(r.message, 'warning')
}
function them() {
  if (!chon.value) { notify('Chọn màu và size còn hàng', 'warning'); return }
  if (themVao(chon.value, qty.value)) mo.value = false
}
defineExpose({ mo: moHop })
</script>

<template>
  <AppModal v-model:open="mo" :title="sp ? sp.ten : ''">
    <div v-if="sp" class="tn" data-testid="them-nhanh">
      <div class="d-flex gap-3">
        <img :src="anh" :alt="sp.ten" class="tn-anh" @error="anhDuPhong">
        <div>
          <div class="tn-gia" data-testid="tn-gia">{{ vnd(giaBan(chon) ?? sp.giaTu) }}</div>
          <div v-if="chon && giaBan(chon) < chon.gia" class="text-muted small text-decoration-line-through">{{ vnd(chon.gia) }}</div>
          <div class="small text-muted mt-1" v-if="chon">Còn {{ chon.ton }} sản phẩm</div>
        </div>
      </div>
      <div v-if="maus.length" class="mt-3">
        <div class="tn-nhan">Màu sắc: <b>{{ mau }}</b></div>
        <div class="d-flex flex-wrap gap-2">
          <button v-for="m in maus" :key="m" type="button" class="tn-o" :class="{ on: m === mau }" :disabled="!mauMuaDuoc(m)"
                  :title="mauMuaDuoc(m) ? '' : 'Hết hàng'" data-testid="tn-mau" @click="chonMau(m)">{{ m }}</button>
        </div>
      </div>
      <div v-if="sizes.length" class="mt-3">
        <div class="tn-nhan">Size: <b>{{ size }}</b></div>
        <div class="d-flex flex-wrap gap-2">
          <button v-for="s in sizes" :key="s" type="button" class="tn-o" :class="{ on: s === size }" :disabled="!sizeMuaDuoc(s)"
                  :title="sizeMuaDuoc(s) ? '' : 'Hết hàng'" data-testid="tn-size" @click="chonSize(s)">{{ s }}</button>
        </div>
      </div>
      <div class="mt-3 d-flex align-items-center gap-2">
        <span class="tn-nhan mb-0">Số lượng</span>
        <div class="input-group input-group-sm" style="width:130px">
          <button class="btn btn-outline-secondary" :disabled="qty <= 1" @click="qty--">−</button>
          <input type="number" min="1" :max="chon?.ton" class="form-control text-center" :value="qty" aria-label="Số lượng" data-testid="tn-qty" @change="nhapQty">
          <button class="btn btn-outline-secondary" :disabled="!chon || qty >= chon.ton" @click="qty++">+</button>
        </div>
      </div>
    </div>
    <template #footer>
      <router-link v-if="sp" :to="`/san-pham/${sp.id}`" class="btn btn-link me-auto" @click="mo = false">Xem chi tiết</router-link>
      <button class="btn btn-primary" :disabled="!chon" data-testid="tn-them" @click="them"><i class="bi bi-cart-plus"></i> Thêm vào giỏ</button>
    </template>
  </AppModal>
</template>

<style scoped>
.tn-anh { width: 120px; height: 120px; object-fit: contain; border-radius: 10px; background: #F1F5FB; }
.tn-gia { color: #0F52BA; font-weight: 800; font-size: 20px; }
.tn-nhan { font-size: 13px; color: #6B7280; margin-bottom: 6px; }
.tn-o { min-width: 46px; padding: 5px 10px; border: 1.5px solid #D6DCE4; border-radius: 8px; background: #fff; font-size: 13px; font-weight: 600; }
.tn-o.on { border-color: #0F52BA; color: #0F52BA; background: #EEF4FD; }
.tn-o:disabled { opacity: .4; text-decoration: line-through; cursor: not-allowed; }
</style>
