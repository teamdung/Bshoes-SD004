<script setup>
// /thanh-toan-gia-lap/:id?k=… — trang mở ra khi khách quét QR thanh toán mô phỏng bằng điện thoại
// (UC-AD-69, đồ án — không phải cổng thanh toán thật). Mở trang là ghi nhận đơn đã thanh toán.
import BrandLogo from '../components/ui/BrandLogo.vue'
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { gioHangApi } from '../api/gioHang'
import { vnd } from '../utils/format'

const route = useRoute()
const ttin = ref(null)       // { maHoaDon, soTien, trangThai }
const loi = ref('')
const dangXuLy = ref(true)

onMounted(async () => {
  const duongDan = `/thanh-toan-gia-lap/${route.params.id}?k=${encodeURIComponent(route.query.k || '')}`
  try {
    const t = await gioHangApi.qrGiaLapXem(duongDan)
    ttin.value = t.trangThai === 'cho' ? await gioHangApi.qrGiaLapThanhToan(duongDan) : t
  } catch (e) {
    loi.value = e?.response?.data?.message || 'Không thanh toán được, vui lòng thử lại.'
  } finally {
    dangXuLy.value = false
  }
})
</script>

<template>
  <div class="tgl" data-khong-enter>
    <div class="tgl-the">
      <div class="tgl-thuong-hieu"><BrandLogo :size="38" /></div>
      <div class="small text-muted mb-3">Thanh toán chuyển khoản</div>

      <div v-if="dangXuLy" class="py-4"><div class="spinner-border text-success" role="status"></div><div class="mt-2">Đang thanh toán…</div></div>

      <div v-else-if="loi" class="tgl-ket loi" data-testid="tgl-loi">
        <i class="bi bi-x-circle-fill"></i>
        <div class="fw-bold fs-5">Không thanh toán được</div>
        <div class="small">{{ loi }}</div>
      </div>

      <div v-else-if="ttin.trangThai === 'da-tra'" class="tgl-ket ok" data-testid="tgl-thanh-cong">
        <i class="bi bi-check-circle-fill"></i>
        <div class="fw-bold fs-5">Thanh toán thành công</div>
        <div class="mt-1">Đơn <b>{{ ttin.maHoaDon }}</b> · <b>{{ vnd(ttin.soTien) }}</b></div>
        <div class="small mt-2">Đơn hàng đã được đặt thành công. Bạn có thể đóng trang này — màn hình đặt hàng sẽ tự cập nhật.</div>
      </div>

      <div v-else class="tgl-ket loi" data-testid="tgl-da-huy">
        <i class="bi bi-x-circle-fill"></i>
        <div class="fw-bold fs-5">Đơn hàng đã hủy</div>
        <div class="small">Đơn {{ ttin.maHoaDon }} đã quá thời hạn thanh toán.</div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.tgl { min-height: 100vh; background: var(--bg-store); display: flex; align-items: center; justify-content: center; padding: 20px 16px; }
.tgl-the { width: 100%; max-width: 420px; background: #fff; border-radius: 16px; box-shadow: 0 4px 20px rgba(16,24,40,.08); padding: 24px 20px; text-align: center; }
.tgl-thuong-hieu { color: #0F52BA; font-weight: 800; font-size: 26px; }
.tgl-ket { border-radius: 12px; padding: 18px 14px; }
.tgl-ket .bi { font-size: 56px; display: block; margin-bottom: 6px; }
.tgl-ket.ok { background: #E6F4EA; color: #157347; }
.tgl-ket.loi { background: #FDECEA; color: #B42318; }
</style>
