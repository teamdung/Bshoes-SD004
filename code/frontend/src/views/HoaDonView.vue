<script setup>
import { ref, reactive } from 'vue'
import ThanhCa from '../components/ca/ThanhCa.vue'
import QuayThuongQuay from '../components/vong-quay/QuayThuongQuay.vue'
import { useRouter } from 'vue-router'
import ConfirmDialog from '../components/ui/ConfirmDialog.vue'
import AppShell from '../components/layout/AppShell.vue'
import PageHeader from '../components/ui/PageHeader.vue'
import AppButton from '../components/ui/AppButton.vue'
import QrScanner from '../components/ui/QrScanner.vue'
import DemoDataBanner from '../components/ui/DemoDataBanner.vue'
import { useHoaDon } from '../composables/useHoaDon'
import { useToast } from '../composables/useToast'
import { vnd } from '../utils/format'
import { khachHangApi } from '../api/khachHang'
import { printReceipt as printReceiptDoc } from '../utils/receipt'
import { downloadJson, stamp } from '../utils/csv'
import { xuLyTaoHoaDon, ketQuaTaoHoaDon, tenDon, TOI_DA_DON_MO, cauXacNhanThanhToan } from '../utils/banTaiQuay'
import BangThanhToan from '../components/ban-hang/BangThanhToan.vue'
import QrChuyenKhoan from '../components/ban-hang/QrChuyenKhoan.vue'
import HopThoaiQuay from '../components/ban-hang/HopThoaiQuay.vue'

// The "Thuộc tính sản phẩm" tab has no panel behind it yet — flip to true once one
// exists (the button is hidden, `leftTab` stays wired up).
const SHOW_THUOC_TINH_TAB = false

// `pos`: cùng trạng thái, gói reactive để truyền xuống BangThanhToan (ref tự mở trong template con)
const posState = useHoaDon()
const pos = reactive(posState)
const {
  sanPham, khachHangOptions, voucherOptions, hinhThucOptions, isDemo, load,
  loadKhachHang, chonKhachVangLai,
  keyword, ketQua, leftTab,
  hoaDons, activeId, active, createHoaDon, switchHoaDon, removeHoaDon,
  tongHoaDonHomNay, tongTienHomNay,
  gio, selectedLineId, selectedLine, selectLine,
  addLine, removeLine, inc, dec, clampLine, hoanTra, scanAdd,
  bienTheOptions, doiBienThe, locTheoTen, xoaLoc,
  soLuong, tamTinh, giamGia, phiShip, baoGiaShip, phaiTra, tienThua,
  diemKhach, toiDaDiem, diemDung, tienDiem,
  thanhToan, checkout, hangVCChon,
} = posState
const { notify } = useToast()
const router = useRouter()

// ---- xuất / nhập JSON danh mục sản phẩm bán tại quầy ----
function xuatJsonSanPham() {
  if (!sanPham.value.length) { notify('Không có sản phẩm nào để xuất', 'warning'); return }
  const ok = downloadJson(`pos-san-pham-${stamp()}.json`, {
    exportedAt: new Date().toISOString(),
    count: sanPham.value.length,
    sanPham: sanPham.value,
  })
  notify(ok ? `Đã xuất ${sanPham.value.length} sản phẩm` : 'Không xuất được file', ok ? 'success' : 'warning')
}

const jsonInput = ref(null)
function triggerNhapJson() { jsonInput.value?.click() }

// Adds cart lines from a JSON list of { ma, soLuong }. Each code is resolved
// against the live catalogue, so an import can never invent stock that is not
// really there.
async function nhapJsonSanPham(ev) {
  const file = ev.target.files?.[0]
  if (!file) return
  ev.target.value = ''

  let items
  try {
    const parsed = JSON.parse(await file.text())
    items = Array.isArray(parsed) ? parsed : parsed?.sanPham
  } catch (e) {
    notify('File JSON không hợp lệ', 'warning')
    return
  }
  if (!Array.isArray(items) || !items.length) { notify('File JSON không có sản phẩm nào', 'warning'); return }

  let ok = 0
  const loi = []
  for (const [i, item] of items.entries()) {
    const ma = String(item?.ma ?? '').trim()
    const p = sanPham.value.find(x => String(x.ma) === ma || String(x.id) === ma)
    if (!p) { loi.push(`mục ${i + 1}: không tìm thấy mã ${ma || '(trống)'}`); continue }
    if (p.ton <= 0) { loi.push(`mục ${i + 1}: ${p.ten} đã hết hàng`); continue }
    const lan = Math.max(1, Number(item?.soLuong) || 1)
    try {
      for (let n = 0; n < lan; n++) await addLine(p)
      ok++
    } catch (e) {
      loi.push(`mục ${i + 1} (${p.ten}): ${e?.response?.data?.message || e?.message || 'lỗi'}`)
    }
  }
  if (ok) notify(`Đã thêm ${ok}/${items.length} dòng hàng từ file`, 'success')
  if (loi.length) notify(`${loi.length} mục lỗi — ${loi.slice(0, 3).join('; ')}`, 'warning')
}

const showScanner = ref(false)
async function onScan(text) {
  const r = await scanAdd(text)
  if (r.ok) { notify('Đã thêm: ' + r.ten, 'success'); return }
  if (r.reason === 'out_of_stock') { notify(`${r.ten} đã hết hàng`, 'warning'); return }
  if (r.reason === 'error') { notify(r.message || 'Không thể thêm sản phẩm', 'danger'); return }
  notify('Không tìm thấy mã: ' + text, 'warning')   // reason === 'not_found'
}

// ---- manual code entry ----
const showManual = ref(false)
const manualCode = ref('')
function openManual() { manualCode.value = ''; showManual.value = true }
async function confirmManual() {
  const code = manualCode.value.trim()
  if (!code) return
  await onScan(code)            // reuse the same lookup+add+toast path as scanning
  showManual.value = false
}

// ---- member lookup by phone ----
async function timHoiVien() {
  const q = (active.value.memberCode || '').trim()
  if (!q) { notify('Nhập SĐT hội viên', 'warning'); return }
  try {
    const list = await khachHangApi.search(q)
    const kh = (list || []).find(k => (k.sdt || '') === q) || (list || [])[0]
    if (!kh) { notify('Không tìm thấy hội viên với SĐT: ' + q, 'warning'); return }
    active.value.khachHang = kh.ten
    active.value.idKhachHang = kh.id
    active.value.khachType = 'hoivien'
    active.value.sdt = kh.sdt
    notify('Đã gán khách: ' + kh.ten, 'success')
  } catch (e) {
    notify('Không tra cứu được hội viên (backend offline?)', 'warning')
  }
}

// Adding a product narrows DANH SÁCH SẢN PHẨM to that product's name, so every
// other biến thể (màu / kích thước) of the same shoe is on screen ready to add too.
async function themVaLoc(p) {
  try {
    await addLine(p)
    locTheoTen(p.ten)
  } catch (e) {
    notify(e?.response?.data?.message || e?.message || 'Không thêm được sản phẩm', 'danger')
  }
}

// Swap a cart line to another available variant of the same product.
async function onDoiBienThe(l, ev) {
  const r = await doiBienThe(l, ev.target.value)
  if (!r.ok) {
    notify(r.message || 'Không đổi được biến thể', 'warning')
    ev.target.value = l.spId          // put the select back on the line's real variant
  }
}

function needLine(action) {
  if (!selectedLine.value) { notify('Chọn một dòng trong giỏ hàng trước', 'warning'); return false }
  return true
}
// setQty/inc/dec/clampLine resolve to { ok, message } — never silently swallow a
// backend rejection (e.g. "not enough stock"); the cart itself is already re-synced
// from server truth by the composable, this just surfaces the message.
async function bumpQty(fn, l) {
  const r = await fn(l)
  if (r && r.ok === false) notify(r.message || 'Không thể cập nhật số lượng', 'danger')
}
function tangSL() { if (needLine()) bumpQty(inc, selectedLine.value) }
function giamSL() { if (needLine()) bumpQty(dec, selectedLine.value) }
function boSanPham() { if (needLine()) removeLine(selectedLine.value) }
async function hoanTraLine() {
  if (!needLine()) return
  const l = selectedLine.value
  if (!confirm(`Hoàn trả ${l.soLuong} × ${l.ten} về kho?`)) return
  const r = await hoanTra(l)
  if (r.ok) notify(`Đã hoàn trả ${r.soLuong} × ${r.ten} về kho`, 'success')
  else notify(r.message, 'danger')
}

// ---- payment (cash validation + VietQR for transfer + combined) ----
const showQR = ref(false)
const qrAmount = ref(0)
const qrLabel = ref('')

// ---- UC-AD-32 / #194: một nút "Thanh toán (hình thức)" cho cả bán tại quầy lẫn giao hàng tận nơi ----
async function taoHoaDon() {
  if (gio.value.length === 0) { notify('Giỏ hàng trống', 'warning'); return }
  const a = active.value
  // UC-AD-91: đơn giao phải có tỉnh / phường, số nhà và một hãng giao được tới đó
  if (a.giaoHang) {
    if (!a.maTinh || !a.maPhuong) { notify('Chọn tỉnh / thành phố và phường / xã giao hàng.', 'warning'); return }
    if (!String(a.duongGiao || '').trim()) { notify('Nhập số nhà, tên đường giao hàng.', 'warning'); return }
    if (!hangVCChon.value) { notify('Chọn hãng vận chuyển giao được tới địa chỉ này.', 'warning'); return }
  }
  const r = xuLyTaoHoaDon({
    giaoHang: a.giaoHang, nguoiNhan: a.nguoiNhan, sdtNhan: a.sdtNhan, diaChi: a.diaChi,
    hinhThuc: a.hinhThuc, phaiTra: phaiTra.value, khachDua: a.khachDua,
  })
  if (r.loi) { notify(r.loi, 'warning'); return }
  if (r.khachDua != null) a.khachDua = r.khachDua
  // #194: hỏi xác nhận trước khi thu tiền
  choXacNhan.value = { r, cau: cauXacNhanThanhToan(a.hinhThuc, a.ma) }
}
// #194: hộp "Xác nhận thanh toán" — Xác nhận → (chuyển khoản: hiện QR) → thanh toán → mở chi tiết hóa đơn
const choXacNhan = ref(null)
async function xacNhanThanhToan() {
  const r = choXacNhan.value?.r
  choXacNhan.value = null
  if (!r) return
  if (r.buoc === 'qr') {
    qrAmount.value = r.soTien
    qrLabel.value = r.nhan
    showQR.value = true
    return
  }
  await doCheckout()
}
async function confirmQR() { showQR.value = false; await doCheckout() }

// Double-submit guard: disables "Thanh toán" for the duration of a checkout.
const paying = ref(false)
// Kết quả lần tạo gần nhất: tại quầy → đã vào Lịch sử; giao hàng → đã sang Đơn giao hàng.
const vuaTao = ref(null)
async function doCheckout() {
  if (paying.value) return
  paying.value = true
  try {
    const snapshot = buildReceipt(true)   // capture cart/amounts before checkout can shift `active`
    const giao = !!active.value.giaoHang
    vuaTao.value = null
    const r = await checkout()
    if (r.ok) {
      // Success: honest confirmation — paid, printed, and the invoice is gone from
      // the open-order queue (checkout() already refreshed it via loadQueue()).
      const kq = ketQuaTaoHoaDon(r.invoice?.ma || snapshot.ma, giao)
      notify(kq.text, 'success')
      // #194: mở trang Chi tiết hóa đơn vừa thanh toán (in / xuất hóa đơn ở đó); không có id thì hiện link như cũ
      if (r.invoice?.id) router.push({ name: 'hoa-don-chi-tiet', params: { id: r.invoice.id } })
      else vuaTao.value = kq
    } else {
      // Failure: no fake success — surface the real error, keep the cart/queue
      // untouched so the cashier can fix the issue (stock/voucher/etc.) and retry.
      const msg = r.error?.response?.data?.message || r.error?.message || 'Không thể thanh toán — vui lòng thử lại'
      notify(`Thanh toán ${tenDon(snapshot)} thất bại: ${msg}`, 'danger')
    }
  } finally {
    paying.value = false
  }
}
function huy() {
  if (confirm(`Huỷ ${active.value.ma ? 'hoá đơn ' + active.value.ma : 'đơn mới này'}?`)) removeHoaDon(active.value.id)
}

// ---- quick add customer at the counter ----
const showAddKH = ref(false)
const newKH = ref({ ten: '', sdt: '', diaChi: '', email: '', gioiTinh: 'Nam' })
function openAddKH() { newKH.value = { ten: '', sdt: '', diaChi: '', email: '', gioiTinh: 'Nam' }; showAddKH.value = true }
async function saveKH() {
  if (!newKH.value.ten) { notify('Nhập tên khách hàng', 'warning'); return }
  try {
    const kh = await khachHangApi.create({ ...newKH.value })
    active.value.khachHang = kh?.ten || newKH.value.ten
    active.value.idKhachHang = kh?.id || null
    active.value.khachType = 'hoivien'
    if (kh?.sdt || newKH.value.sdt) active.value.sdt = kh?.sdt || newKH.value.sdt
    await loadKhachHang()          // the new row must appear in the dropdown too
    notify('Đã thêm khách hàng: ' + (kh?.ten || newKH.value.ten), 'success')
  } catch (e) {
    active.value.khachHang = newKH.value.ten
    notify('Lưu khách offline — gán tạm vào hóa đơn', 'warning')
  }
  showAddKH.value = false
}

// ---- receipt / print ----
// Maps the POS cart (`gio`) + active invoice into the normalized receipt shape
// consumed by utils/receipt.js (shared with LichSuView.vue / DonHangView.vue).
function buildReceipt(paid) {
  return {
    ma: active.value.ma,
    ngay: new Date().toLocaleString('vi-VN'),
    khach: active.value.khachHang || 'Khách lẻ',
    hinhThuc: active.value.hinhThuc,
    paid,
    items: gio.value.map(l => ({
      ten: l.ten,
      mota: [l.mau, l.size].filter(Boolean).join(' / ') || undefined,
      soLuong: l.soLuong,
      donGia: l.gia,
      thanhTien: l.gia * l.soLuong,
    })),
    tamTinh: tamTinh.value, giamGia: giamGia.value, phiShip: phiShip.value,
    phaiTra: phaiTra.value, khachDua: Number(active.value.khachDua) || 0, tienThua: tienThua.value,
  }
}
function printReceipt(data) {
  if (!data || !data.items.length) { notify('Giỏ hàng trống, không có gì để in', 'warning'); return }
  const ok = printReceiptDoc(data)
  if (!ok) notify('In hoá đơn thất bại — vui lòng thử lại', 'danger')
}
function inTamTinh() { printReceipt(buildReceipt(false)) }
// "+ Đơn mới": mở thêm một giỏ trống (trước đây nút này tên "Tạo hóa đơn" dễ nhầm là chốt đơn).
function donMoi() {
  // UC-AD-89: mỗi thu ngân tối đa 5 đơn cùng lúc — báo ngay, không mở thêm tab
  if (hoaDons.value.length >= TOI_DA_DON_MO) {
    notify(`Mỗi thu ngân chỉ mở tối đa ${TOI_DA_DON_MO} đơn cùng lúc — hãy thanh toán hoặc hủy bớt đơn.`, 'warning')
    return
  }
  const hd = createHoaDon()
  vuaTao.value = null
  notify('Đã mở thêm một đơn mới', 'success')
}
</script>

<template>
  <AppShell>
    <DemoDataBanner v-if="isDemo" what="danh mục sản phẩm bán tại quầy" @retry="load" />
    <PageHeader title="Bán hàng tại quầy">
      <template #actions><QuayThuongQuay /></template>   <!-- #230 -->
    </PageHeader>
    <ThanhCa gon />   <!-- #226: mở ca / chốt ca — nhân viên bán hàng phải mở ca mới bán được -->

    <div class="pos-grid" data-khong-enter>   <!-- #235: quầy dùng Enter để quét / nhập mã; thanh toán không ăn Enter -->
      <!-- ================= LEFT COLUMN (section_1) ================= -->
      <div class="pos-left">
        <!-- left content tabs -->
        <div class="pos-toptabs">
          <button class="pos-toptab" :class="{ active: leftTab === 'chitiet' }" @click="leftTab = 'chitiet'">Thông tin chi tiết</button>
          <!-- "Thuộc tính sản phẩm" hidden until it has a panel to switch to — it
               currently only flips `leftTab`, which nothing renders on. -->
          <button v-if="SHOW_THUOC_TINH_TAB" class="pos-toptab" :class="{ active: leftTab === 'thuoctinh' }" @click="leftTab = 'thuoctinh'">Thuộc tính sản phẩm</button>
        </div>

        <!-- Danh sách sản phẩm -->
        <section class="card pos-panel">
          <header class="pos-panel-head">
            <h6 class="pos-title">DANH SÁCH SẢN PHẨM</h6>
            <div class="d-flex align-items-center gap-2">
              <div class="input-group input-group-sm pos-search">
                <span class="input-group-text bg-white"><i class="bi bi-search"></i></span>
                <input class="form-control" v-model="keyword" placeholder="Tìm theo tên / mã / màu" />
                <button v-if="keyword" class="btn btn-outline-secondary" title="Bỏ lọc — xem lại toàn bộ sản phẩm" @click="xoaLoc">
                  <i class="bi bi-x-lg"></i>
                </button>
              </div>
              <AppButton size="sm" variant="primary" icon="qr-code-scan" @click="showScanner = true">Quét QR</AppButton>
            </div>
          </header>
          <div class="table-scroll" style="height: 210px">
            <table class="table table-sm table-hover align-middle pos-table mb-0">
              <thead>
                <tr>
                  <th class="text-center">STT</th><th>Mã SP</th><th>Tên sp</th>
                  <th>Màu sắc</th><th>Kích thước</th><th class="text-end">Tồn kho</th><th></th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="(p, i) in ketQua" :key="p.id" @dblclick="themVaLoc(p)">
                  <td class="text-center">{{ i + 1 }}</td>
                  <td>{{ p.ma }}</td>
                  <td class="fw-medium">
                    <div class="d-flex align-items-center gap-2">
                      <img v-if="p.imageUrl" :src="p.imageUrl" alt="" style="width:40px;height:40px;object-fit:contain;background:#f5f7fa;border-radius:6px" @error="e => e.target.style.display='none'" />
                      <span>{{ p.ten }}</span>
                      <span v-if="p.chuongTrinh" class="badge text-bg-danger" :title="`${p.chuongTrinh} — giá gốc ${vnd(p.giaGoc)}`">KM {{ vnd(p.gia) }}</span>
                    </div>
                  </td>
                  <td>{{ p.mau }}</td>
                  <td>{{ p.size }}</td>
                  <td class="text-end">{{ p.ton }}</td>
                  <td class="text-end">
                    <button class="btn btn-sm btn-primary py-0 px-2" :disabled="p.ton === 0" title="Thêm vào giỏ" @click="themVaLoc(p)">
                      <i class="bi bi-plus-lg"></i>
                    </button>
                  </td>
                </tr>
                <tr v-if="ketQua.length === 0"><td colspan="7" class="text-center text-muted py-3">Không tìm thấy sản phẩm</td></tr>
              </tbody>
            </table>
          </div>
        </section>

        <!-- Giỏ hàng -->
        <section class="card pos-panel">
          <header class="pos-panel-head">
            <h6 class="pos-title">GIỎ HÀNG</h6>
            <span class="text-muted small">Số lượng: <b>{{ soLuong }}</b> • Tạm tính: <b>{{ vnd(tamTinh) }}</b></span>
          </header>
          <div class="table-scroll" style="height: 190px">
            <table class="table table-sm align-middle pos-table mb-0">
              <thead>
                <tr>
                  <th class="text-center">STT</th><th>Mã SP</th><th>Tên sp</th><th>Biến thể</th>
                  <th class="text-center">Số lượng</th><th class="text-end">Đơn giá</th>
                  <th class="text-end">Giảm giá</th><th class="text-end">Thành tiền</th><th>Trạng thái</th><th></th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="(l, i) in gio" :key="l.id"
                    :class="{ 'row-selected': l.id === selectedLineId, 'row-return': l.trangThai === 'Hoàn trả' }"
                    @click="selectLine(l)">
                  <td class="text-center">{{ i + 1 }}</td>
                  <td>{{ l.ma }}</td>
                  <td class="fw-medium">{{ l.ten }}</td>
                  <td>
                    <!-- Quick variant swap: only biến thể of the SAME sản phẩm that
                         are still in stock (plus this line's own, always shown). -->
                    <select class="form-select form-select-sm bien-the"
                            :value="l.spId" @click.stop @change="onDoiBienThe(l, $event)">
                      <option v-for="o in bienTheOptions(l)" :key="o.value" :value="o.value">{{ o.label }}</option>
                    </select>
                  </td>
                  <td>
                    <div class="stepper">
                      <button class="btn btn-sm btn-outline-danger" @click.stop="bumpQty(dec, l)">−</button>
                      <input type="number" min="1" :max="l.ton" class="form-control form-control-sm text-center"
                             v-model.number="l.soLuong" @change="bumpQty(clampLine, l)" @click.stop>
                      <button class="btn btn-sm btn-outline-primary" @click.stop="bumpQty(inc, l)">+</button>
                    </div>
                  </td>
                  <td class="text-end">{{ vnd(l.gia) }}</td>
                  <td class="text-end">{{ vnd(0) }}</td>
                  <td class="text-end fw-medium">{{ vnd(l.gia * l.soLuong) }}</td>
                  <td>{{ l.trangThai }}</td>
                  <td class="text-end"><button class="btn btn-sm btn-outline-danger py-0 px-1" title="Xoá" @click.stop="removeLine(l)"><i class="bi bi-x"></i></button></td>
                </tr>
                <tr v-if="gio.length === 0"><td colspan="10" class="text-center text-muted py-4">Giỏ hàng trống — chọn sản phẩm bên trên</td></tr>
              </tbody>
            </table>
          </div>
          <footer class="pos-cart-actions">
            <button class="btn btn-sm btn-outline-secondary" @click="openManual">Nhập tay</button>
            <button class="btn btn-sm btn-outline-secondary" @click="showScanner = true">Nhập mã</button>
            <button class="btn btn-sm btn-outline-secondary" @click="tangSL">Tăng số lượng</button>
            <button class="btn btn-sm btn-outline-danger" @click="giamSL">Giảm số lượng</button>
            <button class="btn btn-sm btn-outline-danger" @click="boSanPham">Bỏ sản phẩm</button>
            <button class="btn btn-sm btn-outline-danger" @click="hoanTraLine">Hoàn trả</button>
          </footer>
        </section>

        <!-- Danh sách hóa đơn (invoice queue) -->
        <section class="card pos-panel">
          <header class="pos-panel-head">
            <h6 class="pos-title">ĐƠN ĐANG MỞ <span class="small fw-normal" :class="hoaDons.length >= TOI_DA_DON_MO ? 'text-danger' : 'text-muted'" data-testid="so-don-mo">{{ hoaDons.length }}/{{ TOI_DA_DON_MO }}</span></h6>
            <button class="btn btn-sm btn-primary" :title="hoaDons.length >= TOI_DA_DON_MO ? `Đã mở đủ ${TOI_DA_DON_MO} đơn` : 'Mở thêm đơn'" @click="donMoi"><i class="bi bi-plus-lg"></i> Đơn mới</button>
          </header>
          <div class="table-scroll" style="height: 150px">
            <table class="table table-sm table-hover align-middle pos-table mb-0">
              <thead>
                <tr>
                  <th class="text-center">STT</th><th>Mã hóa đơn</th><th>Tên nhân viên</th><th>Tên KH</th>
                  <th>Trạng Thái</th><th>Trạng Thái hàng</th><th>Ngày tạo</th><th></th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="(h, i) in hoaDons" :key="h.id"
                    :class="{ 'row-active': h.id === activeId }" @click="switchHoaDon(h.id)">
                  <td class="text-center">{{ i + 1 }}</td>
                  <td class="fw-medium" :class="{ 'text-muted fst-italic': !h.ma }">{{ tenDon(h) }}</td>
                  <td>{{ h.nhanVien }}</td>
                  <td>{{ h.khachHang }}</td>
                  <td>{{ h.trangThai }}</td>
                  <td>{{ h.trangThaiHang }}</td>
                  <td>{{ h.ngayTao }}</td>
                  <td class="text-end"><button class="btn btn-sm btn-outline-danger py-0 px-1" title="Đóng" @click.stop="removeHoaDon(h.id)"><i class="bi bi-x"></i></button></td>
                </tr>
              </tbody>
            </table>
          </div>
          <footer class="pos-queue-foot">
            <span class="text-muted">Tổng hóa đơn hôm nay:</span>
            <span class="fw-semibold">{{ tongHoaDonHomNay }}</span>
            <span class="fw-bold" style="color: var(--c-primary)">{{ vnd(tongTienHomNay) }}</span>
          </footer>
        </section>
      </div>

      <!-- ================= RIGHT COLUMN: một bảng Thanh toán (UC-AD-32) ================= -->
      <BangThanhToan :pos="pos" :vua-tao="vuaTao" :paying="paying" @xuat-json="xuatJsonSanPham" @nhap-json="triggerNhapJson"
                     @tim-hoi-vien="timHoiVien" @them-khach="openAddKH" @tao-hoa-don="taoHoaDon" @in-tam-tinh="inTamTinh" @huy="huy" />
    </div>

    <QrScanner v-model:open="showScanner" @detected="onScan" />

    <!-- #194: xác nhận thanh toán -->
    <!-- #235: xác nhận thanh toán không bấm bằng Enter (tránh chốt nhầm) -->
    <ConfirmDialog data-khong-enter :open="!!choXacNhan" title="Xác nhận thanh toán" :message="choXacNhan?.cau || ''"
                   confirm-text="Xác nhận" confirm-variant="success"
                   @update:open="v => { if (!v) choXacNhan = null }" @confirm="xacNhanThanhToan" />

    <!-- VietQR bank-transfer modal -->
    <QrChuyenKhoan v-model:open="showQR" :so-tien="qrAmount" :nhan="qrLabel" :ma-don="active.ma" :id-hoa-don="active.serverId" @xac-nhan="confirmQR" />

    <!-- Manual code entry modal -->
    <HopThoaiQuay v-model:open="showManual">
      <h5 class="mb-3">Nhập mã sản phẩm</h5>
      <div class="mb-3">
        <label class="form-label small mb-1">Mã / Serial</label>
        <input class="form-control" v-model="manualCode" placeholder="Nhập mã sản phẩm..." data-enter-rieng @keyup.enter="confirmManual" autofocus>
      </div>
      <div class="d-flex gap-2">
        <button class="btn btn-outline-secondary flex-fill" @click="showManual = false">Đóng</button>
        <button class="btn btn-primary flex-fill" @click="confirmManual">Thêm</button>
      </div>
    </HopThoaiQuay>

    <!-- Quick add-customer modal -->
    <HopThoaiQuay v-model:open="showAddKH">
      <h5 class="mb-3">Thêm khách hàng mới</h5>
      <div class="mb-2"><label class="form-label small mb-1">Tên khách hàng *</label><input class="form-control form-control-sm" v-model="newKH.ten"></div>
      <div class="row g-2 mb-2">
        <div class="col-7"><label class="form-label small mb-1">SĐT</label><input class="form-control form-control-sm" v-model="newKH.sdt"></div>
        <div class="col-5"><label class="form-label small mb-1">Giới tính</label>
          <select class="form-select form-select-sm" v-model="newKH.gioiTinh"><option>Nam</option><option>Nữ</option></select></div>
      </div>
      <div class="mb-2"><label class="form-label small mb-1">Email</label><input class="form-control form-control-sm" v-model="newKH.email"></div>
      <div class="mb-3"><label class="form-label small mb-1">Địa chỉ</label><input class="form-control form-control-sm" v-model="newKH.diaChi"></div>
      <div class="d-flex gap-2">
        <button class="btn btn-outline-secondary flex-fill" @click="showAddKH = false">Huỷ</button>
        <button class="btn btn-primary flex-fill" @click="saveKH">Lưu &amp; gán</button>
      </div>
    </HopThoaiQuay>
    <input ref="jsonInput" type="file" accept=".json,application/json" class="d-none" @change="nhapJsonSanPham">
  </AppShell>
</template>

<style scoped>
.pos-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 400px;
  gap: 16px;
  align-items: start;          /* the right panel no longer scales with the cart */
}
.pos-left { display: flex; flex-direction: column; gap: 14px; min-width: 0; }

/* ---- tab strips ---- */
.pos-toptabs { display: flex; gap: 4px; }
.pos-toptab {
  padding: 6px 16px;
  border: 1px solid var(--c-border);
  border-bottom: none;
  border-radius: var(--radius-sm) var(--radius-sm) 0 0;
  background: #eef1f4;
  color: var(--c-text-muted);
  font-weight: 500;
  font-size: 14px;
  cursor: pointer;
}
.pos-toptab.active { background: var(--c-surface); color: var(--c-text); }

/* ---- panels ---- */
.pos-panel { padding: 10px 12px; }
.pos-panel-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 8px; }
.pos-title { margin: 0; font-weight: 700; letter-spacing: .3px; color: var(--c-text); }
.pos-search { max-width: 280px; }

/* fixed-height scroll areas: adding rows never grows the panel */
.table-scroll { overflow: auto; border: 1px solid var(--c-border); border-radius: var(--radius-sm); }
.pos-table { min-width: 560px; }
.pos-table thead th {
  position: sticky; top: 0; z-index: 1;
  background: var(--c-primary); color: #fff;
  font-weight: 600; font-size: 12px; white-space: nowrap;
}
.pos-table tbody td { font-size: 13px; }
.row-selected > td { background: var(--c-primary-subtle); }
.row-return > td { background: var(--c-danger-subtle); }
.row-active > td { background: var(--c-primary); color: #fff; cursor: pointer; }
.pos-table tbody tr { cursor: pointer; }

/* stepper inside cart */
.stepper { display: inline-flex; align-items: center; gap: 4px; }
.stepper input { width: 52px; }
.bien-the { min-width: 130px; font-size: 12.5px; }
.stepper .btn { line-height: 1; padding: 0 7px; }

.pos-cart-actions, .pos-queue-foot { display: flex; flex-wrap: wrap; gap: 6px; margin-top: 8px; }
.pos-queue-foot { justify-content: space-between; align-items: center; padding-top: 6px; }

@media (max-width: 992px) {
  .pos-grid { grid-template-columns: 1fr; }
}
</style>
