<script setup>
// Kênh hỗ trợ khách (UC-AD-61) ở màn Hệ thống: bật / tắt nút hỗ trợ nổi, hotline, Zalo OA, Messenger.
import { ref, onMounted } from 'vue'
import { http } from '../api/http'
import { useToast } from '../composables/useToast'
import { loiCauHinhHoTro } from '../utils/hoTro'

const { notify } = useToast()
const f = ref({ hien: true, hotline: '', zalo: '', messenger: '' })
const loi = ref('')
const dangLuu = ref(false)

async function tai() {
  try {
    const d = (await http.get('/cau-hinh/ho-tro')).data
    f.value = { hien: d.hien, hotline: d.hotline || '', zalo: d.zalo || '', messenger: d.messenger || '' }
    loi.value = ''
  } catch (e) { loi.value = e?.response?.data?.message || 'Không tải được cấu hình hỗ trợ.' }
}

async function luu() {
  loi.value = loiCauHinhHoTro(f.value)
  if (loi.value) return
  dangLuu.value = true
  try {
    const d = (await http.put('/cau-hinh/ho-tro', f.value)).data
    f.value = { hien: d.hien, hotline: d.hotline || '', zalo: d.zalo || '', messenger: d.messenger || '' }
    notify('Đã lưu kênh hỗ trợ khách', 'success')
  } catch (e) {
    loi.value = e?.response?.data?.message || 'Lưu thất bại'
  } finally { dangLuu.value = false }
}
onMounted(tai)
</script>

<template>
  <div class="card mt-4" style="max-width: 720px">
    <div class="card-body">
      <h6 class="fw-bold mb-1">Kênh hỗ trợ khách hàng</h6>
      <p class="small text-muted mb-3">Nút "Hỗ trợ" nổi ở góc mọi trang cửa hàng. Kênh để trống sẽ không hiện.</p>
      <div class="form-check form-switch mb-2">
        <input id="ht-hien" class="form-check-input" type="checkbox" v-model="f.hien">
        <label class="form-check-label" for="ht-hien">Hiện nút hỗ trợ ở cửa hàng</label>
      </div>
      <div class="row g-2">
        <div class="col-md-4">
          <label class="form-label small mb-1" for="ht-hotline">Hotline</label>
          <input id="ht-hotline" class="form-control form-control-sm" v-model="f.hotline" placeholder="0901 000 000">
        </div>
        <div class="col-md-8">
          <label class="form-label small mb-1" for="ht-zalo">Link Zalo OA</label>
          <input id="ht-zalo" class="form-control form-control-sm" v-model="f.zalo" placeholder="https://zalo.me/0901000000">
        </div>
        <div class="col-md-8">
          <label class="form-label small mb-1" for="ht-messenger">Link Messenger</label>
          <input id="ht-messenger" class="form-control form-control-sm" v-model="f.messenger" placeholder="https://m.me/ten-trang">
        </div>
        <div class="col-md-4 d-flex align-items-end">
          <button class="btn btn-sm btn-success w-100" :disabled="dangLuu" @click="luu"><i class="bi bi-save"></i> Lưu</button>
        </div>
      </div>
      <div v-if="loi" class="alert alert-danger py-1 px-2 small mt-2 mb-0" role="alert">{{ loi }}</div>
    </div>
  </div>
</template>
