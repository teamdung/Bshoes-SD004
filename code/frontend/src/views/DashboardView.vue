<script setup>
// Thống kê & Phân tích. #280: khung Doanh thu thêm kiểu Theo ngày (Từ – Đến tự chọn, so sánh 2 khoảng cùng số ngày). #229: 4 ô Hôm nay / Tuần / Tháng / Năm (so cùng kỳ), biểu đồ doanh thu + lợi nhuận theo
// tháng / quý / năm + so sánh 2 kỳ, các bảng theo khoảng ngày (top bán chạy, đơn theo trạng thái, khách tiềm năng,
// bán chậm & tồn kho, ROI, danh mục). Giữ: giữ chân khách, xu hướng, báo cáo kinh doanh, sắp hết hàng, tồn kho.
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import Chart from 'chart.js/auto'
import AppShell from '../components/layout/AppShell.vue'
import AppModal from '../components/ui/AppModal.vue'
import PhanTrang from '../components/ui/PhanTrang.vue'
import SapHetCard from '../components/panels/SapHetCard.vue'
import BaoCaoKinhDoanh from '../components/BaoCaoKinhDoanh.vue'
import { usePhanTrang } from '../composables/usePhanTrang'
import { useToast } from '../composables/useToast'
import { thongKeApi } from '../api/thongKe'
import { vnd } from '../utils/format'
import { locTonKho, tonKhoXlsHtml } from '../utils/tonKho'
import { TT_LABEL, THU_TU_TT, trangThaiTone } from '../utils/hoaDonTrangThai'
import { MAU_HANG } from '../utils/diemThuong'
import { tenKy, kyHienTai, kyTruoc, thamSoKy, thangInput, tuThangInput, phanTramSo, tienGon, soNgay, loiKhoangNgay, khoangCungDoDai } from '../utils/thongKeKy'
import { taiExcel, sheetTuHtml } from '../utils/xlsx'

const { notify } = useToast()
// dataviz palette (validated colorblind-safe): blue / green / magenta + brand
const S = { blue: '#2a78d6', green: '#008300', magenta: '#e87ba4', brand: '#0F52BA' }
const GRID = '#e1e0d9', MUTED = '#898781'
const pad = (n) => String(n).padStart(2, '0')
const isoNgay = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
const ngayVN = (iso) => (iso ? String(iso).slice(0, 10).split('-').reverse().join('/') : '')
const homNay = new Date()

// ================= 4 ô
const bonKy = ref([])
const ICON_KY = { HOM_NAY: 'bi-calendar-day', TUAN: 'bi-calendar-week', THANG: 'bi-calendar3', NAM: 'bi-calendar-range' }
const TRUOC_KY = { HOM_NAY: 'hôm qua', TUAN: 'cùng kỳ tuần trước', THANG: 'cùng kỳ tháng trước', NAM: 'cùng kỳ năm trước' }
async function taiBonKy() {
  try { bonKy.value = await thongKeApi.bonKy() } catch (e) { notify(e?.response?.data?.message || 'Không tải được số liệu kỳ', 'warning') }
}

// ================= biểu đồ doanh thu + so sánh
const ky = ref(kyHienTai('THANG'))
const kySoSanh = ref(null)
const bd = ref(null)          // kỳ chính
const bdSs = ref(null)        // kỳ so sánh
const bdEl = ref(null)
let bdChart = null
const namChon = ref([homNay.getFullYear()])
const thangKy = computed({ get: () => thangInput(ky.value.kieu === 'THANG' ? ky.value : kyHienTai('THANG')), set: (v) => { const k = tuThangInput(v); if (k) { ky.value = k; taiBieuDo() } } })
function doiKieu(kieu) {
  if (kieu !== ky.value.kieu) ky.value = kieu === 'NGAY' || ky.value.kieu === 'NGAY' ? kyHienTai(kieu) : { ...kyHienTai(kieu), nam: ky.value.nam }
  kySoSanh.value = null; taiBieuDo()
}
// #280: đổi Từ ngày / Đến ngày của kiểu Theo ngày — khoảng sai thì báo và trả ô về giá trị cũ
function doiKhoang(truong, ev) {
  const k = { ...ky.value, [truong]: ev.target.value }
  const loi = loiKhoangNgay(k)
  if (loi) { notify(loi, 'warning'); ev.target.value = ky.value[truong]; return }
  ky.value = k; kySoSanh.value = null; taiBieuDo()
}
async function taiBieuDo() {
  try {
    const [a, b] = await Promise.all([thongKeApi.bieuDo(thamSoKy(ky.value)), kySoSanh.value ? thongKeApi.bieuDo(thamSoKy(kySoSanh.value)) : null])
    bd.value = a; bdSs.value = b
    await nextTick(); veBieuDo()
  } catch (e) { notify(e?.response?.data?.message || 'Không tải được biểu đồ', 'warning') }
}
function veBieuDo() {
  if (!bdEl.value || !bd.value) return
  bdChart?.destroy()
  const ds = [{ label: `Doanh thu (${tenKy(ky.value)})`, data: bd.value.doanhThu.map(Number), borderColor: S.blue, backgroundColor: 'rgba(42,120,214,.10)', borderWidth: 2.5, fill: true, tension: .35, pointRadius: 0, pointHoverRadius: 5 }]
  if (bdSs.value) {
    ds.push({ label: `So sánh (${tenKy(kySoSanh.value)})`, data: bdSs.value.doanhThu.map(Number), borderColor: S.magenta, borderWidth: 2, borderDash: [6, 4], fill: false, tension: .35, pointRadius: 0, pointHoverRadius: 5 })
  } else {
    ds.push({ label: 'Lợi nhuận', data: bd.value.loiNhuan.map(Number), borderColor: S.green, backgroundColor: 'rgba(0,131,0,.06)', borderWidth: 2, fill: true, tension: .35, pointRadius: 0, pointHoverRadius: 5 })
  }
  bdChart = new Chart(bdEl.value, {
    type: 'line',
    data: { labels: bd.value.nhan, datasets: ds },
    options: {
      responsive: true, maintainAspectRatio: false, interaction: { mode: 'index', intersect: false },
      plugins: { legend: { display: false }, tooltip: { callbacks: {
        // #280: so sánh 2 khoảng ngày — trục ghi ngày của khoảng A, tiêu đề tooltip ghi thêm ngày tương ứng của khoảng B
        title: items => (bdSs.value && ky.value.kieu === 'NGAY' && items.length ? `${items[0].label} ↔ ${bdSs.value.nhan[items[0].dataIndex] ?? ''}` : items[0]?.label),
        label: c => c.dataset.label + ': ' + vnd(c.raw) } } },
      scales: {
        x: { grid: { display: false }, border: { display: false }, ticks: { color: MUTED, font: { size: 11 }, autoSkip: true, maxTicksLimit: 16 } },
        // tháng chưa có doanh thu: trục vẫn từ 0 (không hiện -1 … 0,6)
        y: { beginAtZero: true, suggestedMax: ds.some(d => d.data.some(v => v > 0)) ? undefined : 1_000_000,
          grid: { color: GRID }, border: { display: false }, ticks: { color: MUTED, font: { size: 11 }, callback: tienGon } },
      },
    },
  })
}
const ssPhanTram = computed(() => (bdSs.value ? phanTramSo(bd.value?.tongDoanhThu, bdSs.value.tongDoanhThu) : null))

// modal so sánh
const ss = ref(null)   // { kieu, a, b }
function moSoSanh() { ss.value = { kieu: ky.value.kieu, a: { ...ky.value }, b: kySoSanh.value ? { ...kySoSanh.value } : kyTruoc(ky.value) } }
function ssDoiKieu(kieu) {
  const a = kieu === 'NGAY' ? (ky.value.kieu === 'NGAY' ? { ...ky.value } : kyHienTai('NGAY')) : { ...kyHienTai(kieu), nam: ss.value.a.nam ?? homNay.getFullYear() }
  ss.value = { kieu, a, b: kyTruoc(a) }
}
// #280: khoảng B (Theo ngày) chỉ chọn ngày bắt đầu, ngày cuối tự tính cho cùng số ngày với khoảng A
const ssB = computed(() => (ss.value?.kieu === 'NGAY' && ss.value.b?.tu ? khoangCungDoDai(ss.value.a, ss.value.b.tu) : ss.value?.b))
const ssThangA = computed({ get: () => thangInput(ss.value.a), set: (v) => { const k = tuThangInput(v); if (k) ss.value.a = k } })
const ssThangB = computed({ get: () => thangInput(ss.value.b), set: (v) => { const k = tuThangInput(v); if (k) ss.value.b = k } })
function apDungSoSanh() {
  if (ss.value.kieu === 'NGAY') {
    const loi = loiKhoangNgay(ss.value.a)
    if (loi) { notify('Khoảng A: ' + loi, 'warning'); return }
    if (!ss.value.b?.tu) { notify('Chọn ngày bắt đầu của khoảng B', 'warning'); return }
  }
  const b = ssB.value
  if (tenKy(ss.value.a) === tenKy(b)) { notify('Chọn 2 kỳ khác nhau để so sánh', 'warning'); return }
  ky.value = { ...ss.value.a }; kySoSanh.value = { ...b }; ss.value = null; taiBieuDo()
}
function boSoSanh() { kySoSanh.value = null; taiBieuDo() }

// ================= bảng theo khoảng ngày
const loc = ref({ tuNgay: isoNgay(new Date(homNay.getFullYear(), homNay.getMonth(), 1)), denNgay: isoNgay(homNay) })
const kh = ref(null)
const roiEl = ref(null), catEl = ref(null)
let khCharts = []
async function taiKhoang() {
  if (!loc.value.tuNgay || !loc.value.denNgay) { notify('Chọn từ ngày và đến ngày', 'warning'); return }
  if (loc.value.denNgay < loc.value.tuNgay) { notify('Đến ngày phải sau từ ngày', 'warning'); return }
  try { kh.value = await thongKeApi.khoang(loc.value.tuNgay, loc.value.denNgay); await nextTick(); veKhoang() }
  catch (e) { notify(e?.response?.data?.message || 'Không tải được số liệu', 'warning') }
}
function datLaiLoc() { loc.value = { tuNgay: isoNgay(new Date(homNay.getFullYear(), homNay.getMonth(), 1)), denNgay: isoNgay(homNay) }; taiKhoang() }
const donTt = computed(() => {
  const m = Object.fromEntries((kh.value?.donTheoTrangThai || []).map(r => [Number(r.trangThai), Number(r.soLuong)]))
  return THU_TU_TT.map(t => ({ tt: t, ten: TT_LABEL[t], so: m[t] || 0, tone: trangThaiTone(t) })).filter(x => x.so > 0 || [0, 1, 8, 2, 9, 3, 4].includes(x.tt))
})
const tongDon = computed(() => donTt.value.reduce((t, x) => t + x.so, 0))
const soDonTt = (t) => donTt.value.find(x => x.tt === t)?.so || 0
const tyLeHt = computed(() => (tongDon.value ? Math.round(soDonTt(3) / tongDon.value * 1000) / 10 : 0))
const ICON_TT = { 0: 'bi-hourglass-split', 1: 'bi-check2', 8: 'bi-box-seam', 2: 'bi-truck', 9: 'bi-house-check', 3: 'bi-check-circle', 4: 'bi-x-circle', 5: 'bi-arrow-return-left', 6: 'bi-box-arrow-in-down', 7: 'bi-shop', 10: 'bi-exclamation-triangle', 11: 'bi-clock-history' }
function veKhoang() {
  khCharts.forEach(c => c.destroy()); khCharts = []
  const roi = kh.value?.roi || [], cat = kh.value?.theoDanhMuc || []
  if (roi.length && roiEl.value) khCharts.push(new Chart(roiEl.value, {
    type: 'bar',
    data: { labels: roi.map(r => r.ten), datasets: [{ data: roi.map(r => Number(r.roi)), backgroundColor: S.brand, borderRadius: 4, barPercentage: .7 }] },
    options: { indexAxis: 'y', responsive: true, maintainAspectRatio: false, plugins: { legend: { display: false }, tooltip: { callbacks: { label: c => 'ROI ' + c.raw + '%' } } },
      scales: { x: { grid: { color: GRID }, border: { display: false }, ticks: { color: MUTED, callback: v => v + '%' } }, y: { grid: { display: false }, border: { display: false }, ticks: { color: '#52514e', font: { size: 12 } } } } },
  }))
  if (cat.length && catEl.value) khCharts.push(new Chart(catEl.value, {
    type: 'bar',
    data: { labels: cat.map(r => r.ten), datasets: [{ data: cat.map(r => Number(r.doanhThu)), backgroundColor: S.brand, borderRadius: 4, barPercentage: .65 }] },
    options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { display: false }, tooltip: { callbacks: { label: c => vnd(c.raw) } } },
      scales: { x: { grid: { display: false }, border: { display: false }, ticks: { color: MUTED } }, y: { grid: { color: GRID }, border: { display: false }, ticks: { color: MUTED, callback: tienGon } } } },
  }))
}

// ================= giữ chân khách + xu hướng (giữ từ bản cũ)
const retEl = ref(null)
let retChart = null
const retData = ref({ quayLai: 0, moi: 0, tyLe: 0 })
const trending = ref([])
async function taiGiuChan() {
  try {
    const [ret, tr] = await Promise.all([thongKeApi.retention(), thongKeApi.trending(homNay.getFullYear())])
    if (ret) retData.value = { quayLai: ret.quayLai || 0, moi: ret.moi || 0, tyLe: Number(ret.tyLe) || 0 }
    trending.value = (tr || []).slice(0, 6)
    await nextTick()
    retChart?.destroy()
    if (retEl.value) retChart = new Chart(retEl.value, {
      type: 'doughnut',
      data: { labels: ['Khách quay lại', 'Khách mới'], datasets: [{ data: [retData.value.quayLai, retData.value.moi], backgroundColor: [S.green, S.blue], borderWidth: 2, borderColor: '#fff' }] },
      options: { responsive: true, maintainAspectRatio: false, cutout: '64%', plugins: { legend: { display: false } } },
    })
  } catch { /* phần phụ — bỏ qua */ }
}

// ================= tồn kho (UC-AD-23) — giữ nguyên
const tonKho = ref([])
const nguong = ref(5)
const chiSapHet = ref(false)
const kwTon = ref('')
const tonLoi = ref(false)
const tonHienThi = computed(() => locTonKho(tonKho.value, { keyword: kwTon.value, chiSapHet: chiSapHet.value }))
const { trang: tonTrang, dong: tonDong, batDau: tonBd } = usePhanTrang(tonHienThi)
const soSapHet = computed(() => tonKho.value.filter(r => r.sapHet).length)
async function loadTonKho() {
  try { tonKho.value = await thongKeApi.tonKho(nguong.value); tonLoi.value = false } catch { tonKho.value = []; tonLoi.value = true }
}
function xuatTonKho() {
  taiExcel('BShoes-TonKho.xlsx', sheetTuHtml(tonKhoXlsHtml(tonHienThi.value, nguong.value), 'Tồn kho'))
}

// ================= xuất Excel tổng hợp
const esc = (s) => String(s ?? '').replace(/&/g, '&amp;').replace(/</g, '&lt;')
function exportExcel() {
  const ky4 = bonKy.value.map(t => `<tr><td>${t.ten}</td><td>${esc(vnd(t.nay.doanhThu))}</td><td>${esc(vnd(t.nay.loiNhuan))}</td><td>${t.nay.soSanPhamBan}</td><td>${t.nay.soDon}</td><td>${t.nay.hoanThanh}</td><td>${t.nay.huy}</td><td>${t.nay.xuLy}</td></tr>`).join('')
  const top = (kh.value?.topBanChay || []).map((p, i) => `<tr><td>${i + 1}</td><td>${esc(p.ten)}</td><td>${p.daBan}</td><td>${p.ton}</td><td>${esc(vnd(p.doanhThu))}</td></tr>`).join('')
  const khach = (kh.value?.khachTiemNang || []).map((k, i) => `<tr><td>${i + 1}</td><td>${esc(k.ten)}</td><td>${esc(k.soDienThoai)}</td><td>${esc(k.tenHang)}</td><td>${k.soDon}</td><td>${esc(vnd(k.tongChiTieu))}</td></tr>`).join('')
  const html = `<html xmlns:x="urn:schemas-microsoft-com:office:excel"><head><meta charset="utf-8"></head><body>
    <h3>BShoes — Thống kê</h3>
    <table border=1><tr><th>Kỳ</th><th>Doanh thu</th><th>Lợi nhuận</th><th>SP đã bán</th><th>Đơn</th><th>Hoàn thành</th><th>Hủy</th><th>Xử lý</th></tr>${ky4}</table><br>
    <h4>Từ ${ngayVN(loc.value.tuNgay)} đến ${ngayVN(loc.value.denNgay)}</h4>
    <table border=1><tr><th>#</th><th>Sản phẩm bán chạy</th><th>Đã bán</th><th>Tồn</th><th>Doanh thu</th></tr>${top}</table><br>
    <table border=1><tr><th>#</th><th>Khách hàng tiềm năng</th><th>SĐT</th><th>Hạng</th><th>Số đơn</th><th>Tổng chi tiêu</th></tr>${khach}</table></body></html>`
  taiExcel('BShoes-ThongKe.xlsx', sheetTuHtml(html, 'Thống kê'))
}

onMounted(async () => {
  try { const ns = await thongKeApi.nam(); if (ns?.length) namChon.value = [...new Set([homNay.getFullYear(), ...ns])].sort((a, b) => b - a) } catch { /* giữ năm nay */ }
  taiBonKy(); taiBieuDo(); taiKhoang(); taiGiuChan(); loadTonKho()
})
onBeforeUnmount(() => { bdChart?.destroy(); retChart?.destroy(); khCharts.forEach(c => c.destroy()) })
</script>

<template>
  <AppShell>
    <div class="viz">
      <div class="d-flex justify-content-between align-items-center mb-3 flex-wrap gap-2">
        <div>
          <h4 class="mb-0 fw-bold"><i class="bi bi-bar-chart-line"></i> Thống kê &amp; Phân tích</h4>
          <div class="text-muted small">Tổng quan hiệu quả kinh doanh cửa hàng giày · doanh thu tính đơn Hoàn thành</div>
        </div>
        <button class="btn btn-sm btn-green" data-testid="tk-excel" @click="exportExcel"><i class="bi bi-file-earmark-excel"></i> Xuất Excel</button>
      </div>

      <!-- ===== 4 kỳ ===== -->
      <div class="row g-3 mb-3" data-testid="tk-bon-ky">
        <div v-for="t in bonKy" :key="t.ma" class="col-sm-6 col-xl-3">
          <div class="card-x ky h-100" :data-testid="'tk-ky-' + t.ma"><div class="bd">
            <div class="d-flex justify-content-between align-items-start">
              <div>
                <div class="lbl">{{ t.ten }}</div>
                <div class="val">{{ vnd(t.nay.doanhThu) }}</div>
              </div>
              <div class="ic"><i class="bi" :class="ICON_KY[t.ma]"></i></div>
            </div>
            <div class="small text-muted mb-1">Lợi nhuận <b class="text-success">{{ vnd(t.nay.loiNhuan) }}</b></div>
            <div class="small text-muted mb-2">Sản phẩm đã bán <b class="text-body">{{ t.nay.soSanPhamBan }}</b> · Đơn hàng <b class="text-body">{{ t.nay.soDon }}</b></div>
            <div class="d-flex gap-2 mb-2">
              <div class="mini ht"><span>Hoàn thành</span><b>{{ t.nay.hoanThanh }}</b></div>
              <div class="mini huy"><span>Hủy</span><b>{{ t.nay.huy }}</b></div>
              <div class="mini xl"><span>Xử lý</span><b>{{ t.nay.xuLy }}</b></div>
            </div>
            <div class="small" :class="t.phanTramDoi == null ? 'text-muted' : t.phanTramDoi >= 0 ? 'text-success' : 'text-danger'">
              <template v-if="t.phanTramDoi == null">Chưa có doanh thu {{ TRUOC_KY[t.ma] }}</template>
              <template v-else><i class="bi" :class="t.phanTramDoi >= 0 ? 'bi-arrow-up-right' : 'bi-arrow-down-right'"></i>
                {{ t.phanTramDoi >= 0 ? '+' : '' }}{{ t.phanTramDoi }}% so với {{ TRUOC_KY[t.ma] }}</template>
            </div>
          </div></div>
        </div>
      </div>

      <!-- ===== biểu đồ + giữ chân khách ===== -->
      <div class="row g-3 mb-3">
        <div class="col-lg-8"><div class="card-x h-100">
          <div class="hd flex-wrap gap-2">
            <div class="d-flex align-items-center gap-2 flex-wrap">
              <span><i class="bi bi-graph-up-arrow text-success"></i> Doanh thu</span>
              <select class="form-select form-select-sm w-auto" :value="ky.kieu" data-testid="tk-kieu" @change="doiKieu($event.target.value)">
                <option value="NGAY">Theo ngày</option><option value="THANG">Theo tháng</option><option value="QUY">Theo quý</option><option value="NAM">Theo năm</option>
              </select>
              <template v-if="ky.kieu === 'NGAY'">
                <span class="small text-muted">Từ</span>
                <input :value="ky.tu" type="date" class="form-control form-control-sm w-auto" data-testid="tk-ngay-tu" @change="doiKhoang('tu', $event)">
                <span class="small text-muted">đến</span>
                <input :value="ky.den" type="date" class="form-control form-control-sm w-auto" data-testid="tk-ngay-den" @change="doiKhoang('den', $event)">
              </template>
              <input v-if="ky.kieu === 'THANG'" v-model="thangKy" type="month" class="form-control form-control-sm w-auto" data-testid="tk-thang">
              <select v-if="ky.kieu === 'QUY'" v-model.number="ky.quy" class="form-select form-select-sm w-auto" @change="kySoSanh = null; taiBieuDo()">
                <option v-for="q in 4" :key="q" :value="q">Q{{ q }}</option></select>
              <select v-if="ky.kieu === 'QUY' || ky.kieu === 'NAM'" v-model.number="ky.nam" class="form-select form-select-sm w-auto" @change="kySoSanh = null; taiBieuDo()">
                <option v-for="n in namChon" :key="n" :value="n">{{ n }}</option></select>
            </div>
            <div class="d-flex gap-2">
              <button class="btn btn-sm btn-outline-primary" data-testid="tk-so-sanh" @click="moSoSanh"><i class="bi bi-arrow-left-right"></i> So sánh</button>
              <button v-if="kySoSanh" class="btn btn-sm btn-outline-secondary" data-testid="tk-bo-so-sanh" @click="boSoSanh"><i class="bi bi-x-lg"></i> Bỏ so sánh</button>
            </div>
          </div>
          <div class="bd">
            <div class="legend mb-2 justify-content-end">
              <span><i style="background:#2a78d6"></i>Doanh thu ({{ tenKy(ky) }})</span>
              <span v-if="kySoSanh"><i style="background:#e87ba4"></i>So sánh ({{ tenKy(kySoSanh) }})</span>
              <span v-else><i style="background:#008300"></i>Lợi nhuận</span>
            </div>
            <div style="height:260px"><canvas ref="bdEl" data-testid="tk-bieu-do"></canvas></div>
            <div v-if="bd" class="d-flex justify-content-between flex-wrap gap-2 small mt-2" data-testid="tk-tong-ky">
              <span>Tổng doanh thu {{ tenKy(ky) }}: <b>{{ vnd(bd.tongDoanhThu) }}</b> · Lợi nhuận <b class="text-success">{{ vnd(bd.tongLoiNhuan) }}</b>
                <template v-if="bdSs"> | So sánh {{ tenKy(kySoSanh) }}: <b>{{ vnd(bdSs.tongDoanhThu) }}</b>
                  <span v-if="ssPhanTram != null" :class="ssPhanTram >= 0 ? 'text-success' : 'text-danger'">({{ ssPhanTram >= 0 ? '+' : '' }}{{ ssPhanTram }}%)</span></template>
              </span>
              <span class="text-muted"><i class="bi bi-info-circle"></i> Đơn vị: VNĐ</span>
            </div>
          </div>
        </div></div>
        <div class="col-lg-4"><div class="card-x h-100">
          <div class="hd"><span><i class="bi bi-arrow-repeat text-success"></i> Giữ chân khách hàng</span><span class="small fw-bold" style="color:#008300">{{ retData.tyLe }}%</span></div>
          <div class="bd text-center"><div style="height:150px"><canvas ref="retEl"></canvas></div>
            <div class="d-flex justify-content-around mt-2">
              <div><div class="fw-bold fs-5" style="color:#008300">{{ retData.quayLai }}</div><div class="small text-muted">Quay lại</div></div>
              <div><div class="fw-bold fs-5" style="color:#2a78d6">{{ retData.moi }}</div><div class="small text-muted">Khách mới</div></div>
            </div>
            <div v-if="trending.length" class="text-start mt-3">
              <div class="small fw-bold mb-1"><i class="bi bi-fire text-danger"></i> Đang lên xu hướng</div>
              <div v-for="p in trending" :key="p.ten" class="d-flex justify-content-between small py-1 border-bottom">
                <span class="text-truncate me-2">{{ p.ten }}</span><span class="up-pill">+{{ p.growth }}%</span>
              </div>
            </div>
          </div>
        </div></div>
      </div>

      <!-- ===== bộ lọc khoảng ngày ===== -->
      <div class="card-x mb-3"><div class="bd d-flex flex-wrap align-items-end gap-3">
        <div><label class="form-label small mb-1">Từ ngày</label><input v-model="loc.tuNgay" type="date" class="form-control form-control-sm" data-testid="tk-tu-ngay"></div>
        <div><label class="form-label small mb-1">Đến ngày</label><input v-model="loc.denNgay" type="date" class="form-control form-control-sm" data-testid="tk-den-ngay"></div>
        <div v-if="kh" class="small text-muted pb-1" data-testid="tk-tong-khoang">Doanh thu <b class="text-body">{{ vnd(kh.tong.doanhThu) }}</b> · lợi nhuận <b class="text-success">{{ vnd(kh.tong.loiNhuan) }}</b> · {{ kh.tong.soDon }} đơn</div>
        <div class="ms-auto d-flex gap-2">
          <button class="btn btn-sm btn-primary" data-testid="tk-loc" @click="taiKhoang"><i class="bi bi-funnel"></i> Lọc dữ liệu</button>
          <button class="btn btn-sm btn-outline-secondary" @click="datLaiLoc"><i class="bi bi-arrow-counterclockwise"></i> Đặt lại</button>
        </div>
      </div></div>

      <template v-if="kh">
        <div class="row g-3 mb-3">
          <!-- top bán chạy -->
          <div class="col-lg-6"><div class="card-x h-100">
            <div class="hd dark"><span><i class="bi bi-trophy"></i> Top bán chạy</span><span class="tag">Top 10</span></div>
            <div class="bd p-0"><table class="table table-sm align-middle mb-0 bang" data-testid="tk-top">
              <thead><tr><th>Sản phẩm</th><th class="text-center">Đã bán</th><th class="text-center">Tồn</th><th class="text-end">Doanh thu</th></tr></thead>
              <tbody>
                <tr v-for="(p, i) in kh.topBanChay" :key="p.id">
                  <td><span class="rank" :class="{ vang: i === 0, bac: i === 1, dong: i === 2 }">#{{ i + 1 }}</span> {{ p.ten }}</td>
                  <td class="text-center"><span class="so xanh">{{ p.daBan }}</span></td>
                  <td class="text-center"><span class="so">{{ p.ton }}</span></td>
                  <td class="text-end">{{ vnd(p.doanhThu) }}</td>
                </tr>
                <tr v-if="!kh.topBanChay.length"><td colspan="4" class="text-center text-muted py-4">Chưa bán được sản phẩm nào trong khoảng này</td></tr>
              </tbody>
            </table></div>
          </div></div>
          <!-- đơn hàng theo trạng thái -->
          <div class="col-lg-6"><div class="card-x h-100">
            <div class="hd dark"><span><i class="bi bi-receipt"></i> Đơn hàng</span><span class="tag">Tổng: {{ tongDon }}</span></div>
            <div class="bd" data-testid="tk-don">
              <div class="d-flex justify-content-between small text-muted"><span>Tỷ lệ hoàn thành</span><b class="text-body">{{ tyLeHt }}%</b></div>
              <div class="tien-do mb-2"><span :style="{ width: tyLeHt + '%' }"></span></div>
              <div v-for="x in donTt" :key="x.tt" class="dong-tt">
                <span class="ic-tt" :class="'tone-' + x.tone"><i class="bi" :class="ICON_TT[x.tt]"></i></span>
                <span class="flex-grow-1">{{ x.ten }}</span><b>{{ x.so }}</b>
              </div>
              <div class="d-flex gap-2 mt-2">
                <div class="mini ht flex-fill"><span>Hoàn thành</span><b>{{ soDonTt(3) }}</b></div>
                <div class="mini huy flex-fill"><span>Đã hủy</span><b>{{ soDonTt(4) }}</b></div>
              </div>
            </div>
          </div></div>
        </div>

        <div class="row g-3 mb-3">
          <!-- khách hàng tiềm năng -->
          <div class="col-lg-6"><div class="card-x h-100">
            <div class="hd dark"><span><i class="bi bi-people"></i> Khách hàng tiềm năng</span><span class="tag">Top chi tiêu</span></div>
            <div class="bd p-0"><table class="table table-sm align-middle mb-0 bang" data-testid="tk-khach">
              <thead><tr><th>Khách hàng</th><th>Hạng</th><th class="text-center">Số đơn</th><th class="text-end">Tổng chi tiêu</th></tr></thead>
              <tbody>
                <tr v-for="k in kh.khachTiemNang" :key="k.id">
                  <td><div class="fw-semibold">{{ k.ten }}</div><div class="small text-muted">{{ k.soDienThoai || k.ma }}</div></td>
                  <td><span class="hang" :style="{ background: MAU_HANG[k.maHang] }">{{ k.tenHang }}</span></td>
                  <td class="text-center"><span class="so xanh">{{ k.soDon }}</span></td>
                  <td class="text-end fw-semibold">{{ vnd(k.tongChiTieu) }}</td>
                </tr>
                <tr v-if="!kh.khachTiemNang.length"><td colspan="4" class="text-center text-muted py-4">Chưa có khách mua trong khoảng này</td></tr>
              </tbody>
            </table></div>
          </div></div>
          <!-- bán chậm & tồn kho -->
          <div class="col-lg-6"><div class="card-x h-100">
            <div class="hd dark"><span><i class="bi bi-box-seam"></i> Bán chậm &amp; tồn kho</span><span class="tag">Bán ít nhất</span></div>
            <div class="bd p-0"><table class="table table-sm align-middle mb-0 bang" data-testid="tk-ban-cham">
              <thead><tr><th>Sản phẩm</th><th class="text-center">Đã bán</th><th class="text-center">Tồn</th><th class="text-end">Chưa bán</th></tr></thead>
              <tbody>
                <tr v-for="p in kh.banCham" :key="p.id">
                  <td>{{ p.ten }}</td>
                  <td class="text-center"><span class="so">{{ p.daBan }}</span></td>
                  <td class="text-center fw-semibold text-danger">{{ p.ton }}</td>
                  <td class="text-end small">{{ p.soNgayChuaBan == null ? 'Chưa từng bán' : p.soNgayChuaBan + ' ngày' }}</td>
                </tr>
                <tr v-if="!kh.banCham.length"><td colspan="4" class="text-center text-muted py-4">Không có sản phẩm tồn kho</td></tr>
              </tbody>
            </table></div>
          </div></div>
        </div>

        <div class="row g-3 mb-3">
          <div class="col-lg-6"><div class="card-x h-100">
            <div class="hd"><span><i class="bi bi-percent text-success"></i> ROI theo sản phẩm</span><span class="small text-muted">Lợi nhuận / giá vốn</span></div>
            <div class="bd"><div style="height:230px">
              <div v-if="!kh.roi.length" class="h-100 d-flex flex-column align-items-center justify-content-center text-muted small text-center px-3">
                <i class="bi bi-info-circle fs-4 mb-2"></i>Chưa có sản phẩm bán ra đủ giá nhập để tính ROI trong khoảng này.<br>Nhập "Giá nhập (vốn)" cho biến thể ở màn Sản phẩm.
              </div>
              <canvas v-else ref="roiEl"></canvas>
            </div></div>
          </div></div>
          <div class="col-lg-6"><div class="card-x h-100">
            <div class="hd"><span><i class="bi bi-bar-chart text-success"></i> Doanh thu theo danh mục</span><span class="small text-muted">Tiền hàng</span></div>
            <div class="bd"><div style="height:230px">
              <div v-if="!kh.theoDanhMuc.length" class="h-100 d-flex align-items-center justify-content-center text-muted small">Chưa có doanh thu trong khoảng này</div>
              <canvas v-else ref="catEl"></canvas>
            </div></div>
          </div></div>
        </div>
      </template>

      <!-- báo cáo kinh doanh (UC-AD-65) -->
      <BaoCaoKinhDoanh />
      <!-- sắp hết hàng theo tồn tối thiểu của từng biến thể (UC-AD-58) -->
      <SapHetCard />

      <!-- tồn kho (UC-AD-23) -->
      <div class="card-x mb-3">
        <div class="hd">
          <span><i class="bi bi-box-seam text-success"></i> Tồn kho
            <span v-if="soSapHet" class="badge text-bg-warning ms-1">{{ soSapHet }} biến thể sắp hết</span></span>
          <button class="btn btn-sm btn-green" :disabled="!tonHienThi.length" @click="xuatTonKho"><i class="bi bi-file-earmark-excel"></i> Xuất Excel</button>
        </div>
        <div class="bd">
          <div class="d-flex flex-wrap gap-2 align-items-center mb-2 small">
            <input class="form-control form-control-sm" style="max-width:220px" v-model="kwTon" placeholder="Tìm SKU / sản phẩm / size...">
            <label class="d-flex align-items-center gap-1">Sắp hết khi tồn ≤
              <input type="number" min="0" class="form-control form-control-sm" style="width:70px" v-model.number="nguong" @change="loadTonKho"></label>
            <label class="form-check-label d-flex align-items-center gap-1"><input type="checkbox" class="form-check-input" v-model="chiSapHet"> Chỉ hàng sắp hết</label>
          </div>
          <div v-if="tonLoi" class="text-muted small py-3 text-center">Không tải được báo cáo tồn kho.</div>
          <div v-else style="max-height:320px;overflow:auto">
            <table class="table table-sm align-middle mb-0">
              <thead><tr><th class="text-center">STT</th><th>SKU</th><th>Sản phẩm</th><th>Màu</th><th>Size</th><th class="text-end">Tồn</th><th class="text-end">Bán 30 ngày</th><th class="text-end">Giá trị tồn</th></tr></thead>
              <tbody>
                <tr v-for="(r, i) in tonDong" :key="r.idSanPhamChiTiet" :class="{ 'table-warning': r.sapHet }">
                  <td class="text-center">{{ tonBd + i + 1 }}</td><td class="small">{{ r.sku }}</td><td>{{ r.tenSanPham }}</td><td>{{ r.mauSac }}</td><td>{{ r.kichCo }}</td>
                  <td class="text-end fw-semibold">{{ r.soLuongTon }}<i v-if="r.sapHet" class="bi bi-exclamation-triangle-fill text-warning ms-1" title="Sắp hết"></i></td>
                  <td class="text-end">{{ r.daBan30Ngay }}</td><td class="text-end">{{ vnd(r.giaTriTon) }}</td>
                </tr>
                <tr v-if="!tonHienThi.length"><td colspan="8" class="text-center text-muted py-3">Không có biến thể phù hợp</td></tr>
              </tbody>
            </table>
          </div>
          <PhanTrang :trang="tonTrang" :so-muc="tonHienThi.length" :moi-trang="15" don-vi="biến thể" @doi="tonTrang = $event" />
        </div>
      </div>
    </div>

    <!-- so sánh 2 kỳ -->
    <AppModal :open="!!ss" title="So sánh doanh thu" @update:open="v => { if (!v) ss = null }">
      <div v-if="ss" data-testid="tk-ss-form">
        <label class="form-label small mb-1">So sánh theo</label>
        <select class="form-select form-select-sm mb-3" :value="ss.kieu" data-testid="tk-ss-kieu" @change="ssDoiKieu($event.target.value)">
          <option value="NGAY">Theo ngày</option><option value="THANG">Theo tháng</option><option value="QUY">Theo quý</option><option value="NAM">Theo năm</option>
        </select>
        <div v-if="ss.kieu === 'NGAY'" class="row g-2" data-testid="tk-ss-ngay">
          <div class="col-6">
            <label class="form-label small mb-1">Khoảng A</label>
            <input v-model="ss.a.tu" type="date" class="form-control form-control-sm mb-1" data-testid="tk-ss-a-tu">
            <input v-model="ss.a.den" type="date" class="form-control form-control-sm" data-testid="tk-ss-a-den">
            <div class="small text-muted mt-1">{{ soNgay(ss.a) > 0 ? soNgay(ss.a) + ' ngày' : '' }}</div>
          </div>
          <div class="col-6">
            <label class="form-label small mb-1">Khoảng B — từ ngày</label>
            <input v-model="ss.b.tu" type="date" class="form-control form-control-sm mb-1" data-testid="tk-ss-b-tu">
            <div v-if="ssB?.den && soNgay(ss.a) > 0" class="small text-muted" data-testid="tk-ss-b-den">đến {{ ssB.den.split('-').reverse().join('/') }} (cùng {{ soNgay(ss.a) }} ngày)</div>
          </div>
        </div>
        <div v-else class="row g-2">
          <div v-for="(ten, k) in { a: 'Kỳ A', b: 'Kỳ B' }" :key="k" class="col-6">
            <label class="form-label small mb-1">{{ ten }}</label>
            <template v-if="ss.kieu === 'THANG'">
              <input v-if="k === 'a'" v-model="ssThangA" type="month" class="form-control form-control-sm" data-testid="tk-ss-a">
              <input v-else v-model="ssThangB" type="month" class="form-control form-control-sm" data-testid="tk-ss-b">
            </template>
            <div v-else class="d-flex gap-1">
              <select v-if="ss.kieu === 'QUY'" v-model.number="ss[k].quy" class="form-select form-select-sm"><option v-for="q in 4" :key="q" :value="q">Q{{ q }}</option></select>
              <select v-model.number="ss[k].nam" class="form-select form-select-sm" :data-testid="'tk-ss-' + k"><option v-for="n in namChon" :key="n" :value="n">{{ n }}</option><option :value="Math.min(...namChon) - 1">{{ Math.min(...namChon) - 1 }}</option></select>
            </div>
          </div>
        </div>
        <div class="small text-muted mt-2"><i class="bi bi-lightbulb"></i> Biểu đồ sẽ vẽ 2 đường doanh thu: {{ tenKy(ss.a) }} (liền) và {{ tenKy(ssB) }} (nét đứt).</div>
      </div>
      <template #footer>
        <button class="btn btn-secondary btn-sm" @click="ss = null">Hủy</button>
        <button class="btn btn-primary btn-sm" data-testid="tk-ss-ap-dung" @click="apDungSoSanh">So sánh</button>
      </template>
    </AppModal>
  </AppShell>
</template>

<style scoped>
.viz { --brand:#0F52BA; --good:#0ca30c; }
.card-x { background:#fff; border:1px solid #e9edf2; border-radius:12px; box-shadow:0 1px 2px rgba(16,24,40,.05); overflow:hidden; }
.card-x .hd { padding:12px 16px; border-bottom:1px solid #eef1f4; font-weight:700; font-size:14px; display:flex; justify-content:space-between; align-items:center; }
.card-x .hd.dark { background:var(--brand); color:#fff; border-bottom:0; }
.card-x .hd .tag { background:#fff; color:var(--brand); font-size:11px; font-weight:700; padding:2px 8px; border-radius:6px; }
.card-x .bd { padding:14px 16px; }
.ky { border-top:4px solid var(--brand); }
.ky .lbl { color:#6b7280; font-size:12px; font-weight:600; text-transform:uppercase; letter-spacing:.3px; }
.ky .val { font-size:clamp(18px, 1.6vw, 24px); white-space:nowrap; font-weight:800; color:#1f2933; font-variant-numeric:tabular-nums; }
.ky .ic { width:38px; height:38px; border-radius:10px; background:#E8F0FC; color:var(--brand); display:flex; align-items:center; justify-content:center; font-size:18px; }
.mini { flex:1; border-radius:8px; padding:4px 8px; font-size:11px; display:flex; flex-direction:column; }
.mini b { font-size:15px; }
.mini.ht { background:#ECFDF3; color:#05603A; } .mini.huy { background:#FEF3F2; color:#B42318; } .mini.xl { background:#EFF5FF; color:#1D4ED8; }
.btn-green { background:var(--brand); color:#fff; } .btn-green:hover { background:#0C4399; color:#fff; }
.legend { display:flex; gap:14px; font-size:12px; color:#52514e; }
.legend i { width:10px; height:10px; border-radius:2px; display:inline-block; margin-right:5px; vertical-align:middle; }
.bang thead th { font-size:12px; color:#52514e; background:#F7F9FC; padding:8px 12px; }
.bang td { padding:8px 12px; font-size:13px; }
.rank { display:inline-block; min-width:28px; text-align:center; border-radius:6px; background:#eef1f4; color:#556; font-weight:700; font-size:11px; padding:1px 4px; margin-right:6px; }
.rank.vang { background:#D4A017; color:#fff; } .rank.bac { background:#8A9BA8; color:#fff; } .rank.dong { background:#B87333; color:#fff; }
.so { display:inline-block; min-width:26px; border:1px solid #e4e7ec; border-radius:6px; font-size:12px; padding:0 6px; }
.so.xanh { border-color:#A6E9C1; background:#ECFDF3; color:#05603A; }
.hang { color:#fff; font-size:11px; font-weight:600; padding:2px 8px; border-radius:10px; }
.tien-do { height:8px; border-radius:999px; background:#eef1f4; overflow:hidden; }
.tien-do > span { display:block; height:100%; background:var(--brand); }
.dong-tt { display:flex; align-items:center; gap:10px; padding:6px 0; border-bottom:1px solid #f2f4f7; font-size:13px; }
.ic-tt { width:24px; height:24px; border-radius:50%; display:inline-flex; align-items:center; justify-content:center; font-size:12px; }
.tone-warning { background:#FFFAEB; color:#B54708; } .tone-info { background:#EFF5FF; color:#1D4ED8; } .tone-success { background:#ECFDF3; color:#05603A; }
.tone-danger { background:#FEF3F2; color:#B42318; } .tone-secondary { background:#F2F4F7; color:#475467; }
.up-pill { color:var(--good); font-weight:700; font-size:12px; }
</style>
