<script setup>
// Chi tiết một đơn của khách (UC-AD-36) — dùng chung cho /tai-khoan (tab Đơn hàng) và /gio-hang (tab Đơn của tôi).
// `don` là HoaDonDto: chiTiet, tongTienBanDau, tienGiamGia, thanhToans, ...
import { vnd, ngayGio } from '../../utils/format'
import { moTaNgayGiao } from '../../utils/phiShip'
import ThanhToanChuyenKhoan from './ThanhToanChuyenKhoan.vue'
import GiaoLaiKhach from './GiaoLaiKhach.vue'
import OtpThanhToanModal from './OtpThanhToanModal.vue'
import { ref } from 'vue'
import { dongChoThe } from '../../utils/lienKet'
import { useCustomerAuth } from '../../composables/useCustomerAuth'

defineProps({
  don: { type: Object, required: true },
  taiLai: { type: Function, default: null },   // UC-AD-68: tải lại đơn để khối chuyển khoản tự cập nhật
})
const emit = defineEmits(['cap-nhat'])

const TT_THANH_TOAN = { 0: 'Chờ xác nhận', 1: 'Thành công', 2: 'Thất bại', 3: 'Hoàn tiền' }
// #215: đơn trả bằng ngân hàng / thẻ liên kết còn chờ OTP — thanh toán lại ngay trong chi tiết đơn
const { isAuthed } = useCustomerAuth()
const donOtp = ref(null)
</script>

<template>
  <div class="don-ct">
    <div class="fw-semibold small mb-1">Chi tiết đơn hàng {{ don.ma }}</div>
    <!-- UC-AD-68: mã QR chuyển khoản lưu trong chi tiết đơn tới khi khách thanh toán / đơn hết hạn -->
    <ThanhToanChuyenKhoan :don="don" :tai-lai="taiLai" class="mb-2" @cap-nhat="d => emit('cap-nhat', d)" />
    <div v-if="dongChoThe(don) && don.trangThaiCode === 0" class="alert alert-warning py-2 px-3 small d-flex align-items-center gap-2 flex-wrap mb-2" data-testid="cho-otp">
      <span class="flex-grow-1"><i class="bi bi-credit-card"></i> Chưa thanh toán {{ vnd(dongChoThe(don).soTien) }} —
        {{ (dongChoThe(don).ghiChu || '').replace('Chờ xác thực OTP — ', '') }}</span>
      <span v-if="don.hetHangThanhToan" class="text-danger w-100">{{ don.hetHangThanhToan }}</span>
      <button v-else-if="isAuthed" type="button" class="btn btn-sm btn-primary" data-testid="thanh-toan-the" @click="donOtp = don">Thanh toán ngay</button>
      <span v-else class="text-muted">Đăng nhập để thanh toán.</span>
    </div>
    <OtpThanhToanModal :don="donOtp" @close="donOtp = null" @xong="d => { donOtp = null; emit('cap-nhat', d) }" />
    <!-- #163 UC-AD-97: giao không thành công — khách tự cập nhật SĐT / địa chỉ / ngày hẹn -->
    <GiaoLaiKhach :don="don" @cap-nhat="d => emit('cap-nhat', d)" />
    <table class="table table-sm align-middle mb-2">
      <thead><tr class="small text-muted"><th>Sản phẩm</th><th class="text-end">Đơn giá</th><th class="text-center">SL</th><th class="text-end">Thành tiền</th></tr></thead>
      <tbody>
        <tr v-for="c in don.chiTiet || []" :key="c.id" class="small">
          <td>{{ c.ten }}<div v-if="c.sku" class="text-muted">{{ c.sku }}</div></td>
          <td class="text-end">{{ vnd(c.donGia) }}</td>
          <td class="text-center">{{ c.soLuong }}</td>
          <td class="text-end">{{ vnd(c.thanhTien) }}</td>
        </tr>
        <tr v-if="!(don.chiTiet || []).length"><td colspan="4" class="text-muted small">Không có sản phẩm.</td></tr>
      </tbody>
    </table>
    <div class="row g-3 small">
      <div class="col-sm-6">
        <div class="fw-semibold mb-1">Nhận hàng</div>
        <div><i class="bi bi-person"></i> {{ don.khach || '—' }}</div>
        <div v-if="don.soDienThoai"><i class="bi bi-telephone"></i> {{ don.soDienThoai }}</div>
        <div v-if="don.diaChi"><i class="bi bi-geo-alt"></i> {{ don.diaChi }}</div>
        <div v-if="don.ghiChu" class="text-muted"><i class="bi bi-chat-left-text"></i> {{ don.ghiChu }}</div>
        <div class="text-muted mt-1">Đặt lúc {{ ngayGio(don.ngayTao) }}</div>
        <div v-if="don.ngayGiaoDuKien" class="text-muted"><i class="bi bi-truck"></i> Giao dự kiến {{ moTaNgayGiao(don.ngayGiaoDuKien) }}</div>
      </div>
      <div class="col-sm-6">
        <div class="d-flex justify-content-between"><span class="text-muted">Tạm tính</span><span>{{ vnd(don.tongTienBanDau ?? don.tongTien) }}</span></div>
        <div v-if="Number(don.tienGiamGia) > 0" class="d-flex justify-content-between"><span class="text-muted">Giảm giá</span><span class="text-danger">−{{ vnd(don.tienGiamGia) }}</span></div>
        <div v-if="Number(don.phiShip) > 0 || don.ngayGiaoDuKien" class="d-flex justify-content-between"><span class="text-muted">Phí vận chuyển</span><span>{{ vnd(don.phiShip) }}</span></div>
        <div v-if="Number(don.tienGiamPhiShip) > 0" class="d-flex justify-content-between"><span class="text-muted">Đã giảm phí ship ({{ don.maPhieuFreeship }})</span><span class="text-danger">−{{ vnd(don.tienGiamPhiShip) }}</span></div>
        <div class="d-flex justify-content-between fw-bold"><span>Tổng cộng</span><span class="tong">{{ vnd(don.tongTien) }}</span></div>
        <div v-if="don.tongTienDaThanhToan != null" class="d-flex justify-content-between"><span class="text-muted">Đã thanh toán</span><span>{{ vnd(don.tongTienDaThanhToan) }}</span></div>
        <div v-if="Number(don.tienConThieu) > 0" class="d-flex justify-content-between"><span class="text-muted">Còn phải trả</span><span class="text-warning">{{ vnd(don.tienConThieu) }}</span></div>
        <div v-if="(don.thanhToans || []).length" class="mt-2">
          <div class="fw-semibold mb-1">Thanh toán</div>
          <div v-for="t in don.thanhToans" :key="t.id" class="d-flex justify-content-between">
            <span>{{ t.phuongThuc }} <span class="text-muted">· {{ TT_THANH_TOAN[t.trangThai] || '—' }}</span></span>
            <span>{{ vnd(t.soTien) }}</span>
          </div>
        </div>
        <div v-else class="text-muted mt-2">Thanh toán khi nhận hàng (COD)</div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.don-ct { border-top: 1px dashed #e5e7eb; padding-top: 8px; }
.tong { color: #0F52BA; }
</style>
