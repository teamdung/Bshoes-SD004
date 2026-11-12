<script setup>
// Bảng phí vận chuyển theo vùng (UC-AD-39) ở màn Hệ thống: sửa phí, ngưỡng miễn phí, số ngày giao.
import { ref, onMounted } from 'vue'
import { http } from '../api/http'
import { vnd } from '../utils/format'
import { useToast } from '../composables/useToast'

const { notify } = useToast()
const vung = ref([])
const loi = ref('')
const dangLuu = ref(null)

async function tai() {
  try {
    vung.value = (await http.get('/phi-ship')).data.map(v => ({ ...v, mienPhiTu: v.mienPhiTu ?? '' }))
    loi.value = ''
  } catch (e) { loi.value = e?.response?.data?.message || 'Không tải được bảng phí vận chuyển.' }
}

async function luu(v) {
  dangLuu.value = v.id
  try {
    const body = { tenVung: v.tenVung, tinhThanh: v.tinhThanh, phuongXa: v.phuongXa, phiShip: v.phiShip,
      mienPhiTu: v.mienPhiTu === '' || v.mienPhiTu == null ? null : v.mienPhiTu, soNgayGiao: v.soNgayGiao }
    const kq = (await http.put(`/phi-ship/${v.id}`, body)).data
    Object.assign(v, kq, { mienPhiTu: kq.mienPhiTu ?? '' })
    notify(`Đã lưu phí vận chuyển "${kq.tenVung}"`, 'success')
  } catch (e) {
    notify(e?.response?.data?.message || 'Lưu thất bại', 'danger')
  } finally { dangLuu.value = null }
}

onMounted(tai)
</script>

<template>
  <div class="card mt-4 phi-ship-cfg">
    <div class="card-body">
      <h6 class="fw-bold mb-1">Phí vận chuyển theo vùng</h6>
      <div class="small text-muted mb-2">Vùng chọn theo thứ tự: tỉnh / thành khớp địa chỉ (và phường / quận nếu có liệt kê); dòng để trống tỉnh / thành là mọi nơi còn lại.
        Tạm tính đơn đạt ngưỡng thì miễn phí; để trống ngưỡng là không miễn phí.</div>
      <div v-if="loi" class="alert alert-danger py-1 small mb-0">{{ loi }}</div>
      <div v-else class="table-responsive">
        <table class="table table-sm align-middle mb-0">
          <thead><tr class="small"><th class="text-center" style="width:50px">STT</th><th>Vùng</th><th>Tỉnh / thành</th><th>Phường / quận</th><th style="width:120px">Phí (₫)</th><th style="width:130px">Miễn phí từ (₫)</th><th style="width:90px">Số ngày</th><th></th></tr></thead>
          <tbody>
            <tr v-for="(v, i) in vung" :key="v.id" :data-ma="v.maVung">
              <td class="text-center">{{ i + 1 }}</td>
              <td><input class="form-control form-control-sm" v-model="v.tenVung"><div class="small text-muted">{{ v.maVung }}</div></td>
              <td><input class="form-control form-control-sm" v-model="v.tinhThanh" placeholder="(mọi nơi còn lại)"></td>
              <td><textarea class="form-control form-control-sm" rows="2" v-model="v.phuongXa" placeholder="(cả tỉnh / thành)"></textarea></td>
              <td><input type="number" min="0" step="1000" class="form-control form-control-sm text-end f-phi" v-model.number="v.phiShip">
                <div class="small text-muted text-end">{{ vnd(v.phiShip) }}</div></td>
              <td><input type="number" min="0" step="100000" class="form-control form-control-sm text-end f-mien" v-model="v.mienPhiTu"></td>
              <td><input type="number" min="0" max="60" class="form-control form-control-sm text-end f-ngay" v-model.number="v.soNgayGiao"></td>
              <td><button class="btn btn-sm btn-primary" :disabled="dangLuu === v.id" @click="luu(v)">Lưu</button></td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </div>
</template>
