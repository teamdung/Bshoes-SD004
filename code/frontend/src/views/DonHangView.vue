<script setup>
// Theo dõi đơn hàng / giao hàng — lists orders by status (bộ mã CSDL mới 0–4) and
// advances them: xác nhận → đang giao → hoàn thành, hủy, hoặc trả hàng (hoàn kho).
import { ref, computed, onMounted, onUnmounted } from 'vue'
import AppShell from '../components/layout/AppShell.vue'
import PageHeader from '../components/ui/PageHeader.vue'
import PhanTrang from '../components/ui/PhanTrang.vue'
import { usePhanTrang } from '../composables/usePhanTrang'
import AddKhachHangModal from '../components/ui/AddKhachHangModal.vue'
import AppModal from '../components/ui/AppModal.vue'
import { LY_DO_GIAO_THAT_BAI, loiGiaoThatBai, seChuyenHoanHang, homNay, hanXacNhanCod } from '../utils/giaoHang'
import { hoaDonApi } from '../api/hoaDon'
import { useToast } from '../composables/useToast'
import { useAuth } from '../composables/useAuth'
import { useDoiSoat } from '../composables/useDoiSoat'
import { vnd, ngayGio } from '../utils/format'
import { TEN_HANG_VC } from '../utils/vanChuyen'
import { printReceipt, printHtml } from '../utils/receipt'
import { chayHangLoat, moTaKetQua, phieuGiaoHtml } from '../utils/donGiao'
import { BrowserQRCodeSvgWriter } from '@zxing/browser'
import { TT, trangThaiTone, thaoTac, laHoaDonChoQuay, choHoanTien } from '../utils/hoaDonTrangThai'
import { trangThaiThanhToan } from '../utils/thanhToan'

const { notify } = useToast()
const { user } = useAuth()
const rows = ref([])
const kw = ref('')
const tab = ref('all')
const sel = ref(null)
// #161: đơn COD quá hạn tự hoàn thành mà chưa thu tiền
const { ds: doiSoat, taiLai: taiLaiDoiSoat } = useDoiSoat()
const idDoiSoat = computed(() => new Set(doiSoat.value.map(d => d.id)))

const tabs = [
  { key: 'all', label: 'Tất cả', codes: null },
  { key: 'cho', label: 'Chờ xác nhận', codes: [TT.CHO_XAC_NHAN] },
  { key: 'xn', label: 'Đã xác nhận', codes: [TT.DA_XAC_NHAN] },
  { key: 'giao', label: 'Đang giao', codes: [TT.DANG_GIAO] },
  { key: 'doisoat', label: 'Cần đối soát', loc: r => idDoiSoat.value.has(r.id) },
  { key: 'ht', label: 'Hoàn thành', codes: [TT.HOAN_THANH] },
  { key: 'huy', label: 'Đã hủy', codes: [TT.DA_HUY] },
  { key: 'dhh', label: 'Đang hoàn hàng', codes: [TT.DANG_HOAN_HANG] },   // #164
  { key: 'ddh', label: 'Đã hoàn hàng', codes: [TT.DA_HOAN_HANG] },
  { key: 'chlay', label: 'Chờ khách lấy', codes: [TT.CHO_KHACH_LAY] },   // #165
]
const khop = (t, r) => t.loc ? t.loc(r) : (!t.codes || t.codes.includes(r.trangThaiCode))
function countFor(t) { return rows.value.filter(r => khop(t, r)).length }
const filtered = computed(() => {
  const t = tabs.find(x => x.key === tab.value)
  const k = kw.value.trim().toLowerCase()
  return rows.value.filter(r =>
    khop(t, r) &&
    (!k || (r.ma || '').toLowerCase().includes(k) || (r.khach || '').toLowerCase().includes(k)))
})
const { trang, dong, batDau } = usePhanTrang(filtered)
function badge(code) {
  return { warning: 'b-wait', info: 'b-wait', success: 'b-done', danger: 'b-fail' }[trangThaiTone(code)] || 'b-exp'
}
const tt = (r) => thaoTac(r.trangThaiCode, r.online)

async function load() {
  // Hóa đơn chờ ở quầy là giỏ tạm của màn Bán hàng, không phải đơn để theo dõi.
  try { rows.value = (await hoaDonApi.findAll()).filter(r => !laHoaDonChoQuay(r)) }
  catch (e) { notify('Không tải được đơn hàng (backend offline?)', 'warning'); rows.value = [] }
  await taiLaiDoiSoat()
}
async function selectRow(r) {
  try { sel.value = await hoaDonApi.findById(r.id) } catch (e) { sel.value = r }
}
// Lỗi nghiệp vụ (sai trạng thái) do server trả về kèm message — hiện đúng lý do.
function loi(e, fallback) { notify(e?.response?.data?.message || fallback, 'warning') }
async function xacNhan(r) {
  try { await hoaDonApi.xacNhan(r.id); notify('Đã xác nhận ' + r.ma, 'success'); await refresh(r.id) }
  catch (e) { loi(e, 'Không xác nhận được đơn') }
}
async function dangGiao(r) {
  try { await hoaDonApi.dangGiao(r.id); notify('Đang giao ' + r.ma, 'success'); await refresh(r.id) }
  catch (e) { loi(e, 'Không chuyển sang Đang giao được') }
}
async function daGiao(r) {
  try { await hoaDonApi.daGiao(r.id); notify('Hoàn thành ' + r.ma, 'success'); await refresh(r.id) }
  catch (e) { loi(e, 'Chỉ đơn Đã xác nhận / Đang giao mới hoàn thành được') }
}

// #162 UC-AD-96: shipper báo giao thất bại — lý do, ghi chú, ngày hẹn giao lại; tối đa 3 lần giao
const gtb = ref(null)          // { don, lyDo, ghiChu, ngayHenGiaoLai }
const gtbLoi = ref('')
const gtbDangGui = ref(false)
function moGiaoThatBai(r) {
  gtb.value = { don: r, lyDo: '', ghiChu: '', ngayHenGiaoLai: '' }
  gtbLoi.value = ''
}
const gtbHoanHang = computed(() => gtb.value && seChuyenHoanHang(gtb.value.don.soLanGiaoThatBai, gtb.value.lyDo))
async function guiGiaoThatBai() {
  const f = gtb.value
  gtbLoi.value = loiGiaoThatBai(f)
  if (gtbLoi.value) return
  gtbDangGui.value = true
  try {
    const kq = await hoaDonApi.giaoThatBai(f.don.id, { lyDo: f.lyDo, ghiChu: f.ghiChu.trim() || null, ngayHenGiaoLai: f.ngayHenGiaoLai || null })
    notify(kq.trangThaiCode === TT.DANG_HOAN_HANG
      ? `${f.don.ma}: giao thất bại lần ${kq.soLanGiaoThatBai} — đơn chuyển Đang hoàn hàng`
      : `${f.don.ma}: đã ghi giao thất bại lần ${kq.soLanGiaoThatBai}, chờ giao lại`, kq.trangThaiCode === TT.DANG_HOAN_HANG ? 'warning' : 'success')
    gtb.value = null
    await refresh(f.don.id)
  } catch (e) { gtbLoi.value = e?.response?.data?.message || 'Không ghi được giao thất bại' }
  finally { gtbDangGui.value = false }
}
// Chuyển khoản online chờ xác nhận (UC-MH-03)
async function xacNhanCK(t) {
  const ma = prompt(`Đã nhận ${vnd(t.soTien)}? Nhập mã giao dịch ngân hàng (có thể bỏ trống):`, '')
  if (ma === null) return
  try { await hoaDonApi.xacNhanThanhToan(t.id, ma.trim()); notify('Đã xác nhận thanh toán', 'success'); await refresh(sel.value.id) }
  catch (e) { loi(e, 'Không xác nhận được thanh toán') }
}
async function ckThatBai(t) {
  if (!confirm('Không nhận được chuyển khoản? Đơn sẽ thu tiền khi giao (COD).')) return
  try { await hoaDonApi.thanhToanThatBai(t.id); notify('Đã chuyển sang thu khi giao', 'success'); await refresh(sel.value.id) }
  catch (e) { loi(e, 'Không cập nhật được thanh toán') }
}
// #164 UC-AD-98: hàng hoàn về tới kho — kiểm hàng rồi xác nhận, hệ thống cộng lại tồn
async function nhanLaiHang(r) {
  if (!confirm(`Đã nhận lại hàng của đơn ${r.ma} và kiểm hàng xong?
Tồn kho sẽ được cộng lại; voucher, suất khuyến mãi và điểm khách đã dùng được trả.`)) return
  try { await hoaDonApi.nhanLaiHang(r.id); notify(`${r.ma}: đã nhận lại hàng, cộng tồn kho`, 'success'); await refresh(r.id) }
  catch (e) { loi(e, 'Không nhận lại hàng được') }
}
// #165 UC-AD-99: đã chuyển tiền hoàn cho khách (đơn trả trước hoàn hàng)
async function xacNhanHoanTien(r) {
  if (!confirm(`Đã hoàn ${vnd(r.tienHoan)} cho khách của đơn ${r.ma}?`)) return
  try { await hoaDonApi.xacNhanHoanTien(r.id); notify(`${r.ma}: đã hoàn ${vnd(r.tienHoan)}`, 'success'); await refresh(r.id) }
  catch (e) { loi(e, 'Không xác nhận hoàn tiền được') }
}
// #165: khách đến cửa hàng lấy hàng của đơn quầy giao thất bại — thu nốt phần còn thiếu
async function khachLayHang(r) {
  const thieu = Number(r.tienConThieu) || 0
  if (!confirm(`Khách đã đến lấy hàng đơn ${r.ma}?${thieu > 0 ? `\nThu nốt ${vnd(thieu)} tiền mặt.` : ''}`)) return
  try { await hoaDonApi.khachLayHang(r.id); notify(`${r.ma}: khách đã lấy hàng, hoàn thành`, 'success'); await refresh(r.id) }
  catch (e) { loi(e, 'Không hoàn thành được') }
}
async function huy(r) {
  if (!confirm(`Hủy đơn ${r.ma}? Kho sẽ được hoàn lại.`)) return
  try { await hoaDonApi.huyHoaDon(r.id, user.value?.id); notify('Đã hủy ' + r.ma, 'success'); await refresh(r.id) }
  catch (e) { loi(e, 'Không hủy được đơn') }
}
async function traHang(r) {
  if (!confirm(`Trả hàng ${r.ma}? Kho sẽ được hoàn lại và hóa đơn chuyển Đã hủy.`)) return
  try { await hoaDonApi.traHang(r.id, user.value?.id); notify('Đã trả hàng ' + r.ma, 'success'); await refresh(r.id) }
  catch (e) { loi(e, 'Chỉ hóa đơn Hoàn thành mới trả hàng được') }
}
async function refresh(id) { await load(); if (sel.value && sel.value.id === id) await selectRow({ id }) }

// Reprint the selected order/invoice. Maps `sel` (HoaDonDto) into the normalized
// receipt shape shared with the POS (see utils/receipt.js). Fields not present on
// this payload default sensibly rather than being fabricated.
function inHoaDon() {
  if (!sel.value) return
  const s = sel.value
  const items = (s.chiTiet || []).map(c => ({
    ten: c.ten,
    soLuong: c.soLuong,
    donGia: c.donGia,
    thanhTien: c.thanhTien != null ? c.thanhTien : (c.donGia || 0) * (c.soLuong || 0),
  }))
  const giamGia = Number(s.tienGiamGia) || 0
  const tongTien = Number(s.tongTien) || 0
  const tamTinh = s.tongTienBanDau != null ? Number(s.tongTienBanDau) : tongTien + giamGia - (Number(s.phiShip) || 0)
  const ok = printReceipt({
    ma: s.ma,
    ngay: ngayGio(s.ngayTao),
    khach: s.khach || 'Khách lẻ',
    hinhThuc: s.phuongThucThanhToan || '',
    items,
    tamTinh, giamGia, phiShip: Number(s.phiShip) || 0,
    phaiTra: tongTien,
    paid: Number(s.tienConThieu) === 0,
  })
  if (!ok) notify('In hoá đơn thất bại — vui lòng thử lại', 'danger')
}
// ---- UC-AD-64: chọn nhiều đơn → xác nhận / bắt đầu giao / in phiếu giao hàng loạt ----
const chon = ref(new Set())
const daChon = computed(() => rows.value.filter(r => chon.value.has(r.id)))
const tatCaDangLocDaChon = computed(() => filtered.value.length > 0 && filtered.value.every(r => chon.value.has(r.id)))
function doiChon(r) {
  const s = new Set(chon.value)
  s.has(r.id) ? s.delete(r.id) : s.add(r.id)
  chon.value = s
}
function chonTatCa() {
  const s = new Set(chon.value)
  if (tatCaDangLocDaChon.value) filtered.value.forEach(r => s.delete(r.id))
  else filtered.value.forEach(r => s.add(r.id))
  chon.value = s
}
const dangChay = ref(false)
const ketQuaLo = ref(null)
async function hangLoat(tenViec, thaoTac) {
  if (!daChon.value.length || dangChay.value) return
  dangChay.value = true
  try {
    const kq = await chayHangLoat(daChon.value, thaoTac)
    ketQuaLo.value = { text: moTaKetQua(tenViec, kq), loi: kq.loi.length > 0 }
    notify(ketQuaLo.value.text, kq.loi.length ? 'warning' : 'success')
    chon.value = new Set(kq.loi.map(l => rows.value.find(r => r.ma === l.ma)?.id).filter(Boolean))   // giữ lại đơn lỗi để xử lý tiếp
    await load()
  } finally {
    dangChay.value = false
  }
}
const xacNhanLo = () => hangLoat('Xác nhận', r => hoaDonApi.xacNhan(r.id))
const giaoLo = () => hangLoat('Bắt đầu giao', r => hoaDonApi.dangGiao(r.id))
async function inPhieuGiao() {
  if (!daChon.value.length) return
  // Lấy bản đầy đủ (dòng hàng, còn thiếu) của từng đơn; đơn lỗi không chặn các đơn khác.
  const dons = []
  const kq = await chayHangLoat(daChon.value, async r => dons.push(await hoaDonApi.findById(r.id)))
  const qr = new BrowserQRCodeSvgWriter()
  const ok = printHtml(phieuGiaoHtml(dons, ma => qr.write(ma, 96, 96).outerHTML))
  if (!ok) notify('In phiếu giao thất bại — vui lòng thử lại', 'danger')
  else notify(moTaKetQua('In phiếu giao', kq), kq.loi.length ? 'warning' : 'success')
}

const showAddKH = ref(false)
function onCustomerCreated(kh) { notify('Đã thêm khách hàng: ' + (kh?.ten || ''), 'success') }
onMounted(load)
// #174: hạn xác nhận đơn COD — cập nhật nhãn "Còn n giờ" mỗi phút
const bayGio = ref(Date.now())
const henGio = setInterval(() => { bayGio.value = Date.now() }, 60000)
onUnmounted(() => clearInterval(henGio))
function hanCod(r) { return r.trangThaiCode === TT.CHO_XAC_NHAN ? hanXacNhanCod(r.hanXacNhan, bayGio.value) : null }
</script>

<template>
  <AppShell>
    <div class="d-flex justify-content-between align-items-center">
      <PageHeader title="Đơn giao hàng" />
      <button class="btn btn-sm btn-primary" @click="showAddKH = true"><i class="bi bi-person-plus"></i> Thêm khách hàng</button>
    </div>
    <div class="dh-tabs mb-2">
      <button v-for="t in tabs" :key="t.key" class="dh-tab" :class="{ active: tab === t.key }" @click="tab = t.key">
        {{ t.label }}<span class="n">{{ countFor(t) }}</span>
      </button>
    </div>
    <div v-if="doiSoat.length && tab !== 'doisoat'" class="alert alert-warning py-2 small d-flex align-items-center gap-2" data-testid="canh-bao-doi-soat">
      <i class="bi bi-exclamation-triangle-fill"></i>
      <span><b>{{ doiSoat.length }} đơn COD</b> đã giao quá hạn nhưng chưa ghi nhận thu tiền — hệ thống không tự hoàn thành. Gọi khách / đơn vị vận chuyển để đối soát.</span>
      <button class="btn btn-sm btn-warning ms-auto" @click="tab = 'doisoat'">Xem đơn</button>
    </div>

    <div class="dh-grid">
      <div class="card"><div class="card-body">
        <div class="d-flex flex-wrap align-items-center gap-2 mb-3">
          <input class="form-control form-control-sm" style="max-width:260px" v-model="kw" placeholder="Tìm mã HĐ / khách...">
          <template v-if="daChon.length">
            <span class="small fw-semibold">Đã chọn {{ daChon.length }} đơn</span>
            <button class="btn btn-sm btn-primary" :disabled="dangChay" @click="xacNhanLo"><i class="bi bi-clipboard-check"></i> Xác nhận</button>
            <button class="btn btn-sm btn-outline-primary" :disabled="dangChay" @click="giaoLo"><i class="bi bi-truck"></i> Bắt đầu giao</button>
            <button class="btn btn-sm btn-outline-secondary" :disabled="dangChay" @click="inPhieuGiao"><i class="bi bi-printer"></i> In phiếu giao</button>
            <button class="btn btn-sm btn-link" @click="chon = new Set()">Bỏ chọn</button>
          </template>
        </div>
        <div v-if="ketQuaLo" class="alert py-1 px-2 small mb-2" :class="ketQuaLo.loi ? 'alert-warning' : 'alert-success'">{{ ketQuaLo.text }}</div>
        <div style="max-height:560px;overflow:auto;border:1px solid #e5e9ef;border-radius:8px">
          <table class="table table-sm table-hover align-middle mb-0 dh-table">
            <thead><tr>
              <th style="width:28px"><input type="checkbox" class="form-check-input" aria-label="Chọn tất cả đơn đang lọc" :checked="tatCaDangLocDaChon" @change="chonTatCa"></th>
              <th class="text-center">STT</th><th>Mã HĐ</th><th>Khách</th><th>NV</th><th>Ngày</th><th class="text-end">Tổng tiền</th><th>Trạng thái</th><th class="text-end">Thao tác</th>
            </tr></thead>
            <tbody>
              <tr v-for="(r, i) in dong" :key="r.id" @click="selectRow(r)" style="cursor:pointer" :class="{ sel: sel && sel.id === r.id }">
                <td @click.stop><input type="checkbox" class="form-check-input" :aria-label="'Chọn ' + r.ma" :checked="chon.has(r.id)" @change="doiChon(r)"></td>
                <td class="text-center">{{ batDau + i + 1 }}</td>
                <td class="fw-semibold">{{ r.ma }}</td><td>{{ r.khach || '—' }}</td><td>{{ r.nhanVien || '—' }}</td>
                <td class="small">{{ (r.ngayTao || '').slice(0, 10) }}</td>
                <td class="text-end">{{ vnd(r.tongTien) }}</td>
                <td><span class="badge-soft" :class="badge(r.trangThaiCode)">{{ r.trangThai }}</span>
                  <span v-if="r.trangThaiCode === TT.DANG_GIAO && r.soLanGiaoThatBai" class="badge-soft b-fail ms-1" data-testid="giao-lai">Giao lại lần {{ r.soLanGiaoThatBai + 1 }}</span>
                  <span v-if="r.trangThaiCode === TT.DANG_GIAO && r.khachDaCapNhat" class="badge-soft b-done ms-1" data-testid="khach-cap-nhat">Khách đã cập nhật</span>
                  <span v-if="choHoanTien(r)" class="badge-soft b-fail ms-1" data-testid="cho-hoan-tien">Chờ hoàn tiền</span>
                  <span v-if="r.soLanBoom > 0" class="badge-soft b-fail ms-1" data-testid="boom" :title="`Khách / SĐT này đã ${r.soLanBoom} lần không nhận hàng`">Boom {{ r.soLanBoom }}</span>
                  <span v-if="hanCod(r)" class="badge-soft ms-1" :class="hanCod(r).sapHet ? 'b-fail' : 'b-wait'" data-testid="han-xac-nhan"
                        :title="`Đơn COD: quá hạn chưa xác nhận hệ thống tự hủy (hạn ${ngayGio(r.hanXacNhan)})`"><i class="bi bi-hourglass-split"></i> {{ hanCod(r).nhan }}</span></td>
                <td class="text-end text-nowrap">
                  <button v-if="tt(r).xacNhan" class="btn btn-sm btn-primary py-0 px-2 me-1" @click.stop="xacNhan(r)" title="Xác nhận"><i class="bi bi-clipboard-check"></i></button>
                  <button v-if="tt(r).dangGiao" class="btn btn-sm btn-outline-primary py-0 px-2 me-1" @click.stop="dangGiao(r)" title="Bắt đầu giao"><i class="bi bi-truck"></i></button>
                  <button v-if="tt(r).daGiao" class="btn btn-sm btn-primary py-0 px-2 me-1" @click.stop="daGiao(r)" title="Hoàn thành"><i class="bi bi-check2"></i></button>
                  <button v-if="tt(r).giaoThatBai" class="btn btn-sm btn-outline-warning py-0 px-2 me-1" @click.stop="moGiaoThatBai(r)" title="Giao thất bại"><i class="bi bi-exclamation-octagon"></i></button>
                  <button v-if="tt(r).nhanLaiHang" class="btn btn-sm btn-primary py-0 px-2 me-1" @click.stop="nhanLaiHang(r)" title="Đã nhận lại hàng"><i class="bi bi-box-arrow-in-down"></i></button>
                  <button v-if="tt(r).khachLayHang" class="btn btn-sm btn-primary py-0 px-2 me-1" @click.stop="khachLayHang(r)" title="Khách đã lấy hàng"><i class="bi bi-bag-check"></i></button>
                  <button v-if="choHoanTien(r)" class="btn btn-sm btn-outline-danger py-0 px-2 me-1" @click.stop="xacNhanHoanTien(r)" title="Đã hoàn tiền"><i class="bi bi-cash-coin"></i></button>
                  <button v-if="tt(r).huy" class="btn btn-sm btn-outline-secondary py-0 px-2 me-1" @click.stop="huy(r)" title="Hủy đơn"><i class="bi bi-x-lg"></i></button>
                  <button v-if="tt(r).traHang" class="btn btn-sm btn-outline-danger py-0 px-2" @click.stop="traHang(r)" title="Trả hàng"><i class="bi bi-arrow-return-left"></i></button>
                </td>
              </tr>
              <tr v-if="filtered.length === 0"><td colspan="9" class="text-center text-muted py-4">Không có đơn</td></tr>
            </tbody>
          </table>
        </div>
        <PhanTrang :trang="trang" :so-muc="filtered.length" :moi-trang="15" don-vi="đơn" @doi="trang = $event" />
      </div></div>

      <!-- detail: invoice lines + history -->
      <div class="card"><div class="card-body">
        <div v-if="!sel" class="text-muted text-center py-5"><i class="bi bi-truck fs-1 d-block mb-2 opacity-50"></i>Chọn một đơn để xem chi tiết</div>
        <div v-else>
          <div class="d-flex justify-content-between align-items-start mb-2">
            <div><h6 class="fw-bold mb-0">{{ sel.ma }}</h6><div class="small text-muted">{{ sel.khach }} · {{ sel.nhanVien || '—' }}</div></div>
            <span class="badge-soft" :class="badge(sel.trangThaiCode)">{{ sel.trangThai }}</span>
          </div>
          <table class="table table-sm mb-2">
            <thead><tr><th class="text-center">STT</th><th>Sản phẩm</th><th class="text-center">SL</th><th class="text-end">Đơn giá</th><th class="text-end">Thành tiền</th></tr></thead>
            <tbody>
              <tr v-for="(c,i) in (sel.chiTiet || [])" :key="i">
                <td class="text-center">{{ i + 1 }}</td><td>{{ c.ten }}</td><td class="text-center">{{ c.soLuong }}</td><td class="text-end">{{ vnd(c.donGia) }}</td><td class="text-end">{{ vnd(c.thanhTien) }}</td>
              </tr>
              <tr v-if="!(sel.chiTiet || []).length"><td colspan="5" class="text-center text-muted">Không có dòng</td></tr>
            </tbody>
          </table>
          <ul class="list-unstyled small mb-3">
            <li v-if="sel.diaChi"><b>Địa chỉ:</b> {{ sel.diaChi }}</li>
            <li v-if="sel.phuongThucThanhToan"><b>Thanh toán:</b> {{ sel.phuongThucThanhToan }}</li>
            <li><b>Kênh:</b> {{ sel.online ? 'Online' : 'Tại quầy' }}</li>
            <li v-if="Number(sel.phiShip) > 0 || sel.ngayGiaoDuKien" class="phi-ship"><b>Phí vận chuyển:</b> {{ vnd(sel.phiShip) }}<span v-if="sel.ngayGiaoDuKien"> · giao dự kiến {{ sel.ngayGiaoDuKien.split('-').reverse().join('/') }}</span></li>
            <li v-if="sel.donViVanChuyen" class="hang-vc"><b>Đơn vị vận chuyển:</b> {{ TEN_HANG_VC[sel.donViVanChuyen] || sel.donViVanChuyen }}</li>
            <li v-if="Number(sel.tienConThieu) > 0" class="text-danger"><b>Còn thiếu:</b> {{ vnd(sel.tienConThieu) }}</li>
            <li v-for="t in (sel.thanhToans || [])" :key="t.id" class="ps-2">
              · {{ t.phuongThuc }} {{ vnd(t.soTien) }}
              <span class="text-muted">({{ trangThaiThanhToan(t.trangThai) }}<template v-if="t.ghiChu"> — {{ t.ghiChu }}</template>)</span>
              <span v-if="t.trangThai === 0" class="d-inline-flex gap-1 ms-1">
                <button class="btn btn-sm btn-primary py-0 px-2" @click="xacNhanCK(t)">Đã nhận tiền</button>
                <button class="btn btn-sm btn-outline-secondary py-0 px-2" @click="ckThatBai(t)">Không nhận được</button>
              </span>
            </li>
            <li class="fw-bold" style="color:#0F52BA"><b>Tổng phải trả:</b> {{ vnd(sel.tongTien) }}</li>
            <li v-if="sel.chiPhiHoanHang != null" class="text-danger" data-testid="chi-phi-hoan"><b>Chi phí giao thất bại (ship 2 chiều):</b> {{ vnd(sel.chiPhiHoanHang) }}</li>
            <li v-if="Number(sel.tienHoan) > 0" data-testid="tien-hoan"><b>Hoàn cho khách:</b> {{ vnd(sel.tienHoan) }}
              <span :class="sel.ngayHoanTien ? 'text-success' : 'text-danger'">({{ sel.ngayHoanTien ? 'đã hoàn ' + ngayGio(sel.ngayHoanTien) : 'chưa hoàn' }})</span></li>
            <li v-if="sel.trangThaiCode === TT.CHO_KHACH_LAY && sel.hanLayHang" data-testid="han-lay"><b>Giữ hàng chờ khách lấy tới:</b> {{ ngayGio(sel.hanLayHang) }} — quá hạn tự hủy, hoàn tiền đã trả</li>
          </ul>
          <div v-if="(sel.lanGiao || []).length" class="mb-3" data-testid="lan-giao">
            <div class="small fw-bold mb-1"><i class="bi bi-truck"></i> Các lần giao</div>
            <ol class="lan-giao small mb-0">
              <li v-for="l in sel.lanGiao" :key="l.lanThu" :class="l.ketQua === 'THANH_CONG' ? 'ok' : 'tb'">
                <b>Lần {{ l.lanThu }}: {{ l.ketQua === 'THANH_CONG' ? 'Giao thành công' : 'Thất bại — ' + l.lyDoText }}</b>
                <div class="text-muted">{{ ngayGio(l.thoiGian) }} · {{ l.nguoiGhi || '—' }}<template v-if="l.ngayHenGiaoLai"> · hẹn giao lại {{ l.ngayHenGiaoLai.split('-').reverse().join('/') }}</template></div>
                <div v-if="l.ghiChu">{{ l.ghiChu }}</div>
                <div v-if="l.khachCapNhat" class="text-success"><i class="bi bi-person-check"></i> Khách đã cập nhật: {{ l.khachCapNhat }}</div>
              </li>
            </ol>
          </div>
          <div class="d-flex gap-2">
            <button class="btn btn-outline-secondary flex-fill" @click="inHoaDon"><i class="bi bi-printer"></i> In hóa đơn</button>
            <button v-if="tt(sel).xacNhan" class="btn btn-primary flex-fill" @click="xacNhan(sel)"><i class="bi bi-clipboard-check"></i> Xác nhận</button>
            <button v-if="tt(sel).dangGiao" class="btn btn-outline-primary flex-fill" @click="dangGiao(sel)"><i class="bi bi-truck"></i> Giao</button>
            <button v-if="tt(sel).daGiao" class="btn btn-primary flex-fill" @click="daGiao(sel)"><i class="bi bi-check2"></i> Hoàn thành</button>
            <button v-if="tt(sel).giaoThatBai" class="btn btn-outline-warning flex-fill" @click="moGiaoThatBai(sel)"><i class="bi bi-exclamation-octagon"></i> Giao thất bại</button>
            <button v-if="tt(sel).nhanLaiHang" class="btn btn-primary flex-fill" @click="nhanLaiHang(sel)"><i class="bi bi-box-arrow-in-down"></i> Đã nhận lại hàng</button>
            <button v-if="tt(sel).khachLayHang" class="btn btn-primary flex-fill" @click="khachLayHang(sel)"><i class="bi bi-bag-check"></i> Khách đã lấy hàng</button>
            <button v-if="choHoanTien(sel)" class="btn btn-outline-danger flex-fill" @click="xacNhanHoanTien(sel)"><i class="bi bi-cash-coin"></i> Đã hoàn tiền</button>
            <button v-if="tt(sel).huy" class="btn btn-outline-secondary flex-fill" @click="huy(sel)"><i class="bi bi-x-lg"></i> Hủy</button>
            <button v-if="tt(sel).traHang" class="btn btn-outline-danger flex-fill" @click="traHang(sel)"><i class="bi bi-arrow-return-left"></i> Trả hàng</button>
          </div>
        </div>
      </div></div>
    </div>

    <AddKhachHangModal v-model:open="showAddKH" @created="onCustomerCreated" />
    <AppModal :open="!!gtb" :title="gtb ? `Giao thất bại — ${gtb.don.ma}` : ''" @update:open="v => { if (!v) gtb = null }">
      <div v-if="gtb" data-testid="hop-giao-that-bai">
        <p class="small mb-2">Đã giao thất bại <b>{{ gtb.don.soLanGiaoThatBai || 0 }}</b> / 3 lần. Đơn vẫn <b>Đang giao</b> để giao lại.</p>
        <label class="form-label small mb-1">Lý do <span class="text-danger">*</span></label>
        <select v-model="gtb.lyDo" class="form-select form-select-sm mb-2" aria-label="Lý do giao thất bại">
          <option value="">— Chọn lý do —</option>
          <option v-for="x in LY_DO_GIAO_THAT_BAI" :key="x.value" :value="x.value">{{ x.label }}</option>
        </select>
        <label class="form-label small mb-1">Ghi chú <span v-if="gtb.lyDo === 'KHAC'" class="text-danger">*</span></label>
        <textarea v-model="gtb.ghiChu" class="form-control form-control-sm mb-2" rows="2" maxlength="255" aria-label="Ghi chú giao thất bại"></textarea>
        <label class="form-label small mb-1">Ngày hẹn giao lại</label>
        <input v-model="gtb.ngayHenGiaoLai" type="date" :min="homNay()" class="form-control form-control-sm mb-2" aria-label="Ngày hẹn giao lại">
        <div v-if="gtbHoanHang" class="alert alert-warning py-1 px-2 small mb-2" data-testid="canh-bao-hoan-hang">
          <i class="bi bi-arrow-return-left"></i> {{ gtb.lyDo === 'TU_CHOI_NHAN' ? 'Khách từ chối nhận' : 'Đây là lần thất bại thứ 3' }} — đơn sẽ chuyển <b>Đang hoàn hàng</b>, không giao lại nữa.
        </div>
        <div v-if="gtbLoi" class="text-danger small mb-2">{{ gtbLoi }}</div>
        <div class="d-flex gap-2">
          <button class="btn btn-outline-secondary flex-fill" @click="gtb = null">Hủy</button>
          <button class="btn btn-warning flex-fill" :disabled="gtbDangGui" @click="guiGiaoThatBai">Ghi giao thất bại</button>
        </div>
      </div>
    </AppModal>
  </AppShell>
</template>

<style scoped>
.dh-tabs { display: flex; gap: 4px; flex-wrap: wrap; }
.dh-tab { border: 1px solid #e5e9ef; background: #eef1f4; color: #6b7280; border-radius: 8px; padding: 6px 14px; font-size: 13px; font-weight: 600; cursor: pointer; }
.dh-tab .n { display: inline-block; min-width: 18px; padding: 0 5px; margin-left: 6px; border-radius: 999px; background: #d5dbe2; color: #374151; font-size: 11px; }
.dh-tab.active { background: #0F52BA; color: #fff; border-color: #0F52BA; }
.dh-tab.active .n { background: #fff; color: #0F52BA; }
.dh-grid { display: grid; grid-template-columns: minmax(0, 1fr) 380px; gap: 16px; align-items: start; }
.dh-table thead th { position: sticky; top: 0; background: #0F52BA; color: #fff; font-size: 12px; white-space: nowrap; }
.dh-table tbody tr.sel > td { background: #E8F0FC; }
.badge-soft { font-weight: 600; font-size: 11px; padding: 4px 8px; border-radius: 999px; }
.b-wait { background: #FFF4E0; color: #9A6700; } .b-done { background: #E6F4EA; color: #157347; }
.b-fail { background: #FDECEA; color: #B42318; } .b-exp { background: #eceff3; color: #556; }
.lan-giao { padding-left: 18px; }
.lan-giao li { margin-bottom: 6px; }
.lan-giao li.tb b { color: #B42318; } .lan-giao li.ok b { color: #157347; }
@media (max-width: 992px) { .dh-grid { grid-template-columns: 1fr; } }
</style>
