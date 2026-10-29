<script setup>
import { ref } from 'vue'
import AppShell from '../components/layout/AppShell.vue'
import PageHeader from '../components/ui/PageHeader.vue'
import DemoDataBanner from '../components/ui/DemoDataBanner.vue'
import SearchBar from '../components/ui/SearchBar.vue'
import AppSelect from '../components/ui/AppSelect.vue'
import DataTable from '../components/ui/DataTable.vue'
import AppButton from '../components/ui/AppButton.vue'
import AppModal from '../components/ui/AppModal.vue'
import StatusBadge from '../components/ui/StatusBadge.vue'
import { useLichSu } from '../composables/useLichSu'
import { useToast } from '../composables/useToast'
import { useAuth } from '../composables/useAuth'
import { hoaDonApi } from '../api/hoaDon'
import { vnd, ngayGio } from '../utils/format'
import { printReceipt } from '../utils/receipt'
import { TT_LABEL, trangThaiTone, thaoTac } from '../utils/hoaDonTrangThai'
import { gopTheoHinhThuc, moTaHinhThuc, trangThaiThanhToan, tongHoanTien } from '../utils/thanhToan'

const { keyword, trangThai, filtered, load, isDemo } = useLichSu()
const { notify } = useToast()
const { user } = useAuth()

function loi(e, fallback) { notify(e?.response?.data?.message || fallback, 'warning') }
async function daGiao() {
  try { await hoaDonApi.daGiao(chon.value.id); notify('Hoàn thành ' + chon.value.ma, 'success'); modalOpen.value = false; await load() }
  catch (e) { loi(e, 'Chỉ đơn Đã xác nhận / Đang giao mới hoàn thành được') }
}
async function traHang() {
  if (!confirm(`Trả hàng ${chon.value.ma}? Kho sẽ được hoàn lại và hóa đơn chuyển Đã hủy.`)) return
  try { await hoaDonApi.traHang(chon.value.id, user.value?.id); notify('Đã trả hàng ' + chon.value.ma, 'success'); modalOpen.value = false; await load() }
  catch (e) { loi(e, 'Chỉ hóa đơn Hoàn thành mới trả hàng được') }
}
const tt = (r) => thaoTac(r.trangThaiCode, r.online)

const statusOptions = [
  { value: '', label: '-- Trạng thái --' },
  ...Object.entries(TT_LABEL).map(([code, label]) => ({ value: Number(code), label })),
]

const columns = [
  { key: 'ma', label: 'Mã HĐ' },
  { key: 'khach', label: 'Khách' },
  { key: 'nhanVien', label: 'Nhân viên' },
  { key: 'ngayTao', label: 'Ngày tạo' },
  { key: 'tongTien', label: 'Tổng tiền', align: 'end' },
  { key: 'thanhToan', label: 'Thanh toán' },
  { key: 'trangThai', label: 'Trạng thái' }
]

// UC-AD-38: khách đã trả qua hình thức nào, bao nhiêu (chỉ dòng thành công); 2 hình thức trở lên = kết hợp.
const TONE_THANH_TOAN = { 0: 'text-bg-warning', 1: 'text-bg-success', 2: 'text-bg-danger', 3: 'text-bg-secondary' }
const ketHop = (r) => gopTheoHinhThuc(r?.thanhToans).length > 1

function statusOf(row) {
  return trangThaiTone(row.trangThaiCode)
}

const modalOpen = ref(false)
const chon = ref(null)

function xem(row) {
  chon.value = row
  modalOpen.value = true
}

// Reprint an already-recorded invoice. Maps the lịch sử row (`chon`) into the
// normalized receipt shape shared with the POS (see utils/receipt.js). Fields
// not present on the history payload (voucher amount, subtotal) default sensibly
// rather than being fabricated. Hình thức in kèm số tiền từng hình thức (UC-AD-38).
function inHoaDon() {
  if (!chon.value) return
  const c = chon.value
  const items = (c.chiTiet || []).map(d => ({
    ten: d.ten,
    soLuong: d.soLuong,
    donGia: d.donGia,
    thanhTien: d.thanhTien != null ? d.thanhTien : (d.donGia || 0) * (d.soLuong || 0),
  }))
  const giamGia = Number(c.tienGiamGia) || 0
  const tongTien = Number(c.tongTien) || 0
  const tamTinh = c.tongTienBanDau != null ? Number(c.tongTienBanDau) : tongTien + giamGia - (Number(c.phiShip) || 0)
  const ok = printReceipt({
    ma: c.ma,
    ngay: ngayGio(c.ngayTao),
    khach: c.khach || 'Khách lẻ',
    hinhThuc: moTaHinhThuc(c.thanhToans) || c.phuongThucThanhToan || '',
    items,
    tamTinh, giamGia, phiShip: Number(c.phiShip) || 0,
    phaiTra: tongTien,
    paid: Number(c.tienConThieu) === 0,
  })
  if (!ok) notify('In hoá đơn thất bại — vui lòng thử lại', 'danger')
}
</script>

<template>
  <AppShell>
    <DemoDataBanner v-if="isDemo" what="lịch sử hoá đơn" @retry="load" />
    <PageHeader title="Lịch sử hoá đơn" />

    <div class="d-flex gap-2 mb-3">
      <SearchBar v-model="keyword" placeholder="Tìm mã HĐ / khách..." />
      <AppSelect v-model="trangThai" :options="statusOptions" style="max-width: 200px" />
    </div>

    <DataTable :columns="columns" :rows="filtered">
      <template #cell-tongTien="{ value }">{{ vnd(value) }}</template>
      <template #cell-ngayTao="{ value }">{{ ngayGio(value) }}</template>
      <template #cell-thanhToan="{ row }">
        <div v-for="g in gopTheoHinhThuc(row.thanhToans)" :key="g.phuongThuc" class="small text-nowrap">
          {{ g.phuongThuc }}: <b>{{ vnd(g.soTien) }}</b>
        </div>
        <div v-if="tongHoanTien(row.thanhToans)" class="small text-nowrap text-danger">Hoàn tiền: <b>−{{ vnd(tongHoanTien(row.thanhToans)) }}</b></div>
        <span v-if="!gopTheoHinhThuc(row.thanhToans).length && !tongHoanTien(row.thanhToans)" class="small text-muted">Chưa thanh toán</span>
        <span v-if="ketHop(row)" class="badge text-bg-info">Kết hợp</span>
      </template>
      <template #cell-trangThai="{ row, value }"><StatusBadge :status="statusOf(row)" :label="value" /></template>
      <template #actions="{ row }">
        <AppButton size="sm" variant="outline-secondary" @click="xem(row)">Chi tiết</AppButton>
      </template>
    </DataTable>

    <AppModal v-model:open="modalOpen" size="lg" :title="chon ? `Hoá đơn ${chon.ma}` : ''">
      <template v-if="chon">
        <p class="mb-2">
          <b>Khách:</b> {{ chon.khach }} — <b>NV:</b> {{ chon.nhanVien }} — <b>Ngày:</b> {{ ngayGio(chon.ngayTao) }}
        </p>
        <table class="table table-sm">
          <thead>
            <tr><th>Sản phẩm</th><th class="text-end">SL</th><th class="text-end">Đơn giá</th><th class="text-end">Thành tiền</th></tr>
          </thead>
          <tbody>
            <tr v-for="d in chon.chiTiet" :key="d.ten">
              <td>{{ d.ten }}</td>
              <td class="text-end">{{ d.soLuong }}</td>
              <td class="text-end">{{ vnd(d.donGia) }}</td>
              <td class="text-end">{{ vnd(d.donGia * d.soLuong) }}</td>
            </tr>
          </tbody>
        </table>
        <div class="text-end fs-5">Tổng: <b style="color: var(--c-primary)">{{ vnd(chon.tongTien) }}</b></div>

        <!-- Thanh toán (UC-AD-38) -->
        <h6 class="fw-bold mt-3 mb-2">
          Thanh toán
          <span v-if="ketHop(chon)" class="badge text-bg-info ms-1">Kết hợp {{ gopTheoHinhThuc(chon.thanhToans).length }} hình thức</span>
        </h6>
        <div v-if="gopTheoHinhThuc(chon.thanhToans).length" class="d-flex flex-wrap gap-2 mb-2">
          <div v-for="g in gopTheoHinhThuc(chon.thanhToans)" :key="g.phuongThuc" class="tt-the">
            <div class="small text-muted">{{ g.phuongThuc }}</div>
            <b>{{ vnd(g.soTien) }}</b>
          </div>
        </div>
        <table v-if="(chon.thanhToans || []).length" class="table table-sm mb-2">
          <thead>
            <tr class="small"><th>Hình thức</th><th class="text-end">Số tiền</th><th>Trạng thái</th><th>Mã GD</th><th>Thời gian</th></tr>
          </thead>
          <tbody>
            <tr v-for="t in chon.thanhToans" :key="t.id" class="small">
              <td>{{ t.phuongThuc || t.maPhuongThuc }}<div v-if="t.ghiChu" class="text-muted">{{ t.ghiChu }}</div></td>
              <td class="text-end">{{ vnd(t.soTien) }}</td>
              <td><span class="badge" :class="TONE_THANH_TOAN[t.trangThai] || 'text-bg-light'">{{ trangThaiThanhToan(t.trangThai) }}</span></td>
              <td>{{ t.maGiaoDich || '—' }}</td>
              <td>{{ t.thoiGian ? ngayGio(t.thoiGian) : '—' }}</td>
            </tr>
          </tbody>
        </table>
        <p v-else class="small text-muted mb-2">Chưa có lần thanh toán nào.</p>
        <div class="small d-flex flex-column align-items-end">
          <div v-if="Number(chon.phiShip) > 0" class="phi-ship">Phí vận chuyển: <b>{{ vnd(chon.phiShip) }}</b></div>
          <div>Phải trả: <b>{{ vnd(chon.tongTien) }}</b></div>
          <div v-if="chon.tongTienDaThanhToan != null">Đã thanh toán: <b class="text-success">{{ vnd(chon.tongTienDaThanhToan) }}</b></div>
          <div v-if="tongHoanTien(chon.thanhToans)">Đã hoàn cho khách: <b class="text-danger">−{{ vnd(tongHoanTien(chon.thanhToans)) }}</b></div>
          <div v-if="Number(chon.tienConThieu) > 0">Còn thiếu: <b class="text-danger">{{ vnd(chon.tienConThieu) }}</b></div>
        </div>
      </template>
      <template #footer>
        <AppButton v-if="chon" variant="outline-secondary" @click="inHoaDon">In hóa đơn</AppButton>
        <AppButton v-if="chon && tt(chon).daGiao" variant="primary" @click="daGiao">Đánh dấu Hoàn thành</AppButton>
        <AppButton v-if="chon && tt(chon).traHang" variant="outline-danger" @click="traHang">Trả hàng</AppButton>
        <AppButton variant="secondary" @click="modalOpen = false">Đóng</AppButton>
      </template>
    </AppModal>
  </AppShell>
</template>

<style scoped>
.tt-the { border: 1px solid var(--c-border); border-radius: var(--radius-sm); padding: 6px 12px; min-width: 140px; background: var(--c-primary-subtle); }
</style>
