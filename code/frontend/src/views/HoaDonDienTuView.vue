<script setup>
// Tra cứu hóa đơn điện tử mô phỏng theo mã (UC-AD-67) — trang công khai, không cần đăng nhập.
import StoreFooter from '../components/ui/StoreFooter.vue'
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { hoaDonDienTuApi } from '../api/hoaDonDienTu'
import { vnd } from '../utils/format'
import { hoaDonDienTuHtml, docSoTien } from '../utils/hoaDonDienTu'
import { printHtml } from '../utils/receipt'

const route = useRoute()
const router = useRouter()
const ma = ref(String(route.params.ma || ''))
const hd = ref(null)
const loi = ref('')
const dangTra = ref(false)

async function traCuu() {
  const m = ma.value.trim().toUpperCase()
  if (!m) { loi.value = 'Nhập mã tra cứu.'; hd.value = null; return }
  dangTra.value = true
  try { hd.value = await hoaDonDienTuApi.traCuu(m); loi.value = '' }
  catch (e) { hd.value = null; loi.value = e?.response?.data?.message || 'Không tra cứu được hóa đơn.' }
  finally { dangTra.value = false }
  if (route.params.ma !== m) router.replace({ name: 'hoa-don-dien-tu', params: { ma: m } })
}
const inPdf = () => printHtml(hoaDonDienTuHtml(hd.value))
const ngay = iso => new Date(iso).toLocaleDateString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh' })

watch(() => route.params.ma, m => { if (m && m !== ma.value) { ma.value = String(m); traCuu() } })
if (ma.value) traCuu()
</script>

<template>
  <div class="hddt-page">
    <div class="container py-4" style="max-width:860px">
      <h4 class="fw-bold mb-1">Tra cứu hóa đơn điện tử</h4>
      <div class="alert alert-warning py-2 small">Đây là hóa đơn điện tử <b>mô phỏng</b> phục vụ đồ án — không kết nối nhà cung cấp hóa đơn hay cơ quan thuế thật.</div>
      <div class="input-group mb-3" style="max-width:420px">
        <input class="form-control" v-model="ma" placeholder="Mã tra cứu (10 ký tự)" data-enter-rieng @keyup.enter="traCuu" aria-label="Mã tra cứu">
        <button class="btn btn-primary" :disabled="dangTra" @click="traCuu">Tra cứu</button>
      </div>
      <div v-if="loi" class="alert alert-danger py-2 small">{{ loi }}</div>

      <div v-if="hd" class="card hddt">
        <div class="card-body">
          <div class="d-flex justify-content-between flex-wrap gap-2">
            <div>
              <div class="fw-bold fs-5">Hóa đơn GTGT · {{ hd.kyHieu }} · số {{ String(hd.soHoaDon).padStart(7, '0') }}</div>
              <div class="small text-muted">Ngày lập {{ ngay(hd.ngayLap) }} · hóa đơn bán hàng {{ hd.maHoaDon }} · mã tra cứu {{ hd.maTraCuu }}</div>
            </div>
            <button class="btn btn-outline-secondary btn-sm align-self-start" @click="inPdf"><i class="bi bi-filetype-pdf"></i> In / Lưu PDF</button>
          </div>
          <div class="trang-thai mt-2 px-2 py-1 rounded small fw-semibold" :class="hd.trangThai === 'Hợp lệ' ? 'bg-success-subtle text-success' : 'bg-danger-subtle text-danger'">
            Trạng thái: {{ hd.trangThai }}
          </div>
          <div class="row small mt-2">
            <div class="col-md-6"><b>Đơn vị bán:</b> {{ hd.nguoiBan.ten }} · MST {{ hd.nguoiBan.maSoThue }}</div>
            <div class="col-md-6"><b>Đơn vị mua:</b> {{ hd.tenDonVi }} · MST {{ hd.maSoThue }}<div>{{ hd.diaChi }}</div><div>Email: {{ hd.email }} ({{ hd.trangThaiEmail }})</div></div>
          </div>
          <table class="table table-sm mt-2 mb-1">
            <thead><tr class="small"><th>STT</th><th>Tên hàng</th><th>ĐVT</th><th class="text-end">SL</th><th class="text-end">Đơn giá</th><th class="text-end">Thành tiền</th></tr></thead>
            <tbody>
              <tr v-for="l in hd.dong" :key="l.stt" class="small"><td>{{ l.stt }}</td><td>{{ l.tenHang }} <span class="text-muted">{{ l.sku }}</span></td><td>{{ l.donViTinh }}</td>
                <td class="text-end">{{ l.soLuong }}</td><td class="text-end">{{ vnd(l.donGia) }}</td><td class="text-end">{{ vnd(l.thanhTien) }}</td></tr>
            </tbody>
          </table>
          <div class="tong small ms-auto" style="max-width:340px">
            <div class="d-flex justify-content-between"><span>Cộng tiền hàng</span><span>{{ vnd(hd.tongTienHang) }}</span></div>
            <div v-if="Number(hd.tienGiamGia) > 0" class="d-flex justify-content-between"><span>Giảm giá</span><span>−{{ vnd(hd.tienGiamGia) }}</span></div>
            <div v-if="Number(hd.phiShip) > 0" class="d-flex justify-content-between"><span>Phí vận chuyển</span><span>{{ vnd(hd.phiShip) }}</span></div>
            <div class="d-flex justify-content-between"><span>Tiền trước thuế</span><span>{{ vnd(hd.tienTruocThue) }}</span></div>
            <div class="d-flex justify-content-between"><span>Thuế GTGT ({{ hd.thueSuat }}%)</span><span>{{ vnd(hd.tienThue) }}</span></div>
            <div class="d-flex justify-content-between fw-bold fs-6"><span>Tổng thanh toán</span><span>{{ vnd(hd.tongThanhToan) }}</span></div>
          </div>
          <div class="small fst-italic mt-1">Bằng chữ: {{ docSoTien(hd.tongThanhToan) }}.</div>
        </div>
      </div>
    </div>
    <StoreFooter />
  </div>
</template>

<style scoped>
.hddt-page { min-height: 100vh; background: #f6f7f9; }
</style>
