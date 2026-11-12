<script setup>
import { ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import AppShell from '../components/layout/AppShell.vue'
import PageHeader from '../components/ui/PageHeader.vue'
import DemoDataBanner from '../components/ui/DemoDataBanner.vue'
import SearchBar from '../components/ui/SearchBar.vue'
import AppSelect from '../components/ui/AppSelect.vue'
import DataTable from '../components/ui/DataTable.vue'
import PhanTrang from '../components/ui/PhanTrang.vue'
import { usePhanTrang } from '../composables/usePhanTrang'
import AppButton from '../components/ui/AppButton.vue'
import AppModal from '../components/ui/AppModal.vue'
import StatusBadge from '../components/ui/StatusBadge.vue'
import { useLichSu } from '../composables/useLichSu'
import { useToast } from '../composables/useToast'
import { useAuth } from '../composables/useAuth'
import { hoaDonApi } from '../api/hoaDon'
import { vnd, ngayGio } from '../utils/format'
import { printReceipt, printHtml } from '../utils/receipt'
import { hoaDonDienTuApi } from '../api/hoaDonDienTu'
import { kiemTraNguoiMua, hoaDonDienTuHtml } from '../utils/hoaDonDienTu'
import { TT_LABEL, trangThaiTone, thaoTac } from '../utils/hoaDonTrangThai'
import { gopTheoHinhThuc, moTaHinhThuc, trangThaiThanhToan, tongHoanTien } from '../utils/thanhToan'

const { keyword, trangThai, filtered, load, isDemo } = useLichSu()
const { trang, dong, batDau } = usePhanTrang(filtered)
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
  taiHddt(row)
}

// ---- UC-AD-67: hóa đơn điện tử mô phỏng của hóa đơn đang xem ----
const hddt = ref(null)
const hddtForm = ref({ tenDonVi: '', maSoThue: '', diaChi: '', email: '' })
const hddtLoi = ref('')
const dangLap = ref(false)
async function taiHddt(row) {
  hddt.value = null; hddtLoi.value = ''
  hddtForm.value = { tenDonVi: '', maSoThue: '', diaChi: '', email: '' }
  try { const d = await hoaDonDienTuApi.theoHoaDon(row.id); if (chon.value?.id === row.id) hddt.value = d }
  catch { /* chưa có hoặc không tải được: vẫn cho lập */ }
}
async function lapHddt() {
  hddtLoi.value = kiemTraNguoiMua(hddtForm.value)
  if (hddtLoi.value) return
  dangLap.value = true
  try {
    hddt.value = await hoaDonDienTuApi.lap(chon.value.id, hddtForm.value)
    notify(`Đã xuất hóa đơn điện tử (mô phỏng) cho ${chon.value.ma} — mã tra cứu ${hddt.value.maTraCuu}`, 'success')
  } catch (e) { hddtLoi.value = e?.response?.data?.message || 'Không xuất được hóa đơn điện tử.' }
  finally { dangLap.value = false }
}
const inHddt = () => printHtml(hoaDonDienTuHtml(hddt.value))

// Từ màn bán tại quầy: /lich-su?ma=HD7 mở luôn hóa đơn vừa tạo.
const maMo = String(useRoute().query.ma || '')
if (maMo) keyword.value = maMo
let daMoTuLink = false
watch(filtered, rows => {
  if (!maMo || daMoTuLink) return
  const row = (rows || []).find(x => x.ma === maMo)
  if (row) { daMoTuLink = true; xem(row) }
}, { immediate: true })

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

    <DataTable :columns="columns" :rows="dong" :bat-dau="batDau">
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
    <PhanTrang :trang="trang" :so-muc="filtered.length" :moi-trang="15" don-vi="hóa đơn" @doi="trang = $event" />

    <AppModal v-model:open="modalOpen" size="lg" :title="chon ? `Hoá đơn ${chon.ma}` : ''">
      <template v-if="chon">
        <p class="mb-2">
          <b>Khách:</b> {{ chon.khach }} — <b>NV:</b> {{ chon.nhanVien }} — <b>Ngày:</b> {{ ngayGio(chon.ngayTao) }}
        </p>
        <table class="table table-sm">
          <thead>
            <tr><th class="text-center">STT</th><th>Sản phẩm</th><th class="text-end">SL</th><th class="text-end">Đơn giá</th><th class="text-end">Thành tiền</th></tr>
          </thead>
          <tbody>
            <tr v-for="(d, i) in chon.chiTiet" :key="d.ten">
              <td class="text-center">{{ i + 1 }}</td>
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
            <tr class="small"><th class="text-center">STT</th><th>Hình thức</th><th class="text-end">Số tiền</th><th>Trạng thái</th><th>Mã GD</th><th>Thời gian</th></tr>
          </thead>
          <tbody>
            <tr v-for="(t, i) in chon.thanhToans" :key="t.id" class="small">
              <td class="text-center">{{ i + 1 }}</td>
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

        <!-- Hóa đơn điện tử mô phỏng (UC-AD-67) -->
        <div class="hddt-box border-top mt-3 pt-2">
          <h6 class="fw-bold mb-2">Hóa đơn điện tử <span class="badge text-bg-warning">Mô phỏng</span></h6>
          <div v-if="hddt" class="small hddt-co">
            <div>Ký hiệu <b>{{ hddt.kyHieu }}</b> · số <b>{{ String(hddt.soHoaDon).padStart(7, '0') }}</b> · mã tra cứu <b class="ma-tra-cuu">{{ hddt.maTraCuu }}</b></div>
            <div>{{ hddt.tenDonVi }} · MST {{ hddt.maSoThue }} · {{ hddt.email }} <span class="text-muted">({{ hddt.trangThaiEmail }})</span></div>
            <div>Tổng thanh toán {{ vnd(hddt.tongThanhToan) }} (thuế GTGT {{ hddt.thueSuat }}%: {{ vnd(hddt.tienThue) }})</div>
            <div :class="hddt.trangThai === 'Hợp lệ' ? 'text-success' : 'text-danger fw-semibold'">Trạng thái: {{ hddt.trangThai }}</div>
            <div class="d-flex gap-2 mt-1">
              <AppButton size="sm" variant="outline-secondary" @click="inHddt">In / Lưu PDF</AppButton>
              <router-link class="btn btn-sm btn-outline-primary" :to="`/hoa-don-dien-tu/${hddt.maTraCuu}`" target="_blank">Trang tra cứu</router-link>
            </div>
          </div>
          <div v-else-if="chon.trangThaiCode === 3" class="hddt-form">
            <div class="row g-2 small">
              <div class="col-md-6"><input class="form-control form-control-sm" v-model="hddtForm.tenDonVi" placeholder="Tên đơn vị" aria-label="Tên đơn vị"></div>
              <div class="col-md-6"><input class="form-control form-control-sm" v-model="hddtForm.maSoThue" placeholder="Mã số thuế" aria-label="Mã số thuế"></div>
              <div class="col-md-6"><input class="form-control form-control-sm" v-model="hddtForm.diaChi" placeholder="Địa chỉ đơn vị" aria-label="Địa chỉ đơn vị"></div>
              <div class="col-md-6"><input class="form-control form-control-sm" v-model="hddtForm.email" placeholder="Email nhận hóa đơn" aria-label="Email nhận hóa đơn"></div>
            </div>
            <div v-if="hddtLoi" class="text-danger small mt-1">{{ hddtLoi }}</div>
            <AppButton size="sm" variant="success" class="mt-2" :disabled="dangLap" @click="lapHddt">Xuất hóa đơn điện tử</AppButton>
          </div>
          <p v-else class="small text-muted mb-0">Chỉ hóa đơn Hoàn thành mới xuất được hóa đơn điện tử.</p>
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
