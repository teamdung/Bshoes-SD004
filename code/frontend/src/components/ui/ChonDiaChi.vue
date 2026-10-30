<script setup>
// Chọn Tỉnh / Thành phố → Phường / Xã theo đơn vị hành chính 2025 (UC-AD-40). Dùng chung cho
// tài khoản khách (M-19), khách hàng phía quản trị (M-11) và giỏ hàng (M-04).
// v-model:maTinh / v-model:maPhuong; emit 'doi' với { tinh, phuong } (tên) để ghép địa chỉ.
import { ref, computed, onMounted, watch } from 'vue'
import ComboTimKiem from './ComboTimKiem.vue'
import { dvhcApi } from '../../api/dvhc'

defineProps({
  idPrefix: { type: String, required: true },
  size: { type: String, default: '' },
})
const maTinh = defineModel('maTinh', { type: [Number, null], default: null })
const maPhuong = defineModel('maPhuong', { type: [Number, null], default: null })
const emit = defineEmits(['doi'])

const ds = ref([])
const loi = ref('')
onMounted(async () => {
  try { ds.value = await dvhcApi.danhSach() } catch { loi.value = 'Không tải được danh mục tỉnh / phường (backend offline?)' }
})

const tinh = computed(() => ds.value.find(t => t.ma === maTinh.value) || null)
const dsPhuong = computed(() => tinh.value ? tinh.value.phuong : [])
const phuong = computed(() => dsPhuong.value.find(p => p.ma === maPhuong.value) || null)

// Đổi tỉnh thì phường cũ không còn thuộc tỉnh mới: bỏ chọn.
watch(maTinh, () => { if (maPhuong.value != null && !phuong.value && ds.value.length) maPhuong.value = null })
watch([tinh, phuong], ([t, p]) => emit('doi', { tinh: t ? t.ten : '', phuong: p ? p.ten : '' }))
</script>

<template>
  <div class="row g-2">
    <div class="col-sm-6">
      <label class="form-label small mb-1" :for="idPrefix + '-tinh'">Tỉnh / thành phố <span class="text-danger">*</span></label>
      <ComboTimKiem :id="idPrefix + '-tinh'" v-model="maTinh" :options="ds" :size="size"
                    placeholder="Gõ để tìm, vd: ha noi" />
    </div>
    <div class="col-sm-6">
      <label class="form-label small mb-1" :for="idPrefix + '-phuong'">Phường / xã <span class="text-danger">*</span></label>
      <ComboTimKiem :id="idPrefix + '-phuong'" v-model="maPhuong" :options="dsPhuong" :size="size"
                    :disabled="!tinh" :placeholder="tinh ? 'Gõ để tìm, vd: cau giay' : 'Chọn tỉnh trước'" />
    </div>
    <div v-if="loi" class="col-12 small text-danger">{{ loi }}</div>
  </div>
</template>
