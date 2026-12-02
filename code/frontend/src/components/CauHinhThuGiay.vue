<script setup>
// #245: giới hạn mỗi khách / ngày của "Thử giày cùng BShoes" (chat AI tư vấn phối giày) ở màn Hệ thống.
import { ref, onMounted } from 'vue'
import { thuGiayApi } from '../api/thuGiay'
import { useToast } from '../composables/useToast'

const { notify } = useToast()
const f = ref({ tinNgay: 20, anhNgay: 5, taoAnhNgay: 3 })
const loi = ref('')
const dangLuu = ref(false)

onMounted(async () => {
  try { f.value = await thuGiayApi.cauHinh() } catch (e) { loi.value = e?.response?.data?.message || 'Không tải được cấu hình Thử giày AI.' }
})

async function luu() {
  loi.value = ''
  dangLuu.value = true
  try {
    f.value = await thuGiayApi.luuCauHinh({ tinNgay: Number(f.value.tinNgay), anhNgay: Number(f.value.anhNgay), taoAnhNgay: Number(f.value.taoAnhNgay) })
    notify('Đã lưu giới hạn Thử giày AI', 'success')
  } catch (e) { loi.value = e?.response?.data?.message || 'Lưu thất bại' } finally { dangLuu.value = false }
}
</script>

<template>
  <div class="card mt-4" style="max-width: 720px" data-testid="cau-hinh-thu-giay">
    <div class="card-body">
      <h6 class="fw-bold mb-1"><i class="bi bi-stars text-primary"></i> Thử giày cùng BShoes (AI)</h6>
      <p class="small text-muted mb-3">Giới hạn mỗi khách đã đăng nhập trong một ngày, để kiểm soát chi phí AI (mỗi ảnh thử giày tốn hơn nhiều so với tin nhắn). Ảnh tự xóa sau 30 ngày.</p>
      <div class="row g-2">
        <div class="col-md-4">
          <label class="form-label small mb-1" for="tg-tin">Số tin nhắn / ngày</label>
          <input id="tg-tin" v-model.number="f.tinNgay" type="number" min="1" max="500" class="form-control form-control-sm">
        </div>
        <div class="col-md-4">
          <label class="form-label small mb-1" for="tg-anh">Số ảnh khách gửi / ngày</label>
          <input id="tg-anh" v-model.number="f.anhNgay" type="number" min="0" max="100" class="form-control form-control-sm">
        </div>
        <div class="col-md-4">
          <label class="form-label small mb-1" for="tg-tao">Số ảnh thử giày AI tạo / ngày</label>
          <input id="tg-tao" v-model.number="f.taoAnhNgay" type="number" min="0" max="50" class="form-control form-control-sm" data-testid="tg-tao-anh">
        </div>
        <div class="col-md-4 d-flex align-items-end">
          <button class="btn btn-sm btn-primary w-100" :disabled="dangLuu" data-testid="luu-thu-giay" @click="luu"><i class="bi bi-save"></i> Lưu</button>
        </div>
      </div>
      <div v-if="loi" class="alert alert-danger py-1 px-2 small mt-2 mb-0" role="alert">{{ loi }}</div>
    </div>
  </div>
</template>
