<script setup>
// Khối "Đánh giá sản phẩm" ở trang chi tiết (UC-AD-44): điểm trung bình, phân bố sao, lọc theo
// số sao / có ảnh, danh sách nhận xét kèm ảnh và câu trả lời của shop.
import { ref, watch } from 'vue'
import { danhGiaApi } from '../../api/danhGia'
import { diemVN, phanTram } from '../../utils/danhGia'
import SaoDiem from './SaoDiem.vue'

const props = defineProps({
  idSanPham: { type: Number, required: true },
})
const emit = defineEmits(['tom-tat'])

const tt = ref(null)          // TomTat không lọc (điểm, phân bố, số có ảnh)
const ds = ref([])            // danh sách theo bộ lọc
const loc = ref({ soSao: null, coAnh: false })
const anhMo = ref(null)

async function tai() {
  try {
    const kq = await danhGiaApi.theoSanPham(props.idSanPham, loc.value)
    ds.value = kq.ds
    if (!loc.value.soSao && !loc.value.coAnh) { tt.value = kq; emit('tom-tat', kq) }
  } catch {
    ds.value = []
  }
}
watch(() => props.idSanPham, () => { loc.value = { soSao: null, coAnh: false }; tt.value = null; tai() }, { immediate: true })
function chonLoc(soSao, coAnh = false) { loc.value = { soSao, coAnh }; tai() }
function ngay(iso) { return iso ? new Date(iso).toLocaleDateString('vi-VN') : '' }
</script>

<template>
  <section class="dgsp" id="danh-gia" aria-label="Đánh giá sản phẩm">
    <h6 class="fw-bold mb-3"><i class="bi bi-star-half" style="color:#f59f00"></i> Đánh giá sản phẩm</h6>
    <div v-if="tt && !tt.soLuot" class="text-muted small">Chưa có đánh giá nào. Mua hàng và đánh giá để giúp người mua sau nhé!</div>
    <template v-else-if="tt">
      <div class="dgsp-tong mb-3">
        <div class="text-center dgsp-diem">
          <div class="so"><b>{{ diemVN(tt.trungBinh) }}</b> <span>trên 5</span></div>
          <SaoDiem :diem="tt.trungBinh" co="18px" />
          <div class="small text-muted">{{ tt.soLuot }} đánh giá</div>
        </div>
        <div class="dgsp-phan-bo">
          <div v-for="s in [5, 4, 3, 2, 1]" :key="s" class="dong">
            <span class="small">{{ s }} <i class="bi bi-star-fill"></i></span>
            <div class="thanh"><div :style="{ width: phanTram(tt.phanBo[s], tt.soLuot) + '%' }"></div></div>
            <span class="small text-muted n">{{ tt.phanBo[s] || 0 }}</span>
          </div>
        </div>
      </div>
      <div class="dgsp-loc mb-2" role="group" aria-label="Lọc đánh giá">
        <button class="btn btn-sm" :class="!loc.soSao && !loc.coAnh ? 'btn-primary' : 'btn-outline-secondary'" @click="chonLoc(null)">Tất cả</button>
        <button v-for="s in [5, 4, 3, 2, 1]" :key="s" class="btn btn-sm" :class="loc.soSao === s ? 'btn-primary' : 'btn-outline-secondary'"
                @click="chonLoc(s)">{{ s }} sao ({{ tt.phanBo[s] || 0 }})</button>
        <button class="btn btn-sm" :class="loc.coAnh ? 'btn-primary' : 'btn-outline-secondary'" @click="chonLoc(null, true)">Có ảnh ({{ tt.soCoAnh }})</button>
      </div>
      <div v-if="!ds.length" class="text-muted small py-2">Không có đánh giá phù hợp.</div>
      <div v-for="d in ds" :key="d.id" class="dgsp-muc">
        <div class="d-flex align-items-center gap-2">
          <span class="avatar">{{ d.tenKhach.charAt(0) }}</span>
          <div class="small">
            <div class="fw-semibold">{{ d.tenKhach }}</div>
            <SaoDiem :diem="d.soSao" co="12px" />
            <span class="text-muted ms-1">{{ ngay(d.ngayTao) }}<template v-if="d.phanLoai"> · Phân loại: {{ d.phanLoai }}</template></span>
          </div>
        </div>
        <p v-if="d.noiDung" class="mb-1 mt-1 small dgsp-nd">{{ d.noiDung }}</p>
        <div v-if="d.anh.length" class="d-flex flex-wrap gap-2 mb-1">
          <button v-for="u in d.anh" :key="u" type="button" class="dgsp-anh" @click="anhMo = u"><img :src="u" alt="Ảnh đánh giá" loading="lazy"></button>
        </div>
        <div v-if="d.traLoi" class="dgsp-tl small"><b>Phản hồi của BShoes:</b> {{ d.traLoi }}</div>
      </div>
    </template>
    <div v-if="anhMo" class="dgsp-xem" role="dialog" aria-label="Xem ảnh" @click="anhMo = null"><img :src="anhMo" alt="Ảnh đánh giá"></div>
  </section>
</template>

<style scoped>
.dgsp-tong { display:flex; gap:24px; align-items:center; flex-wrap:wrap; background:#FFF9EC; border-radius:10px; padding:14px 18px; }
.dgsp-diem .so { color:#e8590c; font-size:15px; } .dgsp-diem .so b { font-size:30px; }
.dgsp-phan-bo { flex:1; min-width:220px; max-width:420px; }
.dgsp-phan-bo .dong { display:flex; align-items:center; gap:8px; }
.dgsp-phan-bo .bi { color:#f59f00; font-size:11px; }
.dgsp-phan-bo .thanh { flex:1; height:8px; background:#eee; border-radius:4px; overflow:hidden; }
.dgsp-phan-bo .thanh div { height:100%; background:#f59f00; }
.dgsp-phan-bo .n { width:24px; text-align:right; }
.dgsp-loc { display:flex; gap:6px; flex-wrap:wrap; }
.dgsp-muc { border-top:1px solid #f0f2f5; padding:10px 0; }
.avatar { width:32px; height:32px; border-radius:50%; background:#E8F0FC; color:#0F52BA; display:flex; align-items:center; justify-content:center; font-weight:700; }
.dgsp-nd { white-space:pre-line; }
.dgsp-anh { width:72px; height:72px; padding:0; border:1px solid #e5e9ef; border-radius:8px; overflow:hidden; background:#fff; }
.dgsp-anh img { width:100%; height:100%; object-fit:cover; }
.dgsp-tl { background:#f6f8fa; border-radius:8px; padding:6px 10px; }
.dgsp-xem { position:fixed; inset:0; background:rgba(0,0,0,.8); display:flex; align-items:center; justify-content:center; z-index:2000; cursor:zoom-out; }
.dgsp-xem img { max-width:92vw; max-height:90vh; }
</style>
