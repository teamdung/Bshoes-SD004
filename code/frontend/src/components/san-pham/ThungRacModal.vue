<script setup>
// Thùng rác (xóa mềm) dùng chung cho sản phẩm và biến thể: tải danh sách đã ẩn, khôi phục từng dòng.
// Lỗi tải tách khỏi "rỗng": gọi API hỏng mà vẫn hiện "Không có … bị ẩn" thì người dùng tưởng
// thùng rác trống, trong khi thực ra chưa đọc được gì.
import { ref } from 'vue'
import AppModal from '../ui/AppModal.vue'
import PhanTrang from '../ui/PhanTrang.vue'
import { usePhanTrang } from '../../composables/usePhanTrang'
import { useToast } from '../../composables/useToast'
import { crudErrorMessage } from '../../composables/useCrud'

const props = defineProps({
  tieuDe: { type: String, required: true },
  rong: { type: String, default: 'Không có mục nào bị ẩn.' },
  loiTai: { type: String, default: 'Không tải được danh sách bị ẩn' },
  tai: { type: Function, required: true },          // () => Promise<rows>
  khoiPhuc: { type: Function, required: true },     // (row) => Promise
  khoa: { type: Function, default: r => r.id },
})
// 'da-khoi-phuc': màn cha tải lại danh sách chính
const emit = defineEmits(['da-khoi-phuc'])
const { notify } = useToast()

const open = ref(false)
const rows = ref([])
const { trang: trTrang, dong: trDong, batDau: trBd } = usePhanTrang(rows)
const loading = ref(false)
const err = ref('')

async function mo() {
  open.value = true
  loading.value = true
  err.value = ''
  try {
    rows.value = (await props.tai()) || []
  } catch (e) {
    rows.value = []
    err.value = crudErrorMessage(e) || props.loiTai
  } finally {
    loading.value = false
  }
}

async function khoiPhucDong(r) {
  try {
    await props.khoiPhuc(r)
    notify(`Đã khôi phục ${r.ma}`, 'success')
    emit('da-khoi-phuc')
    await mo()            // tải lại thùng rác để không còn dòng cũ
  } catch (e) {
    notify(crudErrorMessage(e), 'warning')
  }
}

defineExpose({ mo })
</script>

<template>
  <AppModal v-model:open="open" :title="tieuDe">
    <div v-if="loading" class="text-muted py-3">Đang tải…</div>
    <div v-else-if="err" class="alert alert-warning py-2 mb-0">
      {{ err }} — <button class="btn btn-sm btn-link p-0 align-baseline" @click="mo">thử lại</button>
    </div>
    <div v-else-if="!rows.length" class="text-muted py-3">{{ rong }}</div>
    <div v-else style="max-height:420px;overflow:auto">
      <table class="table table-sm table-hover align-middle mb-0">
        <thead><tr><th style="width:44px">STT</th><slot name="dau" /><th></th></tr></thead>
        <tbody>
          <tr v-for="(r, i) in trDong" :key="khoa(r) ?? r.ma">
            <td>{{ trBd + i + 1 }}</td>
            <slot name="dong" :r="r" />
            <td class="text-end">
              <button class="btn btn-sm btn-primary py-0 px-2" @click="khoiPhucDong(r)">
                <i class="bi bi-arrow-counterclockwise"></i> Khôi phục
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <PhanTrang :trang="trTrang" :so-muc="rows.length" :moi-trang="15" don-vi="mục" @doi="trTrang = $event" />
  </AppModal>
</template>
