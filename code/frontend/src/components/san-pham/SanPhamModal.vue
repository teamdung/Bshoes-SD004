<script setup>
// Modal chi tiết / thêm sản phẩm cha (UC-AD-37) + thư viện ảnh (UC-AD-47). Giá / tồn / trạng thái chỉ đọc:
// chúng thuộc về biến thể, sửa ở tab "Sản phẩm chi tiết". Lưu / tạo / ẩn do màn cha xử lý qua sự kiện.
import { ref, computed } from 'vue'
import AppModal from '../ui/AppModal.vue'
import AppSelect from '../ui/AppSelect.vue'
import ImagePicker from '../ui/ImagePicker.vue'
import { useToast } from '../../composables/useToast'
import { crudErrorMessage } from '../../composables/useCrud'
import { validateImageFile } from '../../utils/upload'
import { uploadApi } from '../../api/upload'
import { doiCho, TOI_DA_ANH } from '../../utils/anhSanPham'
import { rollup, khoangGia } from '../../utils/sanPhamQl'
import { ANH_MAC_DINH as PLACEHOLDER } from '../../utils/cuaHang'

const open = defineModel('open', { type: Boolean, default: false })
// sản phẩm đang xem / sửa (màn cha giữ, modal sửa trực tiếp các ô)
const form = defineModel('form', { type: Object, required: true })
const props = defineProps({
  // danh sách lựa chọn của useSanPham: loaiSanPhamList, chatLieuList, …, mauSacList
  ds: { type: Object, required: true },
})
const emit = defineEmits(['luu', 'tao-moi', 'an', 'them-bien-the', 'xem-bien-the', 'xem-danh-gia'])
const { notify } = useToast()

function onImgError(e) { e.target.style.visibility = 'hidden' }

// ---- thư viện ảnh sản phẩm ----
// Ảnh đầu tiên là ảnh đại diện. Mỗi ảnh gắn một màu (ảnh của màu đó ở trang chi tiết) hoặc
// để "Chung". Lưu cùng nút Tạo mới / Lưu (Sửa).
const spImgOpen = ref(false)
const spAnhFile = ref(null)
const spAnhDay = computed(() => (form.value.anh || []).length >= TOI_DA_ANH)
// Màu gợi ý trước: màu của các biến thể sản phẩm này, rồi các màu còn lại.
const spMauAnh = computed(() => {
  const cuaSp = [...new Set((form.value.bienThe || []).map(b => b.mau).filter(Boolean))]
  return [...cuaSp, ...(props.ds.mauSacList || []).filter(m => !cuaSp.includes(m))]
})
function spThemAnh(url) {
  if (!url) return
  if (spAnhDay.value) { notify(`Tối đa ${TOI_DA_ANH} ảnh cho một sản phẩm`, 'warning'); return }
  if ((form.value.anh || []).some(a => a.url === url)) { notify('Ảnh này đã có trong danh sách', 'warning'); return }
  form.value.anh = [...(form.value.anh || []), { url, mau: '' }]
}
function spXoaAnh(i) { form.value.anh = form.value.anh.filter((_, j) => j !== i) }
function spDoiAnh(i, buoc) { form.value.anh = doiCho(form.value.anh, i, buoc) }
async function spTaiAnh(ev) {
  const file = ev.target.files && ev.target.files[0]
  ev.target.value = ''
  if (!file) return
  const { ok, error } = validateImageFile(file)
  if (!ok) { notify(error, 'warning'); return }
  try {
    const res = await uploadApi.image(file)
    spThemAnh(res.url)
  } catch (e) {
    notify(crudErrorMessage(e) || 'Tải ảnh thất bại', 'warning')
  }
}
</script>

<template>
  <!-- Đặt TRƯỚC ImagePicker để modal chọn ảnh nằm trên modal này. -->
  <AppModal v-model:open="open" size="lg" :title="form.id ? `Chi tiết sản phẩm ${form.ma}` : 'Thêm sản phẩm'">
    <div class="row g-3">
      <div class="col-md-4 text-center">
        <button type="button" class="img-choose sp-modal-img" @click="spAnhDay || (spImgOpen = true)" :title="spAnhDay ? 'Đã đủ ảnh' : 'Thêm ảnh'">
          <img :src="form.anh?.[0]?.url || form.imageUrl || PLACEHOLDER" :alt="form.ten ? `Ảnh đại diện ${form.ten}` : 'Ảnh đại diện'" @error="onImgError">
          <span class="img-choose-overlay"><i class="bi bi-images"></i> Thêm ảnh</span>
        </button>
        <div class="small text-muted mt-1">Ảnh đại diện = ảnh đầu tiên</div>
        <!-- Giá / tồn / trạng thái chỉ đọc: chúng thuộc về biến thể, sửa ở tab
             "Sản phẩm chi tiết". Sản phẩm cha không có ô nhập giá. -->
        <div class="sp-rollup text-start" v-if="form.id">
          <div class="sp-rollup-row"><span>Giá bán</span><b>{{ khoangGia(form) }}</b></div>
          <div class="sp-rollup-row"><span>Tổng tồn</span><b>{{ rollup(form).tongTon }}</b></div>
          <div class="sp-rollup-row"><span>Số biến thể</span><b>{{ rollup(form).soBienThe }}</b></div>
          <div class="sp-rollup-row"><span>Trạng thái</span><b>{{ rollup(form).dangBan ? 'Đang bán' : 'Chưa bán' }}</b></div>
          <p v-if="!rollup(form).soBienThe" class="sp-rollup-warn">
            Sản phẩm chưa có biến thể nào nên chưa có giá và chưa thể bán.
            Thêm biến thể (màu, kích cỡ, giá, số lượng) để mở bán.
          </p>
          <button class="btn btn-sm btn-outline-primary w-100 mt-2" @click="emit('them-bien-the', form)">
            <i class="bi bi-plus-lg"></i> Thêm biến thể
          </button>
          <button class="btn btn-sm btn-outline-secondary w-100 mt-1" @click="emit('xem-bien-the', form)">
            <i class="bi bi-list-ul"></i> Xem biến thể
          </button>
          <button v-if="form.id" class="btn btn-sm btn-outline-secondary w-100 mt-1" data-testid="xem-danh-gia" @click="emit('xem-danh-gia', form)">
            <i class="bi bi-star-half"></i> Xem đánh giá
          </button>
        </div>
      </div>
      <div class="col-md-8">
        <dl class="green-fields">
          <!-- Mã do server sinh ("SP" + id) khi tạo — hiển thị chữ, không phải ô nhập. -->
          <div class="gf"><dt>Mã sản phẩm</dt><dd>
            <p class="ins-static" :class="{ 'chua-co': !form.ma }">{{ form.ma || 'Tự sinh khi lưu' }}</p>
          </dd></div>
          <div class="gf"><dt>Tên sản phẩm</dt><dd><input class="form-control form-control-sm" v-model="form.ten"></dd></div>
          <div class="gf"><dt>Loại sản phẩm</dt><dd><AppSelect v-model="form.loaiSP" :options="ds.loaiSanPhamList" /></dd></div>
          <div class="gf"><dt>Chất liệu</dt><dd><AppSelect v-model="form.chatLieu" :options="ds.chatLieuList" /></dd></div>
          <div class="gf"><dt>Kiểu dáng</dt><dd><AppSelect v-model="form.kieuDang" :options="ds.kieuDangList" /></dd></div>
          <div class="gf"><dt>Kiểu cổ giày</dt><dd><AppSelect v-model="form.coGiay" :options="ds.kieuCoGiayList" /></dd></div>
          <div class="gf"><dt>Kiểu dây giày</dt><dd><AppSelect v-model="form.dayGiay" :options="ds.kieuDayGiayList" /></dd></div>
          <div class="gf"><dt>Thương hiệu</dt><dd><AppSelect v-model="form.thuongHieu" :options="ds.thuongHieuList" /></dd></div>
          <div class="gf"><dt>Xuất xứ</dt><dd><AppSelect v-model="form.xuatXu" :options="ds.xuatXuList" /></dd></div>
          <div class="gf"><dt>Bảo hành (tháng)</dt><dd><input type="number" min="0" class="form-control form-control-sm text-end" :class="{ 'is-invalid': Number(form.thoiHanBaoHanh) < 0 }" v-model.number="form.thoiHanBaoHanh"></dd></div>
        </dl>
      </div>
    </div>

    <!-- Thư viện ảnh (UC-AD-47) -->
    <div class="sp-anh mt-3 pt-3">
      <div class="d-flex align-items-center gap-2 flex-wrap mb-2">
        <b>Ảnh sản phẩm</b>
        <span class="text-muted small">{{ (form.anh || []).length }}/{{ TOI_DA_ANH }} · ảnh đầu tiên là ảnh đại diện · gắn màu để trang chi tiết đổi ảnh theo màu</span>
        <span class="ms-auto d-flex gap-2">
          <button type="button" class="btn btn-sm btn-outline-primary" :disabled="spAnhDay" @click="spImgOpen = true"><i class="bi bi-images"></i> Thêm từ thư viện</button>
          <button type="button" class="btn btn-sm btn-outline-secondary" :disabled="spAnhDay" @click="spAnhFile?.click()"><i class="bi bi-upload"></i> Tải từ máy</button>
          <input ref="spAnhFile" type="file" accept="image/jpeg,image/png" class="d-none" @change="spTaiAnh">
        </span>
      </div>
      <div v-if="!(form.anh || []).length" class="text-muted small py-2">Chưa có ảnh. Trang chi tiết sẽ dùng ảnh của biến thể.</div>
      <div v-else class="sp-anh-grid">
        <div v-for="(a, i) in form.anh" :key="a.url" class="sp-anh-item" :class="{ dau: i === 0 }">
          <img :src="a.url" :alt="`Ảnh ${i + 1}`" loading="lazy" @error="onImgError">
          <span v-if="i === 0" class="sp-anh-tag">Đại diện</span>
          <select class="form-select form-select-sm mt-1" v-model="a.mau" :aria-label="`Màu của ảnh ${i + 1}`">
            <option value="">Chung</option>
            <option v-for="m in spMauAnh" :key="m" :value="m">{{ m }}</option>
          </select>
          <div class="d-flex justify-content-between mt-1">
            <button type="button" class="btn btn-sm btn-light py-0 px-2" :disabled="i === 0" :aria-label="`Đưa ảnh ${i + 1} lên trước`" @click="spDoiAnh(i, -1)"><i class="bi bi-arrow-left"></i></button>
            <button type="button" class="btn btn-sm btn-light py-0 px-2 text-danger" :aria-label="`Xóa ảnh ${i + 1}`" @click="spXoaAnh(i)"><i class="bi bi-trash"></i></button>
            <button type="button" class="btn btn-sm btn-light py-0 px-2" :disabled="i === form.anh.length - 1" :aria-label="`Đưa ảnh ${i + 1} ra sau`" @click="spDoiAnh(i, 1)"><i class="bi bi-arrow-right"></i></button>
          </div>
        </div>
      </div>
    </div>
    <template #footer>
      <button v-if="form.id" class="btn btn-outline-danger me-auto" @click="emit('an')">Ẩn (Xóa mềm)</button>
      <button class="btn btn-outline-secondary" @click="open = false">Đóng</button>
      <button v-if="form.id" class="btn btn-primary" @click="emit('luu')">Lưu (Sửa)</button>
      <button v-else class="btn btn-primary" @click="emit('tao-moi')">Tạo mới</button>
    </template>
  </AppModal>
  <ImagePicker v-model:open="spImgOpen" model-value="" @update:model-value="spThemAnh" />
</template>

<style scoped>
/* Giá trị chỉ đọc do server sinh (mã). Là <p>, không phải input đã disable. */
.ins-static { margin: 0; padding: 6px 0; font-size: 13px; font-weight: 600; letter-spacing: .3px; word-break: break-all; }
.ins-static.chua-co { font-weight: 400; opacity: .75; font-style: italic; }
/* tóm tắt chỉ đọc (nền trắng) */
.sp-rollup { margin-top: 12px; padding-top: 10px; border-top: 1px solid var(--c-border); font-size: 13px; }
.sp-rollup-row { display: flex; justify-content: space-between; gap: 8px; padding: 2px 0; }
.sp-rollup-warn { margin: 8px 0 0; font-size: 12px; line-height: 1.45; color: var(--c-danger); }
.sp-modal-img { border: 1px solid var(--c-border); }
.sp-modal-img img { max-height: 180px; }
.sp-anh { border-top: 1px solid var(--c-border); }
.sp-anh-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(120px, 1fr)); gap: 10px; }
.sp-anh-item { position: relative; border: 1px solid var(--c-border); border-radius: 8px; padding: 6px; background: #fff; }
.sp-anh-item.dau { border-color: var(--c-primary); }
.sp-anh-item img { width: 100%; height: 90px; object-fit: contain; background: #f7f9fb; border-radius: 6px; }
.sp-anh-tag { position: absolute; top: 8px; left: 8px; background: var(--c-primary); color: #fff; font-size: 10px; padding: 1px 6px; border-radius: 4px; }
.img-choose {
  position: relative; display: inline-block; border: none; padding: 0;
  background: #fff; border-radius: var(--radius-sm); cursor: pointer; overflow: hidden;
}
.img-choose img { max-height: 120px; max-width: 100%; padding: 6px; display: block; }
.img-choose-overlay {
  position: absolute; inset: 0; display: flex; align-items: center; justify-content: center; gap: 6px;
  background: rgba(15,82,186, 0.72); color: #fff; font-size: 13px; font-weight: 600;
  opacity: 0; transition: opacity var(--transition);
}
.img-choose:hover .img-choose-overlay { opacity: 1; }
.green-fields { display: flex; flex-direction: column; gap: 8px; margin: 0; }
.gf { display: grid; grid-template-columns: 120px 1fr; align-items: center; gap: 8px; }
.gf dt { font-weight: 500; font-size: 13px; opacity: .95; }
.gf dd { margin: 0; }
</style>
