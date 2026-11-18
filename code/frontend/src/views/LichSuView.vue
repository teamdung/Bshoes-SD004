<script setup>
// #187: "Quản lý hoá đơn" theo mẫu (menu "Hóa Đơn") — bộ lọc thu gọn (tìm mã / khách / SĐT, loại hóa đơn, từ / đến ngày),
// tab lọc nhanh theo trạng thái kèm số đơn, bảng có loại hóa đơn + nút xem / in. Modal chi tiết giữ nguyên.
import { ref, computed, watch } from 'vue'
import { useRoute } from 'vue-router'
import AppShell from '../components/layout/AppShell.vue'
import DemoDataBanner from '../components/ui/DemoDataBanner.vue'
import PhanTrang from '../components/ui/PhanTrang.vue'
import { usePhanTrang } from '../composables/usePhanTrang'
import AppButton from '../components/ui/AppButton.vue'
import AppModal from '../components/ui/AppModal.vue'
import { useLichSu, moiNhatTruoc } from '../composables/useLichSu'
import { useToast } from '../composables/useToast'
import { useAuth } from '../composables/useAuth'
import { hoaDonApi } from '../api/hoaDon'
import { vnd, ngayGio } from '../utils/format'
import { stamp } from '../utils/csv'
import { printReceipt, printHtml } from '../utils/receipt'
import { hoaDonDienTuApi } from '../api/hoaDonDienTu'
import { kiemTraNguoiMua, hoaDonDienTuHtml } from '../utils/hoaDonDienTu'
import { thaoTac } from '../utils/hoaDonTrangThai'
import { gopTheoHinhThuc, moTaHinhThuc, trangThaiThanhToan, tongHoanTien } from '../utils/thanhToan'
import { LOAI_HOA_DON, loaiHoaDon, tenKhach, locHoaDon, tabTrangThai, csvHoaDon } from '../utils/hoaDonQl'

const { rows, load, isDemo } = useLichSu()
const { notify } = useToast()
const { user } = useAuth()

const boLocMo = ref(true)
const locRong = () => ({ tuKhoa: '', loai: '', tu: '', den: '' })
const loc = ref(locRong())
const trangThai = ref('')
const daLoc = computed(() => moiNhatTruoc(locHoaDon(rows.value, loc.value)))
const tabs = computed(() => tabTrangThai(daLoc.value))
const filtered = computed(() => trangThai.value === '' ? daLoc.value : daLoc.value.filter(r => r.trangThaiCode === trangThai.value))
const soDong = ref(10)
const { trang, dong, batDau } = usePhanTrang(filtered, soDong)

function xuatExcel() {
  if (!filtered.value.length) { notify('Không có hóa đơn nào để xuất', 'warning'); return }
  const a = document.createElement('a')
  a.href = URL.createObjectURL(new Blob([csvHoaDon(filtered.value)], { type: 'text/csv;charset=utf-8' }))
  a.download = `hoa-don-${stamp()}.csv`; a.click(); URL.revokeObjectURL(a.href)
}
function datLai() { loc.value = locRong(); trangThai.value = '' }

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

// UC-AD-38: khách đã trả qua hình thức nào, bao nhiêu (chỉ dòng thành công); 2 hình thức trở lên = kết hợp.
const TONE_THANH_TOAN = { 0: 'text-bg-warning', 1: 'text-bg-success', 2: 'text-bg-danger', 3: 'text-bg-secondary' }
const ketHop = (r) => gopTheoHinhThuc(r?.thanhToans).length > 1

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
if (maMo) loc.value.tuKhoa = maMo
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
function inHoaDon(row) {
  const c = row || chon.value
  if (!c) return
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
    <DemoDataBanner v-if="isDemo" what="hoá đơn" @retry="load" />
    <div class="hd-head">
      <h5 class="hd-title"><i class="bi bi-receipt"></i> Quản lý hoá đơn</h5>
    </div>

    <div class="card hd-card mb-3">
      <button type="button" class="hd-loc-head" :aria-expanded="boLocMo" @click="boLocMo = !boLocMo">
        <span><i class="bi" :class="boLocMo ? 'bi-caret-up-fill' : 'bi-caret-down-fill'"></i> Bộ lọc tìm kiếm</span>
        <small>Nhấn để thu gọn / mở rộng</small>
      </button>
      <div v-show="boLocMo" class="hd-loc">
        <div class="hd-loc-grid">
          <div>
            <label class="form-label" for="hd-tim">Tìm kiếm</label>
            <input id="hd-tim" class="form-control form-control-sm" v-model="loc.tuKhoa" placeholder="Nhập mã hóa đơn, tên khách hàng, số điện thoại..." data-testid="hd-tim">
          </div>
          <div>
            <label class="form-label" for="hd-loai">Loại hóa đơn</label>
            <select id="hd-loai" class="form-select form-select-sm" v-model="loc.loai" data-testid="hd-loai">
              <option value="">Tất cả</option>
              <option v-for="l in LOAI_HOA_DON" :key="l.value" :value="l.value">{{ l.label }}</option>
            </select>
          </div>
          <div><label class="form-label" for="hd-tu">Từ ngày</label><input id="hd-tu" type="date" class="form-control form-control-sm" v-model="loc.tu" :max="loc.den || undefined" data-testid="hd-tu"></div>
          <div><label class="form-label" for="hd-den">Đến ngày</label><input id="hd-den" type="date" class="form-control form-control-sm" v-model="loc.den" :min="loc.tu || undefined" data-testid="hd-den"></div>
        </div>
        <div class="d-flex justify-content-end gap-2 mt-3">
          <button class="btn btn-sm btn-outline-secondary" @click="datLai" data-testid="hd-dat-lai"><i class="bi bi-arrow-counterclockwise"></i> Đặt lại</button>
          <button class="btn btn-sm btn-success" @click="xuatExcel" data-testid="hd-excel"><i class="bi bi-file-earmark-excel"></i> Xuất Excel trang HĐ</button>
        </div>
      </div>
    </div>

    <div class="card hd-card">
      <div class="hd-ds-head">
        <h6 class="m-0 fw-bold"><i class="bi bi-list-ul"></i> Danh sách hóa đơn</h6>
        <small class="text-muted">Lọc nhanh theo trạng thái</small>
      </div>
      <div class="hd-tabs" role="tablist" data-testid="hd-tabs">
        <button v-for="t in tabs" :key="t.value" type="button" role="tab" class="hd-tab" :class="{ on: trangThai === t.value }"
                :aria-selected="trangThai === t.value" @click="trangThai = t.value">
          {{ t.label }} <span class="hd-so">{{ t.so }}</span>
        </button>
      </div>
      <div class="table-responsive">
        <table class="table align-middle mb-0 hd-table" data-testid="hd-bang">
          <thead><tr>
            <th>STT</th><th>Mã hóa đơn</th><th>Tên nhân viên</th><th>Khách hàng</th><th>Số điện thoại</th>
            <th>Loại hóa đơn</th><th>Tổng tiền</th><th>Ngày tạo</th><th>Trạng thái</th><th>Hành động</th>
          </tr></thead>
          <tbody>
            <tr v-for="(r, i) in dong" :key="r.id">
              <td>{{ batDau + i + 1 }}</td>
              <td class="fw-semibold">{{ r.ma }}</td>
              <td>
                <div>{{ r.nhanVien || '—' }}</div>
                <small v-if="r.maNhanVien" class="text-muted">{{ r.maNhanVien }}</small>
              </td>
              <td>{{ tenKhach(r) }}</td>
              <td>{{ r.soDienThoai || '—' }}</td>
              <td><span class="hd-loai" :class="loaiHoaDon(r).value">{{ loaiHoaDon(r).label }}</span></td>
              <td class="hd-tien">{{ vnd(r.tongTien) }}</td>
              <td class="text-nowrap">{{ ngayGio(r.ngayTao) }}</td>
              <td><span class="hd-tt" :class="'tt' + r.trangThaiCode">{{ r.trangThai }}</span></td>
              <td>
                <div class="d-inline-flex gap-2">
                  <button class="hd-nut xem" title="Xem chi tiết" @click="xem(r)" data-testid="hd-xem"><i class="bi bi-eye"></i></button>
                  <button class="hd-nut in" title="In hóa đơn" @click="inHoaDon(r)" data-testid="hd-in"><i class="bi bi-printer"></i></button>
                </div>
              </td>
            </tr>
            <tr v-if="!filtered.length"><td colspan="10" class="text-center text-muted py-4">Không có hóa đơn</td></tr>
          </tbody>
        </table>
      </div>
      <div class="d-flex align-items-end gap-3 flex-wrap">
        <PhanTrang class="flex-grow-1" :trang="trang" :so-muc="filtered.length" :moi-trang="soDong" don-vi="hóa đơn" @doi="trang = $event" />
        <select class="form-select form-select-sm hd-so-dong" v-model.number="soDong" aria-label="Số bản ghi / trang" data-testid="hd-so-dong">
          <option v-for="s in [10, 15, 20, 50]" :key="s" :value="s">{{ s }} bản ghi / trang</option>
        </select>
      </div>
    </div>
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
        <AppButton v-if="chon" variant="outline-secondary" @click="inHoaDon()">In hóa đơn</AppButton>
        <AppButton v-if="chon && tt(chon).daGiao" variant="primary" @click="daGiao">Đánh dấu Hoàn thành</AppButton>
        <AppButton v-if="chon && tt(chon).traHang" variant="outline-danger" @click="traHang">Trả hàng</AppButton>
        <AppButton variant="secondary" @click="modalOpen = false">Đóng</AppButton>
      </template>
    </AppModal>
  </AppShell>
</template>

<style scoped>
.hd-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.hd-title { margin: 0; font-weight: 700; color: var(--c-text); }
.hd-card { padding: 14px 16px; border: 1px solid var(--c-border); }
.hd-loc-head { width: 100%; display: flex; justify-content: space-between; align-items: center; border: 0; border-radius: 6px; background: #1F2933; color: #fff; padding: 10px 14px; font-weight: 600; font-size: 14px; }
.hd-loc-head small { font-weight: 400; font-size: 11.5px; opacity: .85; }
.hd-loc { padding: 14px 4px 0; }
.hd-loc .form-label { font-size: 13px; margin-bottom: 4px; }
.hd-loc-grid { display: grid; grid-template-columns: 2fr 1.2fr 1fr 1fr; gap: 14px 20px; }
.hd-ds-head { display: flex; align-items: baseline; gap: 10px; margin-bottom: 10px; }
.hd-tabs { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 12px; }
.hd-tab { border: 1px solid var(--c-border); background: #fff; color: var(--c-text); border-radius: 999px; padding: 5px 14px; font-size: 13px; font-weight: 500; }
.hd-tab.on { background: #1F2933; border-color: #1F2933; color: #fff; }
.hd-so { display: inline-block; min-width: 20px; margin-left: 4px; padding: 0 6px; border-radius: 999px; background: #F1F5F9; color: #475569; font-size: 11px; font-weight: 700; }
.hd-tab.on .hd-so { background: #fff; color: #1F2933; }
.hd-table thead th { background: #1F2933; color: #fff; font-size: 12.5px; font-weight: 600; text-align: center; white-space: nowrap; padding: 11px 6px; }
.hd-table tbody td { text-align: center; font-size: 13px; padding: 10px 6px; }
.hd-tien { color: #DC2626; font-weight: 700; white-space: nowrap; }
.hd-loai { display: inline-block; font-size: 11px; font-weight: 700; padding: 3px 10px; border-radius: 999px; white-space: nowrap; color: #fff; }
.hd-loai.quay { background: #2563EB; }
.hd-loai.quay-giao { background: #0891B2; }
.hd-loai.online { background: #7C3AED; }
.hd-tt { display: inline-block; font-size: 11px; font-weight: 700; padding: 3px 8px; border-radius: 6px; white-space: nowrap; background: #F1F5F9; color: #475569; }
.hd-tt.tt0, .hd-tt.tt5, .hd-tt.tt7 { background: #FEF3C7; color: #B45309; }
.hd-tt.tt1 { background: #DBEAFE; color: #1D4ED8; }
.hd-tt.tt2 { background: #CFFAFE; color: #0E7490; }
.hd-tt.tt3 { background: #DCFCE7; color: #15803D; }
.hd-tt.tt4 { background: #FEE2E2; color: #B91C1C; }
.hd-nut { width: 30px; height: 30px; border-radius: 6px; display: inline-flex; align-items: center; justify-content: center; }
.hd-nut.xem { border: 1px solid #F5B301; background: #FFFBEB; color: #B7791F; }
.hd-nut.in { border: 1px solid #94A3B8; background: #F8FAFC; color: #334155; }
.hd-so-dong { width: auto; margin-top: 18px; }
@media (max-width: 992px) { .hd-loc-grid { grid-template-columns: 1fr 1fr; } }
@media (max-width: 576px) { .hd-loc-grid { grid-template-columns: 1fr; } }
.tt-the { border: 1px solid var(--c-border); border-radius: var(--radius-sm); padding: 6px 12px; min-width: 140px; background: var(--c-primary-subtle); }
</style>
