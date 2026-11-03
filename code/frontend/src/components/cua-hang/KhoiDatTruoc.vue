<script setup>
// Khối "Hàng đặt trước – sắp ra mắt" (UC-AD-31): bộ lọc riêng + phân trang 5 mẫu / trang (UC-AD-75),
// server lọc / gom / cắt trang (UC-AD-78). Mẫu sắp về sớm nhất đứng trước.
import { ref, computed, watch } from 'vue'
import { useRouter } from 'vue-router'
import BoLocSanPham from '../ui/BoLocSanPham.vue'
import PhanTrang from '../ui/PhanTrang.vue'
import TheMau from './TheMau.vue'
import { cuaHangApi } from '../../api/cuaHang'
import { thamSoMau, trangTuServer, moiNhat } from '../../utils/cuaHang'
import { duongDanSanPham } from '../../utils/slug'
import { debounce } from '../../utils/timKiem'

const props = defineProps({
  danhMuc: { type: Array, default: () => [] },     // mọi danh mục của cửa hàng [{ id, name }]
  luaChon: { type: Object, default: null },         // tongQuan.locDatTruoc: { danhMuc, thuongHieu, mau, size }
  soMau: { type: Number, default: 0 },              // tổng số mẫu sắp ra mắt
  tyLeCoc: { type: Number, default: 15 },
})
// 'the-dau': thẻ đầu tiên đã tải — trang chủ lấy ảnh cho slide "Sắp ra mắt"
const emit = defineEmits(['the-dau'])
const router = useRouter()

const MOI_TRANG = 5
const LOC_TRONG = () => ({ thuongHieu: '', mau: '', size: '', giaMin: '', giaMax: '' })
const loc = ref(LOC_TRONG())
const loai = ref(0)
const trang = ref(1)
// ô loại giày chỉ có loại đang có hàng sắp về
const danhMucDt = computed(() => {
  const co = new Set(props.luaChon?.danhMuc || [])
  return props.danhMuc.filter(c => co.has(c.id))
})

const kq = ref({ the: [], tong: 0, trang: 1 })
const daTai = ref(false)
const lay = moiNhat()
async function taiLai() {
  try {
    const r = await lay()(cuaHangApi.mau(thamSoMau({
      phamVi: 'dat-truoc', danhMuc: loai.value, loc: loc.value, sapXep: 'sap-ve', trang: trang.value, moiTrang: MOI_TRANG,
    })))
    if (!r.cu) kq.value = trangTuServer(r.v)
  } catch { kq.value = { the: [], tong: 0, trang: 1 } }
  daTai.value = true
  if (kq.value.the.length) emit('the-dau', kq.value.the.slice(0, 1))
}
// Chọn ô lọc → tải ngay; gõ giá → đợi ngừng gõ. Đổi lọc → về trang 1.
const taiCham = debounce(taiLai, 300)
let locCu = { ...loc.value }
watch([loc, loai], ([l]) => {
  const goGia = l.giaMin !== locCu.giaMin || l.giaMax !== locCu.giaMax
  locCu = { ...l }
  if (trang.value !== 1) { trang.value = 1; return }      // watch(trang) sẽ tải
  goGia ? taiCham() : taiLai()
}, { deep: true })
watch(trang, () => { taiCham.cancel(); taiLai() })
const lanDau = taiLai()

const goc = ref(null)
function doiTrang(t) { trang.value = t; goc.value?.scrollIntoView({ behavior: 'smooth', block: 'start' }) }
function xoaLoc() { loc.value = LOC_TRONG(); loai.value = 0 }
function xem(p) { if (p.idSanPham) router.push(duongDanSanPham(p)) }

// trang chủ chờ lần tải đầu (để cuộn tới lưới khi khối đã có chiều cao) và gọi tải lại khi flash sale đổi giờ
defineExpose({ taiLai, lanDau })
</script>

<template>
  <div ref="goc" class="sec p-3 p-md-4 mb-3 pre-sec" id="dat-truoc">
    <div class="d-flex align-items-baseline gap-2 mb-1 flex-wrap">
      <span class="fw-bold fs-6"><i class="bi bi-bookmark-star-fill"></i> Hàng đặt trước – sắp ra mắt</span>
      <span class="ms-auto text-muted small">{{ soMau }} mẫu</span>
    </div>
    <p class="text-muted small mb-3">Chưa mở bán: đặt cọc <b>{{ tyLeCoc }}%</b> để giữ hàng, trả phần còn lại khi nhận.</p>
    <BoLocSanPham v-model="loc" v-model:loai="loai" :danh-muc="danhMucDt" :thuong-hieu="luaChon?.thuongHieu || []"
                  :mau="luaChon?.mau || []" :size="luaChon?.size || []" @xoa="xoaLoc" />
    <div v-if="daTai && !kq.tong" class="text-center py-4">
      <i class="bi bi-bookmark-x" style="font-size:30px;color:#c3ccd6"></i>
      <div class="fw-semibold mt-2">Không có mẫu sắp ra mắt nào khớp bộ lọc</div>
      <button type="button" class="btn btn-sm btn-primary rounded-pill px-3 mt-2" @click="xoaLoc">Xóa lọc</button>
    </div>
    <div class="row row-cols-2 row-cols-md-3 row-cols-lg-5 g-3">
      <div class="col" v-for="p in kq.the" :key="p.idSanPham">
        <TheMau :p="p" kieu="dat-truoc" @xem="xem" />
      </div>
    </div>
    <PhanTrang :trang="kq.trang" :so-muc="kq.tong" :moi-trang="MOI_TRANG" don-vi="mẫu sắp ra mắt"
               nhan="Phân trang hàng đặt trước" @doi="doiTrang" />
  </div>
</template>

<style scoped>
.pre-sec { border: 1.5px dashed #0F52BA; }
</style>
