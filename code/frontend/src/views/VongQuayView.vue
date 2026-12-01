<script setup>
// #230: quản lý Vòng quay may mắn (nhóm Khuyến Mãi). Tab Lượt quay & trao quà: tổng kết, trao quà tại quầy (SĐT + mã),
// danh sách lượt / người trúng, cập nhật gửi quà. Tab Chương trình & quà: thời gian, ngưỡng, hạn quà; ô quà (tỉ lệ, số lượng).
import { ref, computed, onMounted, watch } from 'vue'
import AppShell from '../components/layout/AppShell.vue'
import AppModal from '../components/ui/AppModal.vue'
import ONhapTien from '../components/ui/ONhapTien.vue'
import PhanTrang from '../components/ui/PhanTrang.vue'
import VongQuaySvg from '../components/vong-quay/VongQuaySvg.vue'
import { usePhanTrang } from '../composables/usePhanTrang'
import { useToast } from '../composables/useToast'
import { vongQuayQlApi } from '../api/vongQuay'
import { vnd } from '../utils/format'
import { LOAI_QUA, TRANG_THAI_NHAN, mauO, phanTramTuPhanVan, phanVanTuPhanTram, hienPhanTram } from '../utils/vongQuay'

const { notify } = useToast()
const tab = ref('luot')
const ct = ref(null)
const dsQua = ref([])
const tongKet = ref({})
async function taiCt() {
  try { const r = await vongQuayQlApi.chuongTrinh(); ct.value = { ...r.chuongTrinh }; dsQua.value = r.qua; tongKet.value = r.tongKet; datLaiTiLe() }
  catch (e) { notify(e?.response?.data?.message || 'Không tải được chương trình', 'warning') }
}
// #233: xác suất nhập thẳng % (lưu phần vạn); tổng các ô đang bật phải đúng 100% mới lưu được
const tiLeNhap = ref({})
function datLaiTiLe() { tiLeNhap.value = Object.fromEntries(dsQua.value.map(q => [q.id, hienPhanTram(phanTramTuPhanVan(q.tiLe))])) }
const tiLeLoi = computed(() => dsQua.value.some(q => phanVanTuPhanTram(tiLeNhap.value[q.id]) == null))
const tongPhanVan = computed(() => dsQua.value.filter(q => q.trangThai).reduce((t, q) => t + (phanVanTuPhanTram(tiLeNhap.value[q.id]) || 0), 0))
const daDoiTiLe = computed(() => dsQua.value.some(q => phanVanTuPhanTram(tiLeNhap.value[q.id]) !== q.tiLe))
const dangLuuTiLe = ref(false)
async function luuTiLe() {
  if (tiLeLoi.value) { notify('Xác suất mỗi ô từ 0 đến 100%', 'warning'); return }
  if (tongPhanVan.value !== 10000) { notify(`Tổng xác suất đang là ${hienPhanTram(tongPhanVan.value / 100)}% — phải đúng 100%`, 'warning'); return }
  dangLuuTiLe.value = true
  try {
    dsQua.value = await vongQuayQlApi.luuTiLe(Object.fromEntries(dsQua.value.map(q => [q.id, phanVanTuPhanTram(tiLeNhap.value[q.id])])))
    datLaiTiLe(); notify('Đã lưu xác suất', 'success')
  } catch (e) { notify(e?.response?.data?.message || 'Không lưu được xác suất', 'warning') } finally { dangLuuTiLe.value = false }
}
const oXemThu = computed(() => dsQua.value.filter(q => q.trangThai).map(q => ({ id: q.id, ten: q.ten, loai: q.loai, mau: q.mau })))
const ngay = (iso) => (iso ? String(iso).slice(0, 10).split('-').reverse().join('/') : '')
const gio = (iso) => (iso ? new Date(iso).toLocaleString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh', hour: '2-digit', minute: '2-digit', day: '2-digit', month: '2-digit' }) : '')
const giaTriQua = (q) => q.loai === 'VOUCHER_TIEN' ? vnd(q.giaTri) : q.loai === 'VOUCHER_PHAN_TRAM' ? `${Number(q.giaTri)}%${q.giamToiDa ? ' (tối đa ' + vnd(q.giamToiDa) + ')' : ''}` : '—'

// ---- lượt quay
const loc = ref({ q: '', loai: '', trangThaiNhan: '' })
const dsLuot = ref([])
async function taiLuot() {
  try { dsLuot.value = await vongQuayQlApi.luot({ q: loc.value.q.trim() || undefined, loai: loc.value.loai || undefined, trangThaiNhan: loc.value.trangThaiNhan === '' ? undefined : loc.value.trangThaiNhan }) }
  catch (e) { notify(e?.response?.data?.message || 'Không tải được lượt quay', 'warning') }
}
let hen = null
watch(() => loc.value.q, () => { clearTimeout(hen); hen = setTimeout(taiLuot, 300) })
watch(() => [loc.value.loai, loc.value.trangThaiNhan], taiLuot)
const { trang, dong, batDau } = usePhanTrang(dsLuot)

const trao = ref({ maNhan: '', soDienThoai: '' })
async function traoQua() {
  if (!trao.value.maNhan.trim() || !trao.value.soDienThoai.trim()) { notify('Nhập mã nhận quà và SĐT khách', 'warning'); return }
  try {
    const l = await vongQuayQlApi.trao(trao.value.maNhan.trim(), trao.value.soDienThoai.trim())
    notify(`Đã trao ${l.tenQua} cho ${l.tenKhach}`, 'success')
    trao.value = { maNhan: '', soDienThoai: '' }
    await Promise.all([taiLuot(), taiCt()])
  } catch (e) { notify(e?.response?.data?.message || 'Không trao được quà', 'warning') }
}
async function daGui(l) {
  const ma = prompt(`Đã gửi ${l.tenQua} cho ${l.tenKhach}? Nhập mã vận đơn (có thể để trống):`, '')
  if (ma === null) return
  try { await vongQuayQlApi.gui(l.id, 4, ma); notify('Đã cập nhật: đã gửi', 'success'); await Promise.all([taiLuot(), taiCt()]) }
  catch (e) { notify(e?.response?.data?.message || 'Không cập nhật được', 'warning') }
}
async function daNhan(l) {
  if (!confirm(`Khách đã nhận ${l.tenQua}?`)) return
  try { await vongQuayQlApi.gui(l.id, 5, null); notify('Đã cập nhật: khách đã nhận', 'success'); await taiLuot() }
  catch (e) { notify(e?.response?.data?.message || 'Không cập nhật được', 'warning') }
}
const mauTt = (l) => (l.loai !== 'HIEN_VAT' ? 'secondary' : { 0: 'warning', 1: 'info', 2: 'info', 3: 'danger', 4: 'primary', 5: 'success' }[l.trangThaiNhan])

// ---- chương trình + quà
const dangLuuCt = ref(false)
async function luuCt() {
  dangLuuCt.value = true
  try { await vongQuayQlApi.luuChuongTrinh({ ...ct.value, nguong: Number(ct.value.nguong) }); notify('Đã lưu chương trình', 'success'); await taiCt() }
  catch (e) { notify(e?.response?.data?.message || 'Không lưu được', 'warning') } finally { dangLuuCt.value = false }
}
const fQua = ref(null)
function moQua(q) {
  fQua.value = q ? { ...q, giaTri: q.giaTri == null ? '' : Number(q.giaTri), giamToiDa: q.giamToiDa == null ? '' : Number(q.giamToiDa), donToiThieu: q.donToiThieu == null ? '' : Number(q.donToiThieu), soLuong: q.soLuong ?? '' }
    : { id: null, ten: '', loai: 'VOUCHER_TIEN', giaTri: '', giamToiDa: '', donToiThieu: '', soLuong: '', mau: '#E53935', thuTu: dsQua.value.length + 1, trangThai: true }
}
async function luuQua() {
  const f = fQua.value
  const so = (v) => (v === '' || v == null ? null : Number(v))
  // #233: không gửi xác suất — quà mới 0%, quà cũ giữ nguyên; đặt xác suất ở bảng
  const body = { ten: f.ten, loai: f.loai, giaTri: so(f.giaTri), giamToiDa: so(f.giamToiDa), donToiThieu: so(f.donToiThieu),
    soLuong: so(f.soLuong), mau: f.mau, thuTu: Number(f.thuTu) || 0, trangThai: f.trangThai }
  try {
    if (f.id) await vongQuayQlApi.suaQua(f.id, body); else await vongQuayQlApi.themQua(body)
    notify('Đã lưu quà', 'success'); fQua.value = null; await taiCt()
  } catch (e) { notify(e?.response?.data?.message || 'Không lưu được quà', 'warning') }
}
onMounted(() => { taiCt(); taiLuot() })
</script>

<template>
  <AppShell>
    <div class="d-flex align-items-center justify-content-between mb-3 flex-wrap gap-2">
      <div>
        <h5 class="fw-bold mb-0"><i class="bi bi-gift text-danger"></i> Vòng quay may mắn</h5>
        <div v-if="ct" class="small text-muted">{{ ct.ten }} · {{ ngay(ct.tuNgay) }} – {{ ngay(ct.denNgay) }} · mỗi {{ vnd(ct.nguong) }} = 1 lượt ·
          <span :class="ct.dangDienRa ? 'text-success' : 'text-danger'">{{ ct.dangDienRa ? 'Đang diễn ra' : (ct.trangThai ? 'Ngoài thời gian' : 'Tạm dừng') }}</span></div>
      </div>
    </div>
    <ul class="nav nav-tabs mb-3">
      <li class="nav-item"><button class="nav-link fw-semibold" :class="{ active: tab === 'luot' }" data-testid="vq-tab-luot" @click="tab = 'luot'"><i class="bi bi-list-check"></i> Lượt quay &amp; trao quà</button></li>
      <li class="nav-item"><button class="nav-link fw-semibold" :class="{ active: tab === 'cau-hinh' }" data-testid="vq-tab-cau-hinh" @click="tab = 'cau-hinh'"><i class="bi bi-sliders"></i> Chương trình &amp; quà</button></li>
    </ul>

    <!-- ===== lượt quay ===== -->
    <template v-if="tab === 'luot'">
      <div class="row g-3 mb-3">
        <div class="col-6 col-lg-3"><div class="card h-100"><div class="card-body py-2"><div class="small text-muted">Lượt đã quay</div><div class="vq-so">{{ tongKet.soLuot || 0 }}</div>
          <div class="small"><span class="text-muted">Thu hồi {{ tongKet.thuHoi || 0 }}</span> · <span :class="tongKet.canXuLy ? 'text-danger fw-semibold' : 'text-muted'" data-testid="vq-can-xu-ly">cần xử lý {{ tongKet.canXuLy || 0 }}</span></div></div></div></div>
        <div class="col-6 col-lg-3"><div class="card h-100"><div class="card-body py-2"><div class="small text-muted">Khách tham gia</div><div class="vq-so">{{ tongKet.soKhach || 0 }}</div></div></div></div>
        <div class="col-6 col-lg-3"><div class="card h-100"><div class="card-body py-2"><div class="small text-muted">Quà hiện vật chờ trao / gửi</div><div class="vq-so text-warning">{{ tongKet.choTrao || 0 }}</div></div></div></div>
        <div class="col-6 col-lg-3"><div class="card h-100"><div class="card-body py-2"><div class="small text-muted">Yêu cầu gửi ship</div><div class="vq-so text-danger">{{ tongKet.choGuiShip || 0 }}</div></div></div></div>
      </div>
      <div class="card mb-3"><div class="card-body d-flex flex-wrap gap-2 align-items-end">
        <div class="fw-semibold me-2"><i class="bi bi-hand-thumbs-up"></i> Trao quà tại quầy</div>
        <input v-model="trao.maNhan" class="form-control form-control-sm" style="max-width:180px" placeholder="Mã nhận quà QUA-…" data-testid="vq-trao-ma">
        <input v-model="trao.soDienThoai" class="form-control form-control-sm" style="max-width:180px" placeholder="SĐT khách" data-testid="vq-trao-sdt">
        <button class="btn btn-sm btn-danger" data-testid="vq-trao" @click="traoQua">Trao quà</button>
        <span class="small text-muted">Mã + SĐT phải đúng người trúng.</span>
      </div></div>
      <div class="card">
        <div class="card-body d-flex flex-wrap gap-2 pb-0">
          <input v-model="loc.q" class="form-control form-control-sm" style="max-width:260px" placeholder="Tìm SĐT, tên, mã nhận quà, mã voucher" data-testid="vq-tim">
          <select v-model="loc.loai" class="form-select form-select-sm w-auto"><option value="">Mọi loại quà</option><option v-for="(t, k) in LOAI_QUA" :key="k" :value="k">{{ t }}</option></select>
          <select v-model="loc.trangThaiNhan" class="form-select form-select-sm w-auto" data-testid="vq-loc-tt"><option value="">Mọi trạng thái nhận</option><option v-for="(t, k) in TRANG_THAI_NHAN" :key="k" :value="Number(k)">{{ t }}</option></select>
        </div>
        <div class="table-responsive"><table class="table table-sm align-middle mb-0 mt-2" data-testid="vq-bang">
          <thead class="table-light"><tr class="small"><th>Thời gian</th><th>Khách</th><th>Quà</th><th>Mã</th><th>Kênh</th><th>Nhận quà</th><th></th></tr></thead>
          <tbody>
            <tr v-for="l in dong" :key="l.id" class="small" :class="{ 'vq-thu-hoi': l.daThuHoi, 'table-danger': l.canXuLy && !l.daThuHoi }" :data-testid="'vq-luot-' + l.id">
              <td class="text-nowrap">{{ gio(l.ngayTao) }}</td>
              <td>{{ l.tenKhach }}<div class="text-muted">{{ l.soDienThoai }}</div></td>
              <td class="fw-semibold">{{ l.tenQua }}
                <div v-if="l.daThuHoi"><span class="badge text-bg-secondary">Đã thu hồi</span></div>
                <div v-else-if="l.canXuLy"><span class="badge text-bg-danger">Cần xử lý</span></div>
                <div v-if="l.ghiChuThuHoi" class="text-muted fw-normal">{{ l.ghiChuThuHoi }}</div></td>
              <td class="font-monospace">{{ l.maNhan || l.maPhieu || '—' }}<div v-if="l.maPhieu" class="text-muted" style="font-family:inherit">{{ l.phieuDaDung ? 'đã dùng' : 'chưa dùng' }}</div></td>
              <td>{{ l.kenh === 'QUAY' ? 'Tại quầy' + (l.nguoiQuay ? ' · ' + l.nguoiQuay : '') : 'Web' }}</td>
              <td>
                <span class="badge" :class="'text-bg-' + mauTt(l)">{{ l.loai === 'HIEN_VAT' ? TRANG_THAI_NHAN[l.trangThaiNhan] : (l.loai === 'KHONG_TRUNG' ? 'Không trúng' : 'Vào ví voucher') }}</span>
                <div v-if="l.maHoaDonKem" class="text-success">Kèm đơn {{ l.maHoaDonKem }}</div>
                <div v-if="l.trangThaiNhan === 3 || (l.trangThaiNhan === 4 && l.diaChi)" class="text-muted">{{ l.tenNguoiNhan }} · {{ l.sdtNguoiNhan }}<br>{{ l.diaChi }}<br>Phí ship {{ vnd(l.phiShip) }}</div>
                <div v-if="l.maVanDon" class="text-muted">Vận đơn {{ l.maVanDon }}</div>
                <div v-if="l.nguoiTrao" class="text-muted">{{ l.nguoiTrao }} · {{ gio(l.ngayTrao) }}</div>
              </td>
              <td class="text-end text-nowrap">
                <button v-if="!l.daThuHoi && l.loai === 'HIEN_VAT' && (l.trangThaiNhan === 3 || (l.trangThaiNhan === 2 && l.maHoaDonKem))" class="btn btn-sm btn-outline-primary" data-testid="vq-da-gui" @click="daGui(l)">Đã gửi</button>
                <button v-if="!l.daThuHoi && l.loai === 'HIEN_VAT' && l.trangThaiNhan === 4" class="btn btn-sm btn-outline-success" @click="daNhan(l)">Đã nhận</button>
              </td>
            </tr>
            <tr v-if="!dsLuot.length"><td colspan="7" class="text-center text-muted py-4">Chưa có lượt quay</td></tr>
          </tbody>
        </table></div>
        <div class="p-2"><PhanTrang :trang="trang" :so-muc="dsLuot.length" :moi-trang="15" don-vi="lượt" @doi="trang = $event" /></div>
      </div>
    </template>

    <!-- ===== chương trình & quà ===== -->
    <div v-else-if="ct" class="row g-3">
      <div class="col-lg-5">
        <div class="card mb-3"><div class="card-body">
          <h6 class="fw-bold">Chương trình</h6>
          <label class="form-label small mb-1">Tên</label><input v-model="ct.ten" class="form-control form-control-sm mb-2">
          <label class="form-label small mb-1">Mô tả (hiện ở bong bóng sự kiện)</label><textarea v-model="ct.moTa" class="form-control form-control-sm mb-2" rows="2"></textarea>
          <div class="row g-2 mb-2">
            <div class="col"><label class="form-label small mb-1">Từ ngày</label><input v-model="ct.tuNgay" type="date" class="form-control form-control-sm"></div>
            <div class="col"><label class="form-label small mb-1">Đến ngày</label><input v-model="ct.denNgay" type="date" class="form-control form-control-sm"></div>
          </div>
          <div class="row g-2 mb-2">
            <div class="col"><label class="form-label small mb-1">Mỗi lượt = mua (₫)</label><ONhapTien v-model="ct.nguong" class="form-control form-control-sm" data-testid="vq-nguong" /></div>
            <div class="col"><label class="form-label small mb-1">Hạn dùng / nhận quà</label><input v-model="ct.hanQua" type="date" class="form-control form-control-sm"></div>
          </div>
          <div class="form-check form-switch mb-2"><input id="vq-bat" v-model="ct.trangThai" class="form-check-input" type="checkbox"><label for="vq-bat" class="form-check-label small">Đang bật (tắt = dừng quay ngay)</label></div>
          <button class="btn btn-sm btn-primary" :disabled="dangLuuCt" data-testid="vq-luu-ct" @click="luuCt">Lưu chương trình</button>
        </div></div>
        <div class="card"><div class="card-body text-center">
          <div class="small text-muted mb-2">Xem trước vòng quay (các ô đang bật)</div>
          <VongQuaySvg :o="oXemThu" :khoa="true" :kich-thuoc="260" />
        </div></div>
      </div>
      <div class="col-lg-7"><div class="card"><div class="card-body">
        <div class="d-flex justify-content-between align-items-center mb-2">
          <h6 class="fw-bold mb-0">Ô quà <span class="small text-muted fw-normal">(xác suất các ô đang bật cộng lại phải đúng 100%)</span></h6>
          <button class="btn btn-sm btn-outline-primary" data-testid="vq-them-qua" @click="moQua(null)"><i class="bi bi-plus-lg"></i> Thêm quà</button>
        </div>
        <table class="table table-sm align-middle mb-0" data-testid="vq-bang-qua">
          <thead class="table-light"><tr class="small"><th></th><th>Quà</th><th>Giá trị</th><th class="text-end">Xác suất</th><th class="text-end">Đã trúng / SL</th><th></th></tr></thead>
          <tbody>
            <tr v-for="(q, i) in dsQua" :key="q.id" class="small" :class="{ 'text-muted': !q.trangThai }">
              <td><span class="vq-mau" :style="{ background: mauO(q, i) }"></span></td>
              <td><div class="fw-semibold">{{ q.ten }}</div><div class="text-muted">{{ LOAI_QUA[q.loai] }}{{ q.trangThai ? '' : ' · tắt' }}</div></td>
              <td>{{ giaTriQua(q) }}<div v-if="q.donToiThieu" class="text-muted">đơn từ {{ vnd(q.donToiThieu) }}</div></td>
              <td class="text-end">
                <div class="input-group input-group-sm vq-pt ms-auto"><input v-model="tiLeNhap[q.id]" class="form-control text-end" inputmode="decimal"
                  :class="{ 'is-invalid': phanVanTuPhanTram(tiLeNhap[q.id]) == null }" :data-testid="'vq-pt-' + q.id"><span class="input-group-text">%</span></div>
              </td>
              <td class="text-end">{{ q.daTrung }} / {{ q.soLuong ?? '∞' }}</td>
              <td class="text-end"><button class="btn btn-sm btn-outline-secondary" @click="moQua(q)"><i class="bi bi-pencil"></i></button></td>
            </tr>
          </tbody>
        </table>
        <div class="d-flex align-items-center gap-2 flex-wrap mt-2" data-testid="vq-tong-pt">
          <span class="fw-semibold">Tổng (ô đang bật):</span>
          <span class="badge fs-6" :class="tongPhanVan === 10000 ? 'text-bg-success' : 'text-bg-danger'">{{ hienPhanTram(tongPhanVan / 100) }}%</span>
          <span v-if="tongPhanVan !== 10000" class="small text-danger">{{ tongPhanVan < 10000 ? 'còn thiếu' : 'thừa' }} {{ hienPhanTram(Math.abs(10000 - tongPhanVan) / 100) }}%</span>
          <button class="btn btn-sm btn-primary ms-auto" :disabled="!daDoiTiLe || tongPhanVan !== 10000 || tiLeLoi || dangLuuTiLe" data-testid="vq-luu-pt" @click="luuTiLe">Lưu xác suất</button>
          <button v-if="daDoiTiLe" class="btn btn-sm btn-outline-secondary" @click="datLaiTiLe">Hoàn tác</button>
        </div>
        <div class="small text-muted mt-2">Nhập % cho từng ô (được dùng số lẻ, vd 0,5). Ô đang tắt không tính vào tổng. Ô hết số lượng thì không ra nữa — xác suất của nó chia đều theo tỉ lệ cho các ô còn quà.</div>
      </div></div></div>
    </div>

    <AppModal :open="!!fQua" :title="fQua?.id ? 'Sửa quà' : 'Thêm quà'" @update:open="v => { if (!v) fQua = null }">
      <div v-if="fQua" class="row g-2" data-testid="vq-form-qua">
        <div class="col-8"><label class="form-label small mb-1">Tên quà</label><input v-model="fQua.ten" class="form-control form-control-sm" maxlength="100"></div>
        <div class="col-4"><label class="form-label small mb-1">Màu ô</label><input v-model="fQua.mau" type="color" class="form-control form-control-sm form-control-color w-100"></div>
        <div class="col-6"><label class="form-label small mb-1">Loại</label>
          <select v-model="fQua.loai" class="form-select form-select-sm"><option v-for="(t, k) in LOAI_QUA" :key="k" :value="k">{{ t }}</option></select></div>
        <div class="col-6"><label class="form-label small mb-1">Số lượng</label><input v-model="fQua.soLuong" type="number" min="0" class="form-control form-control-sm" placeholder="∞"></div>
        <template v-if="fQua.loai.startsWith('VOUCHER')">
          <div class="col-4"><label class="form-label small mb-1">{{ fQua.loai === 'VOUCHER_TIEN' ? 'Giảm (₫)' : 'Giảm (%)' }}</label><input v-model="fQua.giaTri" type="number" min="0" class="form-control form-control-sm"></div>
          <div v-if="fQua.loai === 'VOUCHER_PHAN_TRAM'" class="col-4"><label class="form-label small mb-1">Giảm tối đa (₫)</label><input v-model="fQua.giamToiDa" type="number" min="0" class="form-control form-control-sm"></div>
          <div class="col-4"><label class="form-label small mb-1">Đơn tối thiểu (₫)</label><input v-model="fQua.donToiThieu" type="number" min="0" class="form-control form-control-sm"></div>
        </template>
        <div class="col-6"><label class="form-label small mb-1">Thứ tự trên vòng</label><input v-model.number="fQua.thuTu" type="number" class="form-control form-control-sm"></div>
        <div class="col-6 d-flex align-items-end"><div class="form-check form-switch"><input id="vq-q-bat" v-model="fQua.trangThai" class="form-check-input" type="checkbox"><label for="vq-q-bat" class="form-check-label small">Hiện trên vòng quay</label></div></div>
        <div class="col-12 small text-muted">Xác suất trúng đặt ở cột % trong bảng ô quà{{ fQua.id ? '' : ' — quà mới bắt đầu 0%, nhớ chỉnh lại để tổng đúng 100%' }}.</div>
      </div>
      <template #footer>
        <button class="btn btn-secondary btn-sm" @click="fQua = null">Hủy</button>
        <button class="btn btn-primary btn-sm" data-testid="vq-luu-qua" @click="luuQua">Lưu</button>
      </template>
    </AppModal>
  </AppShell>
</template>

<style scoped>
.vq-so { font-size:24px; font-weight:800; }
.vq-mau { display:inline-block; width:16px; height:16px; border-radius:4px; }
.vq-pt { width:110px; }
.vq-thu-hoi td { opacity:.55; text-decoration:line-through; }
.vq-thu-hoi td .badge { text-decoration:none; }
</style>
