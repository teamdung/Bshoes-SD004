<script setup>
// #253: Ca bán hàng toàn cửa hàng — Quản lý + Admin. Toàn cửa hàng chỉ 1 ca mở; nhân viên (kiêm thu ngân) chỉ bán khi có ca mở.
// Mở ca (tiền mặt đầu ca) · phiếu thu / chi có loại (tiền mặt / chuyển khoản, hủy được khi ca còn mở) · chốt ca (đếm tiền,
// đối chiếu: tiền mặt phải có = đầu ca + tiền mặt bán hàng + thu − chi tiền mặt; lệch bắt buộc lý do) · lịch sử ca + chi tiết.
import { ref, computed, watch, onMounted } from 'vue'
import AppShell from '../../components/layout/AppShell.vue'
import AppModal from '../../components/ui/AppModal.vue'
import ONhapTien from '../../components/ui/ONhapTien.vue'
import { useToast } from '../../composables/useToast'
import { caBanHangApi } from '../../api/caLam'
import { vnd } from '../../utils/format'
import { stamp } from '../../utils/csv'
import { isoNgay, thangCua, gioVN, loiPhieu, nhanCaBanHang, csvCaBanHang, MENH_GIA, tongMenhGia } from '../../utils/caLam'
import { taiExcel } from '../../utils/xlsx'

const { notify } = useToast()
const ngayGio = (iso) => (iso ? new Date(iso).toLocaleString('vi-VN', { hour: '2-digit', minute: '2-digit', day: '2-digit', month: '2-digit', year: 'numeric', hour12: false, timeZone: 'Asia/Ho_Chi_Minh' }) : '')
const HINH_THUC = { TIEN_MAT: 'Tiền mặt', CHUYEN_KHOAN: 'Chuyển khoản' }

// ---- ca đang mở
const ca = ref(null)
const phieu = ref([])
const daTai = ref(false)
async function taiDangMo() {
  try { const r = await caBanHangApi.dangMo(); ca.value = r.ca; phieu.value = r.phieu || [] }
  catch (e) { notify(e?.response?.data?.message || 'Không tải được ca bán hàng', 'warning') } finally { daTai.value = true }
}
const loai = ref([])
async function taiLoai() { try { loai.value = await caBanHangApi.dsLoai() } catch { loai.value = [] } }

const fMo = ref({ tienDauCa: '', ghiChu: '' })
const dangMo = ref(false)
async function moCa() {
  if (fMo.value.tienDauCa === '' || fMo.value.tienDauCa == null) { notify('Nhập tiền mặt đầu ca (0 nếu két trống)', 'warning'); return }
  dangMo.value = true
  try {
    const c = await caBanHangApi.moCa(Number(fMo.value.tienDauCa) || 0, fMo.value.ghiChu.trim() || null)
    notify(`Đã mở ca bán hàng ${c.maCa} — nhân viên bắt đầu bán được`, 'success')
    fMo.value = { tienDauCa: '', ghiChu: '' }
    await Promise.all([taiDangMo(), taiLichSu()])
  } catch (e) { notify(e?.response?.data?.message || 'Không mở được ca', 'warning'); await taiDangMo() } finally { dangMo.value = false }
}

// ---- phiếu thu chi
const lap = ref(null)   // { loai: 'THU'|'CHI', idLoai, soTien, hinhThuc, ghiChu }
const dangLap = ref(false)
const loaiTheo = (lo) => loai.value.filter(l => l.loai === lo && l.trangThai)
function batLap(lo) {
  const ds = loaiTheo(lo)
  lap.value = { loai: lo, idLoai: ds[0]?.id ?? null, soTien: '', hinhThuc: 'TIEN_MAT', ghiChu: '' }
}
async function luuPhieu() {
  const f = lap.value
  const loi = loiPhieu(f)
  if (loi) { notify(loi, 'warning'); return }
  dangLap.value = true
  try {
    const p = await caBanHangApi.lapPhieu({ idLoai: f.idLoai, soTien: Number(f.soTien), hinhThuc: f.hinhThuc, ghiChu: f.ghiChu.trim() || null })
    notify(`Đã lập ${p.loai === 'THU' ? 'phiếu thu' : 'phiếu chi'} ${p.maPhieu}`, 'success')
    lap.value = null
    await taiDangMo()
  } catch (e) { notify(e?.response?.data?.message || 'Không lập được phiếu', 'warning') } finally { dangLap.value = false }
}
const huy = ref(null)   // { p, lyDo }
async function luuHuy() {
  if (!huy.value.lyDo.trim()) { notify('Nhập lý do hủy phiếu', 'warning'); return }
  try {
    await caBanHangApi.huyPhieu(huy.value.p.id, huy.value.lyDo.trim())
    notify(`Đã hủy phiếu ${huy.value.p.maPhieu}`, 'success')
    huy.value = null
    await taiDangMo()
  } catch (e) { notify(e?.response?.data?.message || 'Không hủy được phiếu', 'warning') }
}

// ---- chốt ca
const moChot = ref(false)
const fChot = ref({ tienMatThucTe: '', lyDo: '', demMenhGia: false, dem: {} })
const dangChot = ref(false)
const thucTe = computed(() => (fChot.value.demMenhGia ? tongMenhGia(fChot.value.dem) : Number(fChot.value.tienMatThucTe)))
const coThucTe = computed(() => fChot.value.demMenhGia || (fChot.value.tienMatThucTe !== '' && fChot.value.tienMatThucTe != null))
const lech = computed(() => (coThucTe.value && ca.value ? thucTe.value - Number(ca.value.tienMatDuKien) : 0))
async function batChot() {
  await taiDangMo()
  if (!ca.value) return
  fChot.value = { tienMatThucTe: '', lyDo: '', demMenhGia: false, dem: {} }
  moChot.value = true
}
async function chotCa() {
  if (!coThucTe.value) { notify('Nhập tiền mặt thực tế đếm được trong két', 'warning'); return }
  if (lech.value !== 0 && !fChot.value.lyDo.trim()) { notify('Tiền mặt lệch — nhập lý do chênh lệch', 'warning'); return }
  if (!confirm(`Chốt ca ${ca.value.maCa}? Sau khi chốt nhân viên không bán được cho tới khi mở ca mới.`)) return
  dangChot.value = true
  try {
    const c = await caBanHangApi.chotCa(thucTe.value, fChot.value.lyDo.trim() || null)
    notify(Number(c.chenhLech) === 0 ? `Đã chốt ca ${c.maCa} — tiền khớp` : `Đã chốt ca ${c.maCa} — lệch ${vnd(Math.abs(Number(c.chenhLech)))}`,
      Number(c.chenhLech) === 0 ? 'success' : 'warning')
    moChot.value = false
    await Promise.all([taiDangMo(), taiLichSu()])
  } catch (e) { notify(e?.response?.data?.message || 'Không chốt được ca', 'warning') } finally { dangChot.value = false }
}

// ---- loại thu chi
const moLoai = ref(false)
const fLoai = ref({ id: null, ten: '', loai: 'CHI', trangThai: true })
async function luuLoai() {
  if (!fLoai.value.ten.trim()) { notify('Nhập tên loại', 'warning'); return }
  try {
    const body = { ten: fLoai.value.ten.trim(), loai: fLoai.value.loai, trangThai: fLoai.value.trangThai }
    if (fLoai.value.id) await caBanHangApi.suaLoai(fLoai.value.id, body)
    else await caBanHangApi.themLoai(body)
    notify('Đã lưu loại thu chi', 'success')
    fLoai.value = { id: null, ten: '', loai: 'CHI', trangThai: true }
    await taiLoai()
  } catch (e) { notify(e?.response?.data?.message || 'Không lưu được loại', 'warning') }
}
async function doiTrangThaiLoai(l) {
  try { await caBanHangApi.suaLoai(l.id, { ten: l.ten, loai: l.loai, trangThai: !l.trangThai }); await taiLoai() }
  catch (e) { notify(e?.response?.data?.message || 'Không đổi được', 'warning') }
}

// ---- lịch sử
const thang = thangCua(isoNgay(new Date()))
const loc = ref({ tuNgay: thang[0], denNgay: thang[thang.length - 1] })
const lichSu = ref({ ds: [], tong: null })
async function taiLichSu() {
  if (!loc.value.tuNgay || !loc.value.denNgay) return
  try { lichSu.value = await caBanHangApi.ds({ tuNgay: loc.value.tuNgay, denNgay: loc.value.denNgay }) }
  catch (e) { notify(e?.response?.data?.message || 'Không tải được lịch sử ca', 'warning') }
}
watch(() => [loc.value.tuNgay, loc.value.denNgay], taiLichSu)
const ct = ref(null)
async function xemChiTiet(c) {
  try { ct.value = await caBanHangApi.chiTiet(c.id) } catch (e) { notify(e?.response?.data?.message || 'Không tải được chi tiết', 'warning') }
}
function xuat() {
  if (!lichSu.value.ds.length) { notify('Không có ca để xuất', 'warning'); return }
  taiExcel(`ca-ban-hang-${stamp()}.xlsx`, csvCaBanHang(lichSu.value.ds), 'Ca bán hàng')
}

onMounted(() => { taiDangMo(); taiLoai(); taiLichSu() })
const mauCa = (c) => (c.trangThai === 0 ? 'success' : Number(c.chenhLech || 0) !== 0 ? 'warning' : 'secondary')
</script>

<template>
  <AppShell>
    <div class="cb-head">
      <h5 class="cb-title"><i class="bi bi-cash-stack"></i> Ca bán hàng</h5>
      <div class="d-flex gap-2">
        <button class="btn btn-sm btn-outline-secondary" data-testid="cb-loai" @click="moLoai = true"><i class="bi bi-tags"></i> Loại thu chi</button>
        <button class="btn btn-sm btn-outline-primary" @click="xuat"><i class="bi bi-file-earmark-spreadsheet"></i> Xuất Excel</button>
      </div>
    </div>

    <!-- ca đang mở -->
    <div v-if="daTai && !ca" class="card cb-card cb-dong mb-3" data-testid="cb-chua-mo"><div class="card-body">
      <div class="d-flex align-items-center gap-2 mb-2"><i class="bi bi-shop-window fs-4"></i>
        <div><div class="fw-bold">Chưa có ca bán hàng nào đang mở</div><div class="small">Nhân viên chưa bán hàng tại quầy được cho tới khi mở ca.</div></div></div>
      <div class="row g-2 align-items-end" data-enter-form>
        <div class="col-md-4"><label class="form-label small mb-1">Tiền mặt đầu ca trong két (₫)</label>
          <ONhapTien v-model="fMo.tienDauCa" class="form-control form-control-sm" placeholder="VD: 500.000" data-testid="cb-tien-dau-ca" /></div>
        <div class="col-md-5"><label class="form-label small mb-1">Ghi chú</label><input v-model="fMo.ghiChu" class="form-control form-control-sm" maxlength="255" placeholder="VD: ca sáng"></div>
        <div class="col-md-3"><button class="btn btn-primary btn-sm w-100" :disabled="dangMo" data-testid="cb-mo-ca" @click="moCa">
          <i class="bi bi-play-fill"></i> {{ dangMo ? 'Đang mở…' : 'Mở ca bán hàng' }}</button></div>
      </div>
    </div></div>

    <div v-if="ca" class="card cb-card mb-3" data-testid="cb-dang-mo">
      <div class="card-header cb-mo d-flex flex-wrap align-items-center gap-2">
        <i class="bi bi-shop fs-5"></i>
        <div class="me-auto"><div class="fw-bold">Ca {{ ca.maCa }} đang mở</div>
          <div class="small">Mở lúc {{ ngayGio(ca.gioMo) }} · {{ ca.tenNvMo }}<span v-if="ca.ghiChuMo"> · {{ ca.ghiChuMo }}</span></div></div>
        <button class="btn btn-sm btn-success" data-testid="cb-lap-thu" @click="batLap('THU')"><i class="bi bi-plus-circle"></i> Phiếu thu</button>
        <button class="btn btn-sm btn-warning" data-testid="cb-lap-chi" @click="batLap('CHI')"><i class="bi bi-dash-circle"></i> Phiếu chi</button>
        <button class="btn btn-sm btn-dark" data-testid="cb-chot-ca" @click="batChot"><i class="bi bi-lock"></i> Chốt ca</button>
      </div>
      <div class="card-body">
        <div class="cb-so">
          <div><span>Tiền đầu ca</span><b>{{ vnd(ca.tienDauCa) }}</b></div>
          <div><span>Số đơn</span><b>{{ ca.soDon }}</b></div>
          <div><span>Doanh thu</span><b>{{ vnd(ca.doanhThu) }}</b></div>
          <div><span>Tiền mặt bán hàng</span><b>{{ vnd(ca.tienMat) }}</b></div>
          <div><span>Chuyển khoản / QR</span><b>{{ vnd(ca.chuyenKhoan) }}</b></div>
          <div><span>Tổng thu</span><b class="text-success">+{{ vnd(ca.tongThu) }}</b></div>
          <div><span>Tổng chi</span><b class="text-danger">−{{ vnd(ca.tongChi) }}</b></div>
          <div class="cb-du-kien"><span>Tiền mặt phải có trong két</span><b data-testid="cb-du-kien">{{ vnd(ca.tienMatDuKien) }}</b></div>
        </div>
        <div v-if="ca.soHoaDonCho" class="alert alert-warning small py-1 px-2 mt-2 mb-0">Còn {{ ca.soHoaDonCho }} hóa đơn chờ ở quầy chưa thanh toán.</div>
      </div>
      <div class="table-responsive">
        <table class="table table-sm align-middle mb-0" data-testid="cb-phieu">
          <thead class="table-light"><tr><th>Mã phiếu</th><th>Loại</th><th class="text-end">Số tiền</th><th>Hình thức</th><th>Ghi chú</th><th>Người lập</th><th>Giờ</th><th></th></tr></thead>
          <tbody>
            <tr v-for="p in phieu" :key="p.id" :class="{ 'cb-huy': p.daHuy }" :data-testid="'cb-p-' + p.maPhieu">
              <td class="fw-semibold">{{ p.maPhieu }}</td>
              <td><span class="badge" :class="p.loai === 'THU' ? 'text-bg-success' : 'text-bg-warning'">{{ p.loai === 'THU' ? 'Thu' : 'Chi' }}</span> {{ p.tenLoai }}</td>
              <td class="text-end" :class="p.loai === 'THU' ? 'text-success' : 'text-danger'">{{ p.loai === 'THU' ? '+' : '−' }}{{ vnd(p.soTien) }}</td>
              <td>{{ HINH_THUC[p.hinhThuc] }}</td><td class="small">{{ p.ghiChu }}</td><td class="small">{{ p.tenNvLap }}</td><td class="small">{{ gioVN(p.thoiGian) }}</td>
              <td class="text-end">
                <span v-if="p.daHuy" class="small text-muted" :title="p.lyDoHuy">Đã hủy · {{ p.lyDoHuy }}</span>
                <button v-else class="btn btn-sm btn-outline-danger" :data-testid="'cb-huy-' + p.maPhieu" @click="huy = { p, lyDo: '' }">Hủy</button>
              </td>
            </tr>
            <tr v-if="!phieu.length"><td colspan="8" class="text-center text-muted small py-3">Chưa có phiếu thu / chi trong ca này</td></tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- lịch sử -->
    <div class="card cb-card">
      <div class="card-body pb-2">
        <div class="row g-2 align-items-end">
          <div class="col-md-6 fw-bold">Lịch sử ca bán hàng</div>
          <div class="col-md-3"><label class="form-label small mb-1">Từ ngày</label><input v-model="loc.tuNgay" type="date" class="form-control form-control-sm"></div>
          <div class="col-md-3"><label class="form-label small mb-1">Đến ngày</label><input v-model="loc.denNgay" type="date" class="form-control form-control-sm"></div>
        </div>
      </div>
      <div class="table-responsive">
        <table class="table align-middle mb-0 cb-table" data-testid="cb-lich-su">
          <thead><tr><th>Mã ca</th><th>Mở</th><th>Chốt</th><th class="text-center">Đơn</th><th class="text-end">Doanh thu</th><th class="text-end">Thu</th>
            <th class="text-end">Chi</th><th class="text-end">Tiền mặt phải có</th><th class="text-end">Thực tế</th><th class="text-end">Chênh lệch</th><th>Trạng thái</th></tr></thead>
          <tbody>
            <tr v-for="c in lichSu.ds" :key="c.id" class="cb-dong-ls" :data-testid="'cb-ls-' + c.maCa" @click="xemChiTiet(c)">
              <td class="fw-semibold">{{ c.maCa }}</td>
              <td class="small">{{ ngayGio(c.gioMo) }}<div class="text-muted">{{ c.tenNvMo }}</div></td>
              <td class="small">{{ ngayGio(c.gioChot) }}<div class="text-muted">{{ c.tenNvChot }}</div></td>
              <td class="text-center">{{ c.soDon }}</td><td class="text-end">{{ vnd(c.doanhThu) }}</td>
              <td class="text-end text-success">{{ vnd(c.tongThu) }}</td><td class="text-end text-danger">{{ vnd(c.tongChi) }}</td>
              <td class="text-end">{{ vnd(c.tienMatDuKien) }}</td><td class="text-end">{{ c.tienMatThucTe == null ? '' : vnd(c.tienMatThucTe) }}</td>
              <td class="text-end" :class="{ 'text-danger fw-semibold': Number(c.chenhLech || 0) !== 0 }">{{ c.chenhLech == null ? '' : vnd(c.chenhLech) }}</td>
              <td><span class="badge" :class="'text-bg-' + mauCa(c)">{{ nhanCaBanHang(c) }}</span></td>
            </tr>
            <tr v-if="lichSu.tong && lichSu.ds.length" class="cb-tong">
              <td colspan="3">Tổng {{ lichSu.tong.soCa }} ca</td><td class="text-center">{{ lichSu.tong.soDon }}</td><td class="text-end">{{ vnd(lichSu.tong.doanhThu) }}</td>
              <td class="text-end">{{ vnd(lichSu.tong.tongThu) }}</td><td class="text-end">{{ vnd(lichSu.tong.tongChi) }}</td><td colspan="2"></td>
              <td class="text-end">{{ vnd(lichSu.tong.chenhLech) }}</td><td></td>
            </tr>
            <tr v-if="!lichSu.ds.length"><td colspan="11" class="text-center text-muted py-4">Chưa có ca bán hàng trong khoảng thời gian này</td></tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- lập phiếu -->
    <AppModal :open="!!lap" :title="lap?.loai === 'THU' ? 'Lập phiếu thu' : 'Lập phiếu chi'" @update:open="v => { if (!v) lap = null }">
      <div v-if="lap" data-testid="cb-modal-phieu">
        <label class="form-label small mb-1">Loại {{ lap.loai === 'THU' ? 'thu' : 'chi' }}</label>
        <select v-model="lap.idLoai" class="form-select form-select-sm mb-2" data-testid="cb-p-loai">
          <option v-for="l in loaiTheo(lap.loai)" :key="l.id" :value="l.id">{{ l.ten }}</option>
        </select>
        <label class="form-label small mb-1">Số tiền (₫)</label>
        <ONhapTien v-model="lap.soTien" class="form-control form-control-sm mb-2" placeholder="VD: 150.000" data-testid="cb-p-so-tien" />
        <label class="form-label small mb-1 d-block">Hình thức</label>
        <div class="btn-group btn-group-sm mb-2">
          <button class="btn" :class="lap.hinhThuc === 'TIEN_MAT' ? 'btn-primary' : 'btn-outline-primary'" @click="lap.hinhThuc = 'TIEN_MAT'">Tiền mặt</button>
          <button class="btn" :class="lap.hinhThuc === 'CHUYEN_KHOAN' ? 'btn-primary' : 'btn-outline-primary'" @click="lap.hinhThuc = 'CHUYEN_KHOAN'">Chuyển khoản</button>
        </div>
        <label class="form-label small mb-1 d-block">Ghi chú</label>
        <input v-model="lap.ghiChu" class="form-control form-control-sm" maxlength="255" placeholder="VD: mua túi đựng giày" data-testid="cb-p-ghi-chu">
        <div class="small text-muted mt-2">Phiếu tiền mặt được tính vào tiền mặt phải có khi chốt ca.</div>
      </div>
      <template #footer>
        <button class="btn btn-secondary btn-sm" @click="lap = null">Hủy</button>
        <button class="btn btn-primary btn-sm" :disabled="dangLap" data-testid="cb-p-luu" @click="luuPhieu">{{ dangLap ? 'Đang lưu…' : 'Lập phiếu' }}</button>
      </template>
    </AppModal>

    <!-- hủy phiếu -->
    <AppModal :open="!!huy" :title="huy ? `Hủy phiếu ${huy.p.maPhieu}` : ''" @update:open="v => { if (!v) huy = null }">
      <div v-if="huy">
        <label class="form-label small mb-1">Lý do hủy (bắt buộc)</label>
        <input v-model="huy.lyDo" class="form-control form-control-sm" maxlength="255" placeholder="VD: lập nhầm số tiền" data-testid="cb-ly-do-huy">
      </div>
      <template #footer>
        <button class="btn btn-secondary btn-sm" @click="huy = null">Đóng</button>
        <button class="btn btn-danger btn-sm" data-testid="cb-xac-nhan-huy" @click="luuHuy">Hủy phiếu</button>
      </template>
    </AppModal>

    <!-- chốt ca -->
    <AppModal :open="moChot" :title="ca ? `Chốt ca ${ca.maCa}` : 'Chốt ca'" size="lg" @update:open="v => (moChot = v)">
      <div v-if="ca" data-testid="cb-modal-chot">
        <div v-if="ca.soHoaDonCho" class="alert alert-warning small py-2">Còn {{ ca.soHoaDonCho }} hóa đơn chờ ở quầy — chúng không tính vào ca này cho tới khi thanh toán.</div>
        <div class="row g-3">
          <div class="col-md-6">
            <table class="table table-sm mb-0 cb-bang">
              <tbody>
                <tr><td>Tiền đầu ca</td><td class="text-end">{{ vnd(ca.tienDauCa) }}</td></tr>
                <tr><td>+ Tiền mặt bán hàng ({{ ca.soDon }} đơn)</td><td class="text-end">{{ vnd(ca.tienMat) }}</td></tr>
                <tr><td>+ Phiếu thu tiền mặt</td><td class="text-end">{{ vnd(ca.thuTienMat) }}</td></tr>
                <tr><td>− Phiếu chi tiền mặt</td><td class="text-end">{{ vnd(ca.chiTienMat) }}</td></tr>
                <tr class="fw-bold cb-du-kien-tr"><td>Tiền mặt phải có trong két</td><td class="text-end" data-testid="cb-chot-du-kien">{{ vnd(ca.tienMatDuKien) }}</td></tr>
                <tr class="text-muted"><td>Chuyển khoản / QR (không vào két)</td><td class="text-end">{{ vnd(ca.chuyenKhoan) }}</td></tr>
                <tr class="text-muted"><td>Doanh thu ca</td><td class="text-end">{{ vnd(ca.doanhThu) }}</td></tr>
              </tbody>
            </table>
          </div>
          <div class="col-md-6">
            <div class="d-flex align-items-center justify-content-between mb-1">
              <label class="form-label small mb-0">Tiền mặt thực tế đếm được (₫)</label>
              <div class="form-check form-switch small m-0">
                <input id="cb-menh-gia" v-model="fChot.demMenhGia" class="form-check-input" type="checkbox">
                <label for="cb-menh-gia" class="form-check-label">Đếm theo mệnh giá</label>
              </div>
            </div>
            <ONhapTien v-if="!fChot.demMenhGia" v-model="fChot.tienMatThucTe" class="form-control" placeholder="Số tiền trong két" data-testid="cb-tien-thuc-te" />
            <div v-else>
              <div v-for="m in MENH_GIA" :key="m" class="d-flex align-items-center gap-2 mb-1">
                <span class="cb-mg">{{ vnd(m) }}</span><span class="text-muted">×</span>
                <input v-model.number="fChot.dem[m]" type="number" min="0" class="form-control form-control-sm" style="width:80px">
                <span class="ms-auto small">{{ vnd(m * (Math.max(0, Math.floor(fChot.dem[m] || 0)))) }}</span>
              </div>
              <div class="fw-semibold text-end border-top pt-1">Tổng: {{ vnd(thucTe) }}</div>
            </div>
            <div v-if="coThucTe" class="cb-lech mt-2" :class="lech === 0 ? 'khop' : 'lech'" data-testid="cb-chenh-lech">
              <template v-if="lech === 0"><i class="bi bi-check-circle-fill"></i> Tiền mặt khớp sổ sách</template>
              <template v-else><i class="bi bi-exclamation-triangle-fill"></i> {{ lech > 0 ? 'Thừa' : 'Thiếu' }} {{ vnd(Math.abs(lech)) }}</template>
            </div>
            <template v-if="coThucTe && lech !== 0">
              <label class="form-label small mb-1 mt-2">Lý do chênh lệch (bắt buộc)</label>
              <input v-model="fChot.lyDo" class="form-control form-control-sm" maxlength="255" placeholder="VD: thối nhầm tiền cho khách" data-testid="cb-ly-do-lech">
            </template>
          </div>
        </div>
      </div>
      <template #footer>
        <button class="btn btn-secondary btn-sm" @click="moChot = false">Hủy</button>
        <button class="btn btn-dark btn-sm" :disabled="dangChot" data-testid="cb-xac-nhan-chot" @click="chotCa">{{ dangChot ? 'Đang chốt…' : 'Chốt ca' }}</button>
      </template>
    </AppModal>

    <!-- loại thu chi -->
    <AppModal :open="moLoai" title="Loại thu chi" size="lg" @update:open="v => (moLoai = v)">
      <div data-testid="cb-modal-loai">
        <div class="row g-2 align-items-end mb-3" data-enter-form>
          <div class="col-md-5"><label class="form-label small mb-1">Tên loại</label><input v-model="fLoai.ten" class="form-control form-control-sm" maxlength="100" data-testid="cb-loai-ten"></div>
          <div class="col-md-3"><label class="form-label small mb-1">Thu / chi</label>
            <select v-model="fLoai.loai" class="form-select form-select-sm"><option value="THU">Thu</option><option value="CHI">Chi</option></select></div>
          <div class="col-md-4 d-flex gap-2">
            <button class="btn btn-primary btn-sm flex-grow-1" data-testid="cb-loai-luu" @click="luuLoai">{{ fLoai.id ? 'Lưu sửa' : 'Thêm loại' }}</button>
            <button v-if="fLoai.id" class="btn btn-outline-secondary btn-sm" @click="fLoai = { id: null, ten: '', loai: 'CHI', trangThai: true }">Bỏ</button>
          </div>
        </div>
        <table class="table table-sm align-middle mb-0">
          <thead class="table-light"><tr><th>Tên loại</th><th>Thu / chi</th><th>Trạng thái</th><th></th></tr></thead>
          <tbody>
            <tr v-for="l in loai" :key="l.id">
              <td>{{ l.ten }}</td>
              <td><span class="badge" :class="l.loai === 'THU' ? 'text-bg-success' : 'text-bg-warning'">{{ l.loai === 'THU' ? 'Thu' : 'Chi' }}</span></td>
              <td><div class="form-check form-switch m-0"><input class="form-check-input" type="checkbox" :checked="l.trangThai" @change="doiTrangThaiLoai(l)"></div></td>
              <td class="text-end"><button class="btn btn-sm btn-link" @click="fLoai = { id: l.id, ten: l.ten, loai: l.loai, trangThai: l.trangThai }"><i class="bi bi-pencil"></i></button></td>
            </tr>
          </tbody>
        </table>
      </div>
      <template #footer><button class="btn btn-secondary btn-sm" @click="moLoai = false">Đóng</button></template>
    </AppModal>

    <!-- chi tiết ca -->
    <AppModal :open="!!ct" :title="ct ? `Chi tiết ca ${ct.ca.maCa}` : ''" size="lg" @update:open="v => { if (!v) ct = null }">
      <div v-if="ct" data-testid="cb-modal-chi-tiet">
        <div class="small mb-2">Mở {{ ngayGio(ct.ca.gioMo) }} ({{ ct.ca.tenNvMo }}) <template v-if="ct.ca.gioChot">· chốt {{ ngayGio(ct.ca.gioChot) }} ({{ ct.ca.tenNvChot }})</template></div>
        <div class="cb-so mb-3">
          <div><span>Doanh thu</span><b>{{ vnd(ct.ca.doanhThu) }}</b></div>
          <div><span>Tổng thu</span><b class="text-success">+{{ vnd(ct.ca.tongThu) }}</b></div>
          <div><span>Tổng chi</span><b class="text-danger">−{{ vnd(ct.ca.tongChi) }}</b></div>
          <div><span>Chênh lệch</span><b :class="{ 'text-danger': Number(ct.ca.chenhLech || 0) !== 0 }">{{ ct.ca.chenhLech == null ? '—' : vnd(ct.ca.chenhLech) }}</b></div>
        </div>
        <div v-if="ct.ca.lyDoLech" class="small text-danger mb-2">Lý do lệch: {{ ct.ca.lyDoLech }}</div>
        <div class="fw-semibold small mb-1">Hóa đơn ({{ ct.hoaDon.length }})</div>
        <table class="table table-sm mb-3">
          <tbody>
            <tr v-for="h in ct.hoaDon" :key="h.id"><td>{{ h.ma }}</td><td>{{ h.tenKhach }}</td><td class="small">{{ h.tenNhanVien }}</td><td class="text-end">{{ vnd(h.tongTien) }}</td></tr>
            <tr v-if="!ct.hoaDon.length"><td class="text-muted small">Không có hóa đơn</td></tr>
          </tbody>
        </table>
        <div class="fw-semibold small mb-1">Phiếu thu / chi ({{ ct.phieu.length }})</div>
        <table class="table table-sm mb-0">
          <tbody>
            <tr v-for="p in ct.phieu" :key="p.id" :class="{ 'cb-huy': p.daHuy }"><td>{{ p.maPhieu }}</td><td>{{ p.tenLoai }}</td><td>{{ HINH_THUC[p.hinhThuc] }}</td>
              <td class="text-end">{{ p.loai === 'THU' ? '+' : '−' }}{{ vnd(p.soTien) }}</td><td class="small text-muted">{{ p.daHuy ? 'Đã hủy' : p.ghiChu }}</td></tr>
            <tr v-if="!ct.phieu.length"><td class="text-muted small">Không có phiếu</td></tr>
          </tbody>
        </table>
      </div>
      <template #footer><button class="btn btn-secondary btn-sm" @click="ct = null">Đóng</button></template>
    </AppModal>
  </AppShell>
</template>

<style scoped>
.cb-head { display:flex; align-items:center; justify-content:space-between; margin-bottom:14px; flex-wrap:wrap; gap:8px; }
.cb-title { margin:0; font-weight:700; }
.cb-card { border-radius:10px; overflow:hidden; }
.cb-dong { background:#FEF3F2; border-color:#FDA29B; color:#B42318; }
.cb-mo { background:#ECFDF3; color:#05603A; border-bottom:1px solid #A6E9C1; }
.cb-so { display:grid; grid-template-columns:repeat(auto-fill, minmax(170px, 1fr)); gap:10px; }
.cb-so > div { background:#F8F9FB; border-radius:8px; padding:8px 10px; display:flex; flex-direction:column; }
.cb-so span { font-size:12px; color:#667085; }
.cb-so b { font-size:1.05rem; }
.cb-so .cb-du-kien { background:#EEF4FF; border:1px solid #C7D7F0; }
.cb-table thead th { background:var(--c-primary, #0D47A1); color:#fff; font-weight:600; white-space:nowrap; }
.cb-dong-ls { cursor:pointer; }
.cb-dong-ls:hover td { background:#F5F8FD; }
.cb-tong td { font-weight:700; background:#F8F9FB; border-top:2px solid #D0D5DD; }
.cb-huy td { text-decoration:line-through; color:#98A2B3 !important; }
.cb-huy td:last-child { text-decoration:none; }
.cb-bang td { padding:5px 4px; }
.cb-du-kien-tr td { border-top:2px solid #1F2933; }
.cb-mg { width:80px; text-align:right; font-variant-numeric:tabular-nums; }
.cb-lech { padding:8px 10px; border-radius:8px; font-weight:600; }
.cb-lech.khop { background:#ECFDF3; color:#05603A; }
.cb-lech.lech { background:#FEF3F2; color:#B42318; }
</style>
