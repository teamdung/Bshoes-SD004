<script setup>
// #221: quản lý Điểm thưởng (nhóm Khuyến Mãi) — 4 tab: Tổng quan · Thành viên · Lịch sử điểm · Điều chỉnh & cấu hình.
// Điều chỉnh điểm + sửa cấu hình chỉ Quản lý / Admin (server kiểm tra lại).
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppShell from '../components/layout/AppShell.vue'
import PageHeader from '../components/ui/PageHeader.vue'
import AppModal from '../components/ui/AppModal.vue'
import { diemThuongQlApi } from '../api/diemThuongQl'
import { useToast } from '../composables/useToast'
import { vnd } from '../utils/format'
import { tenLoaiDiem, LOAI_DIEM, MAU_HANG, soNgayConLai, phanTramDoi, csvThanhVien, loiCauHinhDiem } from '../utils/diemThuong'
import { taiExcel } from '../utils/xlsx'

const route = useRoute()
const router = useRouter()
const { notify } = useToast()
const laQuanLy = ref(false)   // server trả theo mã vai trò thật (ADMIN / MANAGER)

const TABS = [
  { ma: 'tong-quan', nhan: 'Tổng quan', icon: 'bi-speedometer2' },
  { ma: 'thanh-vien', nhan: 'Thành viên', icon: 'bi-people' },
  { ma: 'lich-su', nhan: 'Lịch sử điểm', icon: 'bi-clock-history' },
  { ma: 'cau-hinh', nhan: 'Điều chỉnh & cấu hình', icon: 'bi-sliders' },
]
const tab = ref(TABS.some(t => t.ma === route.query.tab) ? route.query.tab : 'tong-quan')
watch(tab, t => router.replace({ query: { ...route.query, tab: t } }))

const HANG = [{ ma: 'DONG', ten: 'Đồng' }, { ma: 'BAC', ten: 'Bạc' }, { ma: 'VANG', ten: 'Vàng' }]
const ngay = (iso) => (iso ? new Date(iso).toLocaleDateString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh' }) : '—')
const ngayGio = (iso) => (iso ? new Date(iso).toLocaleString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh', hour: '2-digit', minute: '2-digit', day: '2-digit', month: '2-digit', year: 'numeric' }) : '')
const so = (n) => (Number(n) || 0).toLocaleString('vi-VN')

// ---------------- tổng quan
const tq = ref(null)
async function taiTongQuan() {
  try { tq.value = await diemThuongQlApi.tongQuan() } catch (e) { notify(e?.response?.data?.message || 'Không tải được tổng quan', 'warning') }
}
const tongKhach = computed(() => tq.value ? Object.values(tq.value.soKhachTheoHang).reduce((a, b) => a + b, 0) : 0)

// ---------------- thành viên
const tv = ref([])
const locHang = ref('')
const tim = ref('')
let henTim = null
async function taiThanhVien() {
  try { tv.value = await diemThuongQlApi.thanhVien({ hang: locHang.value || undefined, q: tim.value.trim() || undefined }) }
  catch (e) { notify(e?.response?.data?.message || 'Không tải được thành viên', 'warning') }
}
watch(locHang, taiThanhVien)
watch(tim, () => { clearTimeout(henTim); henTim = setTimeout(taiThanhVien, 300) })
function xuatExcel() {
  if (!tv.value.length) { notify('Không có thành viên nào để xuất', 'warning'); return }
  taiExcel(`diem-thuong-thanh-vien-${new Date().toISOString().slice(0, 10)}.xlsx`, csvThanhVien(tv.value), 'Thành viên')
}

// chi tiết 1 khách (modal)
const ctKhach = ref(null)        // { tv, dt }
async function moKhach(t) {
  try { ctKhach.value = { tv: t, dt: await diemThuongQlApi.khach(t.id) } } catch (e) { notify(e?.response?.data?.message || 'Không tải được', 'warning') }
}

// ---------------- lịch sử
const ls = ref({ noiDung: [], tong: 0, trang: 1, moiTrang: 20 })
const locLs = ref({ loai: '', tuNgay: '', denNgay: '', q: '' })
async function taiLichSu(trang = 1) {
  try {
    ls.value = await diemThuongQlApi.lichSu({ ...Object.fromEntries(Object.entries(locLs.value).filter(([, v]) => v)), trang, moiTrang: 20 })
  } catch (e) { notify(e?.response?.data?.message || 'Không tải được lịch sử', 'warning') }
}
const soTrangLs = computed(() => Math.max(1, Math.ceil(ls.value.tong / ls.value.moiTrang)))

// ---------------- điều chỉnh & cấu hình
const dc = ref({ huong: '+', soDiem: '', lyDo: '' })
const dangDc = ref(false)
// #222: tìm khách phía server (hàng vạn khách vẫn nhanh) — gõ tên / mã / SĐT / email, tối đa 10 gợi ý
const khachDc = ref(null)        // { id, ma, ten, soDienThoai, diem, maHang, tenHang }
const timDc = ref('')
const goiY = ref([])
const moGoiY = ref(false)
const viTriGoiY = ref(0)
const dangTimDc = ref(false)
let henTimDc = null
let luotTim = 0
watch(timDc, (v) => {
  clearTimeout(henTimDc)
  const q = v.trim()
  if (!q) { goiY.value = []; dangTimDc.value = false; return }
  dangTimDc.value = true
  henTimDc = setTimeout(async () => {
    const luot = ++luotTim
    try {
      const kq = await diemThuongQlApi.timKhach(q)
      if (luot !== luotTim) return   // đã gõ tiếp — bỏ kết quả cũ
      goiY.value = kq; viTriGoiY.value = 0; moGoiY.value = true
    } catch (e) { if (luot === luotTim) notify(e?.response?.data?.message || 'Không tìm được khách', 'warning') }
    finally { if (luot === luotTim) dangTimDc.value = false }
  }, 250)
})
function chonKhachDc(k) {
  khachDc.value = k; timDc.value = ''; goiY.value = []; moGoiY.value = false
}
function doiKhachDc() { khachDc.value = null }
function phimGoiY(e) {
  if (!goiY.value.length) return
  if (e.key === 'ArrowDown') { e.preventDefault(); moGoiY.value = true; viTriGoiY.value = (viTriGoiY.value + 1) % goiY.value.length }
  else if (e.key === 'ArrowUp') { e.preventDefault(); viTriGoiY.value = (viTriGoiY.value - 1 + goiY.value.length) % goiY.value.length }
  else if (e.key === 'Enter') { e.preventDefault(); chonKhachDc(goiY.value[viTriGoiY.value]) }
  else if (e.key === 'Escape') moGoiY.value = false
}
async function dieuChinh() {
  const n = Math.floor(Number(dc.value.soDiem))
  if (!khachDc.value) { notify('Tìm và chọn khách hàng', 'warning'); return }
  if (!(n > 0)) { notify('Nhập số điểm lớn hơn 0', 'warning'); return }
  if (!dc.value.lyDo.trim()) { notify('Nhập lý do điều chỉnh', 'warning'); return }
  const soDiem = dc.value.huong === '-' ? -n : n
  if (!confirm(`${soDiem > 0 ? 'Cộng' : 'Trừ'} ${n} điểm cho ${khachDc.value?.ten || 'khách'}?`)) return
  dangDc.value = true
  try {
    const r = await diemThuongQlApi.dieuChinh({ idKhachHang: khachDc.value.id, soDiem, lyDo: dc.value.lyDo.trim() })
    notify(`Đã ${soDiem > 0 ? 'cộng' : 'trừ'} ${n} điểm — ${khachDc.value?.ten} còn ${r.diem} điểm`, 'success')
    khachDc.value = { ...khachDc.value, diem: r.diem, maHang: r.maHang, tenHang: r.tenHang }
    dc.value = { huong: '+', soDiem: '', lyDo: '' }
    await Promise.all([taiThanhVien(), taiTongQuan()])
  } catch (e) { notify(e?.response?.data?.message || 'Không điều chỉnh được', 'warning') } finally { dangDc.value = false }
}

const ch = ref(null)
const dangLuu = ref(false)
async function taiCauHinh() {
  try { ch.value = await diemThuongQlApi.cauHinh() } catch (e) { notify(e?.response?.data?.message || 'Không tải được cấu hình', 'warning') }
}
async function luuCauHinh() {
  const loi = loiCauHinhDiem(ch.value)
  if (loi) { notify(loi, 'warning'); return }
  dangLuu.value = true
  try {
    ch.value = await diemThuongQlApi.luuCauHinh(ch.value)
    notify('Đã lưu cấu hình điểm thưởng — áp dụng từ bây giờ', 'success')
    await Promise.all([taiTongQuan(), taiThanhVien()])
  } catch (e) { notify(e?.response?.data?.message || 'Không lưu được cấu hình', 'warning') } finally { dangLuu.value = false }
}

watch(tab, t => { if (t === 'lich-su') taiLichSu(1); if (t === 'cau-hinh' && !ch.value) taiCauHinh() }, { immediate: true })
onMounted(() => {
  taiTongQuan(); taiThanhVien()
  diemThuongQlApi.quyen().then(r => { laQuanLy.value = !!r.quanLy }).catch(() => {})
})
</script>

<template>
  <AppShell>
    <PageHeader title="Điểm thưởng">
      <template #actions>
        <span class="small text-muted">Tích điểm, hạng thành viên, hết hạn và quà sinh nhật</span>
      </template>
    </PageHeader>

    <ul class="nav nav-tabs dt-tabs mb-3" role="tablist">
      <li v-for="t in TABS" :key="t.ma" class="nav-item">
        <button type="button" class="nav-link" :class="{ active: tab === t.ma }" :data-testid="'dt-tab-' + t.ma" @click="tab = t.ma">
          <i class="bi" :class="t.icon"></i> {{ t.nhan }}</button>
      </li>
    </ul>

    <!-- ============ TỔNG QUAN ============ -->
    <div v-if="tab === 'tong-quan'" data-testid="dt-tong-quan">
      <div v-if="!tq" class="text-muted py-4 text-center">Đang tải...</div>
      <template v-else>
        <div class="row g-3 mb-3">
          <div class="col-md-3"><div class="card dt-the h-100"><div class="card-body">
            <div class="small text-muted">Điểm đang lưu hành</div>
            <div class="dt-so" data-testid="dt-luu-hanh">{{ so(tq.diemLuuHanh) }}</div>
            <div class="small text-muted">≈ {{ vnd(tq.quyRaTien) }} cửa hàng đang "nợ" khách</div>
          </div></div></div>
          <div class="col-md-3"><div class="card dt-the h-100"><div class="card-body">
            <div class="small text-muted">Điểm cộng tháng này</div>
            <div class="dt-so text-success">+{{ so(tq.tichThangNay) }}</div>
            <div class="small text-muted">Tháng trước +{{ so(tq.tichThangTruoc) }}
              <span v-if="phanTramDoi(tq.tichThangNay, tq.tichThangTruoc) !== null" :class="phanTramDoi(tq.tichThangNay, tq.tichThangTruoc) >= 0 ? 'text-success' : 'text-danger'">
                ({{ phanTramDoi(tq.tichThangNay, tq.tichThangTruoc) >= 0 ? '+' : '' }}{{ phanTramDoi(tq.tichThangNay, tq.tichThangTruoc) }}%)</span></div>
          </div></div></div>
          <div class="col-md-3"><div class="card dt-the h-100"><div class="card-body">
            <div class="small text-muted">Điểm khách dùng tháng này</div>
            <div class="dt-so text-danger">−{{ so(tq.dungThangNay) }}</div>
            <div class="small text-muted">Tháng trước −{{ so(tq.dungThangTruoc) }}
              <span v-if="phanTramDoi(tq.dungThangNay, tq.dungThangTruoc) !== null">({{ phanTramDoi(tq.dungThangNay, tq.dungThangTruoc) >= 0 ? '+' : '' }}{{ phanTramDoi(tq.dungThangNay, tq.dungThangTruoc) }}%)</span></div>
          </div></div></div>
          <div class="col-md-3"><div class="card dt-the h-100"><div class="card-body">
            <div class="small text-muted mb-1">Khách theo hạng ({{ tongKhach }})</div>
            <div v-for="h in HANG" :key="h.ma" class="d-flex align-items-center gap-2 small mb-1" :data-testid="'dt-hang-' + h.ma">
              <span class="dt-hang" :style="{ background: MAU_HANG[h.ma] }">{{ h.ten }}</span>
              <div class="progress flex-grow-1" style="height:8px"><div class="progress-bar" :style="{ width: (tongKhach ? tq.soKhachTheoHang[h.ma] / tongKhach * 100 : 0) + '%', background: MAU_HANG[h.ma] }"></div></div>
              <b>{{ tq.soKhachTheoHang[h.ma] }}</b>
            </div>
          </div></div></div>
        </div>
        <div class="row g-3">
          <div class="col-lg-6"><div class="card h-100"><div class="card-body">
            <h6 class="fw-bold"><i class="bi bi-graph-up-arrow text-success"></i> Sắp lên hạng (còn thiếu ≤ 1 triệu)</h6>
            <div v-if="!tq.sapLenHang.length" class="small text-muted">Chưa có khách nào sắp lên hạng.</div>
            <table v-else class="table table-sm mb-0"><tbody>
              <tr v-for="t in tq.sapLenHang" :key="t.id"><td>{{ t.ten }} <span class="text-muted small">{{ t.ma }}</span></td>
                <td><span class="dt-hang" :style="{ background: MAU_HANG[t.maHang] }">{{ t.tenHang }}</span> → {{ t.hangKe }}</td>
                <td class="text-end small">thiếu <b>{{ vnd(t.conThieuLenHang) }}</b></td></tr>
            </tbody></table>
          </div></div></div>
          <div class="col-lg-6"><div class="card h-100"><div class="card-body">
            <h6 class="fw-bold"><i class="bi bi-hourglass-split text-danger"></i> Ví điểm sắp hết hạn ({{ tq.ngayBaoTruoc }} ngày tới)</h6>
            <div v-if="!tq.sapHetHan.length" class="small text-muted" data-testid="dt-sap-het-han-trong">Không có ví nào sắp hết hạn.</div>
            <table v-else class="table table-sm mb-0" data-testid="dt-sap-het-han"><tbody>
              <tr v-for="t in tq.sapHetHan" :key="t.id"><td>{{ t.ten }} <span class="text-muted small">{{ t.ma }}</span></td>
                <td class="text-end">{{ so(t.diem) }} điểm</td><td class="text-end small text-danger">{{ ngay(t.hanDiem) }}</td></tr>
            </tbody></table>
          </div></div></div>
        </div>
      </template>
    </div>

    <!-- ============ THÀNH VIÊN ============ -->
    <div v-else-if="tab === 'thanh-vien'" data-testid="dt-thanh-vien">
      <div class="card mb-3"><div class="card-body d-flex flex-wrap gap-2 align-items-end">
        <div style="min-width:240px" class="flex-grow-1">
          <label class="form-label small mb-1">Tìm khách</label>
          <input v-model="tim" class="form-control form-control-sm" placeholder="Tên, mã, SĐT, email" data-testid="dt-tim">
        </div>
        <div>
          <label class="form-label small mb-1">Hạng</label>
          <select v-model="locHang" class="form-select form-select-sm" data-testid="dt-loc-hang">
            <option value="">Tất cả</option><option v-for="h in HANG" :key="h.ma" :value="h.ma">{{ h.ten }}</option>
          </select>
        </div>
        <button type="button" class="btn btn-sm btn-outline-primary" data-testid="dt-excel" @click="xuatExcel"><i class="bi bi-file-earmark-spreadsheet"></i> Xuất Excel</button>
      </div></div>
      <div class="card"><div class="table-responsive">
        <table class="table table-hover align-middle mb-0">
          <thead class="table-light"><tr class="small">
            <th>Khách</th><th>Hạng</th><th class="text-end">Chi tiêu 12 tháng</th><th class="text-end">Điểm</th><th>Lên hạng</th><th>Hạn điểm</th>
          </tr></thead>
          <tbody>
            <tr v-for="t in tv" :key="t.id" class="dt-dong" :data-testid="'dt-tv-' + t.id" @click="moKhach(t)">
              <td><div class="fw-semibold">{{ t.ten }}</div><div class="small text-muted">{{ t.ma }} · {{ t.soDienThoai || '—' }}</div></td>
              <td><span class="dt-hang" :style="{ background: MAU_HANG[t.maHang] }">{{ t.tenHang }}</span></td>
              <td class="text-end">{{ vnd(t.chiTieu12Thang) }}</td>
              <td class="text-end fw-semibold">{{ so(t.diem) }}</td>
              <td class="small">{{ t.hangKe ? `thiếu ${vnd(t.conThieuLenHang)} → ${t.hangKe}` : 'Hạng cao nhất' }}</td>
              <td class="small" :class="t.hanDiem && soNgayConLai(t.hanDiem) <= 30 ? 'text-danger fw-semibold' : ''">{{ t.hanDiem ? ngay(t.hanDiem) : '—' }}</td>
            </tr>
            <tr v-if="!tv.length"><td colspan="6" class="text-center text-muted py-4">Không có thành viên</td></tr>
          </tbody>
        </table>
      </div></div>
      <div class="small text-muted mt-2">{{ tv.length }} thành viên · bấm vào một dòng để xem lịch sử điểm của khách</div>
    </div>

    <!-- ============ LỊCH SỬ ============ -->
    <div v-else-if="tab === 'lich-su'" data-testid="dt-lich-su">
      <div class="card mb-3"><div class="card-body d-flex flex-wrap gap-2 align-items-end">
        <div style="min-width:200px" class="flex-grow-1"><label class="form-label small mb-1">Khách</label>
          <input v-model="locLs.q" class="form-control form-control-sm" placeholder="Tên, mã, SĐT" data-enter-rieng @keyup.enter="taiLichSu(1)"></div>
        <div><label class="form-label small mb-1">Loại</label>
          <select v-model="locLs.loai" class="form-select form-select-sm" data-testid="dt-ls-loai" @change="taiLichSu(1)">
            <option value="">Tất cả</option><option v-for="l in LOAI_DIEM" :key="l" :value="l">{{ tenLoaiDiem(l) }}</option>
          </select></div>
        <div><label class="form-label small mb-1">Từ ngày</label><input v-model="locLs.tuNgay" type="date" class="form-control form-control-sm" @change="taiLichSu(1)"></div>
        <div><label class="form-label small mb-1">Đến ngày</label><input v-model="locLs.denNgay" type="date" class="form-control form-control-sm" @change="taiLichSu(1)"></div>
        <button type="button" class="btn btn-sm btn-primary" @click="taiLichSu(1)"><i class="bi bi-search"></i> Lọc</button>
      </div></div>
      <div class="card"><div class="table-responsive">
        <table class="table table-sm align-middle mb-0">
          <thead class="table-light"><tr class="small"><th>Thời gian</th><th>Khách</th><th>Loại</th><th>Đơn</th><th>Ghi chú</th><th class="text-end">Điểm</th></tr></thead>
          <tbody>
            <tr v-for="l in ls.noiDung" :key="l.id" class="small">
              <td class="text-nowrap">{{ ngayGio(l.ngayTao) }}</td>
              <td>{{ l.tenKhach }} <span class="text-muted">{{ l.maKhach }}</span></td>
              <td><span class="badge text-bg-light border">{{ tenLoaiDiem(l.loai) }}</span></td>
              <td>{{ l.maHoaDon || '—' }}</td>
              <td class="text-muted">{{ l.ghiChu }}</td>
              <td class="text-end fw-semibold" :class="l.soDiem > 0 ? 'text-success' : 'text-danger'">{{ l.soDiem > 0 ? '+' : '' }}{{ so(l.soDiem) }}</td>
            </tr>
            <tr v-if="!ls.noiDung.length"><td colspan="6" class="text-center text-muted py-4">Không có giao dịch điểm</td></tr>
          </tbody>
        </table>
      </div></div>
      <div class="d-flex align-items-center gap-2 mt-2 small">
        <span class="text-muted">{{ ls.tong }} giao dịch</span>
        <button type="button" class="btn btn-sm btn-outline-secondary ms-auto" :disabled="ls.trang <= 1" @click="taiLichSu(ls.trang - 1)">‹ Trước</button>
        <span>Trang {{ ls.trang }} / {{ soTrangLs }}</span>
        <button type="button" class="btn btn-sm btn-outline-secondary" :disabled="ls.trang >= soTrangLs" @click="taiLichSu(ls.trang + 1)">Sau ›</button>
      </div>
    </div>

    <!-- ============ ĐIỀU CHỈNH & CẤU HÌNH ============ -->
    <div v-else data-testid="dt-cau-hinh">
      <div v-if="!laQuanLy" class="alert alert-info small">Chỉ Quản lý / Admin được điều chỉnh điểm và sửa cấu hình. Bạn đang xem ở chế độ chỉ đọc.</div>
      <div class="row g-3">
        <div class="col-lg-5"><div class="card h-100"><div class="card-body">
          <h6 class="fw-bold mb-3"><i class="bi bi-plus-slash-minus"></i> Cộng / trừ điểm thủ công</h6>
          <label class="form-label small mb-1">Khách hàng</label>
          <div v-if="khachDc" class="dc-khach-chon mb-2" data-testid="dc-khach-chon">
            <div class="flex-grow-1 min-w-0">
              <div class="fw-semibold text-truncate">{{ khachDc.ten }} <span class="text-muted small fw-normal">{{ khachDc.ma }}</span></div>
              <div class="small text-muted">{{ khachDc.soDienThoai || '—' }} ·
                <span class="dt-hang" :style="{ background: MAU_HANG[khachDc.maHang] }">{{ khachDc.tenHang }}</span>
                · <b class="text-body">{{ so(khachDc.diem) }}</b> điểm</div>
            </div>
            <button type="button" class="btn btn-sm btn-outline-secondary" :disabled="!laQuanLy" data-testid="dc-doi-khach" @click="doiKhachDc">Đổi khách</button>
          </div>
          <div v-else class="position-relative mb-2">
            <div class="input-group input-group-sm">
              <span class="input-group-text"><i class="bi" :class="dangTimDc ? 'bi-hourglass-split' : 'bi-search'"></i></span>
              <input v-model="timDc" class="form-control" placeholder="Tìm theo tên, mã KH, SĐT, email…" autocomplete="off"
                     :disabled="!laQuanLy" data-testid="dc-tim-khach" @keydown="phimGoiY" @focus="moGoiY = true" @blur="moGoiY = false">
            </div>
            <div v-if="moGoiY && timDc.trim() && !dangTimDc" class="dc-goi-y shadow-sm" data-testid="dc-goi-y">
              <button v-for="(k, i) in goiY" :key="k.id" type="button" class="dc-goi-y-dong" :class="{ active: i === viTriGoiY }"
                      :data-testid="'dc-goi-y-' + k.id" @mousedown.prevent="chonKhachDc(k)" @mouseenter="viTriGoiY = i">
                <span class="text-truncate"><b>{{ k.ten }}</b> <span class="text-muted small">{{ k.ma }} · {{ k.soDienThoai || '—' }}</span></span>
                <span class="small text-nowrap"><span class="dt-hang" :style="{ background: MAU_HANG[k.maHang] }">{{ k.tenHang }}</span> {{ so(k.diem) }} điểm</span>
              </button>
              <div v-if="!goiY.length" class="small text-muted px-3 py-2">Không tìm thấy khách nào</div>
              <div v-else-if="goiY.length >= 10" class="small text-muted px-3 py-1 border-top">Chỉ hiện 10 khách đầu — gõ thêm để thu hẹp</div>
            </div>
          </div>
          <div class="d-flex gap-2 mb-2">
            <div class="btn-group btn-group-sm" role="group">
              <button type="button" class="btn" :class="dc.huong === '+' ? 'btn-success' : 'btn-outline-success'" :disabled="!laQuanLy" data-testid="dc-cong" data-khong-enter @click="dc.huong = '+'">Cộng</button>
              <button type="button" class="btn" :class="dc.huong === '-' ? 'btn-danger' : 'btn-outline-danger'" :disabled="!laQuanLy" data-testid="dc-tru" data-khong-enter @click="dc.huong = '-'">Trừ</button>
            </div>
            <input v-model="dc.soDiem" type="number" min="1" class="form-control form-control-sm" placeholder="Số điểm" :disabled="!laQuanLy" data-testid="dc-so-diem">
          </div>
          <label class="form-label small mb-1">Lý do (bắt buộc)</label>
          <input v-model="dc.lyDo" class="form-control form-control-sm mb-3" maxlength="200" placeholder="VD: tặng khách thân thiết, đền bù giao chậm…" :disabled="!laQuanLy" data-testid="dc-ly-do">
          <button type="button" class="btn btn-primary btn-sm" :disabled="!laQuanLy || dangDc" data-testid="dc-luu" @click="dieuChinh">
            {{ dangDc ? 'Đang lưu…' : (dc.huong === '-' ? 'Trừ điểm' : 'Cộng điểm') }}</button>
          <div class="small text-muted mt-2">Mỗi lần điều chỉnh được ghi vào lịch sử điểm (loại "Điều chỉnh") và nhật ký thao tác.</div>
        </div></div></div>

        <div class="col-lg-7"><div class="card h-100"><div class="card-body">
          <h6 class="fw-bold mb-3"><i class="bi bi-gear"></i> Cấu hình chương trình</h6>
          <div v-if="!ch" class="text-muted small">Đang tải...</div>
          <fieldset v-else :disabled="!laQuanLy" class="dt-ch">
            <div class="row g-2">
              <div class="col-sm-4"><label class="form-label small mb-1">Tích điểm (% tiền hàng)</label><input v-model.number="ch.phanTramTich" type="number" class="form-control form-control-sm" data-testid="ch-phan-tram"></div>
              <div class="col-sm-4"><label class="form-label small mb-1">1 điểm = (₫)</label><input v-model.number="ch.giaTriDiem" type="number" class="form-control form-control-sm"></div>
              <div class="col-sm-4"><label class="form-label small mb-1">Dùng tối đa (% đơn)</label><input v-model.number="ch.toiDaPhanTramDon" type="number" class="form-control form-control-sm"></div>
              <div class="col-sm-6"><label class="form-label small mb-1">Mốc hạng Bạc (chi tiêu 12 tháng, ₫)</label><input v-model.number="ch.nguongBac" type="number" class="form-control form-control-sm" data-testid="ch-nguong-bac"></div>
              <div class="col-sm-6"><label class="form-label small mb-1">Mốc hạng Vàng (₫)</label><input v-model.number="ch.nguongVang" type="number" class="form-control form-control-sm" data-testid="ch-nguong-vang"></div>
              <div class="col-sm-4"><label class="form-label small mb-1">Hệ số Đồng</label><input v-model.number="ch.heSoDong" type="number" step="0.1" class="form-control form-control-sm"></div>
              <div class="col-sm-4"><label class="form-label small mb-1">Hệ số Bạc</label><input v-model.number="ch.heSoBac" type="number" step="0.1" class="form-control form-control-sm"></div>
              <div class="col-sm-4"><label class="form-label small mb-1">Hệ số Vàng</label><input v-model.number="ch.heSoVang" type="number" step="0.1" class="form-control form-control-sm"></div>
              <div class="col-sm-6"><label class="form-label small mb-1">Ví hết hạn sau (tháng không có đơn hoàn thành)</label><input v-model.number="ch.thangHetHan" type="number" class="form-control form-control-sm"></div>
              <div class="col-sm-6"><label class="form-label small mb-1">Báo khách trước (ngày)</label><input v-model.number="ch.ngayBaoTruoc" type="number" class="form-control form-control-sm"></div>
              <div class="col-sm-4"><label class="form-label small mb-1">Quà sinh nhật Đồng (điểm)</label><input v-model.number="ch.diemSnDong" type="number" class="form-control form-control-sm"></div>
              <div class="col-sm-4"><label class="form-label small mb-1">Quà sinh nhật Bạc</label><input v-model.number="ch.diemSnBac" type="number" class="form-control form-control-sm"></div>
              <div class="col-sm-4"><label class="form-label small mb-1">Quà sinh nhật Vàng</label><input v-model.number="ch.diemSnVang" type="number" class="form-control form-control-sm"></div>
            </div>
            <label class="form-check-label small d-flex align-items-center gap-2 mt-3">
              <input v-model="ch.guiEmail" type="checkbox" class="form-check-input mt-0" data-testid="ch-email">
              Gửi email khi tặng điểm sinh nhật / báo điểm sắp hết hạn (chuông trong web luôn có)
            </label>
          </fieldset>
          <div v-if="ch" class="d-flex align-items-center gap-2 mt-3">
            <button type="button" class="btn btn-primary btn-sm" :disabled="!laQuanLy || dangLuu" data-testid="ch-luu" @click="luuCauHinh">{{ dangLuu ? 'Đang lưu…' : 'Lưu cấu hình' }}</button>
            <span v-if="ch.nguoiCapNhat" class="small text-muted">Sửa lần cuối: {{ ch.nguoiCapNhat }} · {{ ngayGio(ch.ngayCapNhat) }}</span>
          </div>
          <div class="small text-muted mt-2">Thay đổi áp dụng cho đơn / lần quét sau; không tính lại điểm đã cộng trước đó.</div>
        </div></div></div>
      </div>
    </div>

    <!-- chi tiết 1 khách -->
    <AppModal :open="!!ctKhach" :title="ctKhach ? `Điểm thưởng — ${ctKhach.tv.ten}` : ''" size="lg" @update:open="v => { if (!v) ctKhach = null }">
      <div v-if="ctKhach" data-testid="dt-chi-tiet">
        <div class="d-flex flex-wrap gap-3 mb-3 small">
          <span class="dt-hang" :style="{ background: MAU_HANG[ctKhach.dt.maHang] }">Hạng {{ ctKhach.dt.tenHang }}</span>
          <span>Điểm: <b>{{ so(ctKhach.dt.diem) }}</b></span>
          <span>Chi tiêu 12 tháng: <b>{{ vnd(ctKhach.dt.chiTieu12Thang) }}</b></span>
          <span v-if="ctKhach.dt.hanDiem">Hạn điểm: <b>{{ ngay(ctKhach.dt.hanDiem) }}</b></span>
        </div>
        <table class="table table-sm mb-0">
          <thead><tr class="small text-muted"><th>Ngày</th><th>Loại</th><th>Đơn</th><th>Ghi chú</th><th class="text-end">Điểm</th></tr></thead>
          <tbody>
            <tr v-for="(l, i) in ctKhach.dt.lichSu" :key="i" class="small">
              <td>{{ ngay(l.ngayTao) }}</td><td>{{ tenLoaiDiem(l.loai) }}</td><td>{{ l.maHoaDon || '—' }}</td><td class="text-muted">{{ l.ghiChu }}</td>
              <td class="text-end fw-semibold" :class="l.soDiem > 0 ? 'text-success' : 'text-danger'">{{ l.soDiem > 0 ? '+' : '' }}{{ l.soDiem }}</td>
            </tr>
            <tr v-if="!ctKhach.dt.lichSu.length"><td colspan="5" class="text-center text-muted">Chưa có giao dịch điểm</td></tr>
          </tbody>
        </table>
      </div>
      <template #footer>
        <button v-if="laQuanLy && ctKhach" class="btn btn-outline-primary btn-sm" @click="khachDc = { ...ctKhach.tv }; ctKhach = null; tab = 'cau-hinh'">Cộng / trừ điểm</button>
        <button class="btn btn-secondary btn-sm" @click="ctKhach = null">Đóng</button>
      </template>
    </AppModal>
  </AppShell>
</template>

<style scoped>
.dt-tabs .nav-link { font-weight:600; }
.dt-so { font-size:26px; font-weight:700; }
.dt-hang { display:inline-block; color:#fff; font-size:12px; font-weight:600; padding:2px 8px; border-radius:10px; }
.dt-dong { cursor:pointer; }
.dt-ch { border:0; padding:0; margin:0; }
.dc-khach-chon { display:flex; align-items:center; gap:8px; border:1px solid var(--bs-border-color); border-radius:8px; padding:8px 10px; background:var(--bs-tertiary-bg); }
.dc-goi-y { position:absolute; z-index:20; left:0; right:0; top:100%; margin-top:2px; background:#fff; border:1px solid var(--bs-border-color); border-radius:8px; max-height:340px; overflow:auto; }
.dc-goi-y-dong { display:flex; width:100%; justify-content:space-between; align-items:center; gap:8px; border:0; background:none; padding:7px 12px; text-align:left; }
.dc-goi-y-dong.active { background:var(--bs-primary-bg-subtle); }
</style>
