<script setup>
// Faithful to NetBeans Pnl_3_qlSanPham (see frontend/refui): a JTabbedPane with
// three tabs — "Sản phẩm", "Sản phẩm chi tiết", "Thuộc tính". Each tab is a
// master-detail screen: a table on the left and a green inspector panel on the
// right. Riêng tab "Sản phẩm" (UC-AD-37): bảng full chiều rộng, nút mắt ở mỗi dòng
// mở modal chi tiết / sửa sản phẩm thay cho inspector.
import { ref, computed, watch } from 'vue'
import AppShell from '../components/layout/AppShell.vue'
import QrScanner from '../components/ui/QrScanner.vue'
import AppSelect from '../components/ui/AppSelect.vue'
import ONhapTien from '../components/ui/ONhapTien.vue'
import ImagePicker from '../components/ui/ImagePicker.vue'
import DemoDataBanner from '../components/ui/DemoDataBanner.vue'
import DanhGiaPanel from '../components/panels/DanhGiaPanel.vue'
import { useSanPham } from '../composables/useSanPham'
import { useToast } from '../composables/useToast'
import { crudErrorMessage } from '../composables/useCrud'
import { vnd } from '../utils/format'
import { validateImageFile } from '../utils/upload'
import { downloadJson, stamp } from '../utils/csv'
import { bienTheApi } from '../api/bienThe'
import { sanPhamApi } from '../api/sanPham'
import { uploadApi } from '../api/upload'
import { rollup, khoangGia, LOC_SO_LUONG, giaToiDa, locSanPham, timTheoMaQuet, csvSanPham } from '../utils/sanPhamQl'
import { ANH_MAC_DINH as PLACEHOLDER } from '../utils/cuaHang'
import SanPhamModal from '../components/san-pham/SanPhamModal.vue'
import ThungRacModal from '../components/san-pham/ThungRacModal.vue'
import TaoNhieuBienThe from '../components/san-pham/TaoNhieuBienThe.vue'
import NhapKhoPanel from '../components/panels/NhapKhoPanel.vue'
import LichSuTonModal from '../components/panels/LichSuTonModal.vue'
import PhanTrang from '../components/ui/PhanTrang.vue'
import { usePhanTrang } from '../composables/usePhanTrang'
import { useRoute, useRouter } from 'vue-router'
import {
  TRANG_THAI_BIEN_THE, TT_DANG_BAN, trangThaiSo, nhanTrangThai, ngayInput,
} from '../utils/bienThe'

const {
  filtered, load, add, update, remove, isDemo,
  thuongHieuList, chatLieuList, loaiSanPhamList, kieuDangList,
  kieuCoGiayList, kieuDayGiayList, xuatXuList, mauSacList, kichThuocList,
} = useSanPham()
const { notify } = useToast()
const dsLuaChon = { loaiSanPhamList, chatLieuList, kieuDangList, kieuCoGiayList, kieuDayGiayList, thuongHieuList, xuatXuList, mauSacList }
// thùng rác (ThungRacModal): nút ở thanh công cụ gọi .mo()
const spThungRac = ref(null)
const ctThungRac = ref(null)
function openRecycle() { spThungRac.value?.mo() }
function openCtRecycle() { ctThungRac.value?.mo() }
// UC-AD-93: thêm nhiều biến thể một lúc (ma trận màu × size)
const nhieuBtOpen = ref(false)
async function xongNhieuBienThe(idSp) { await load(); ctFilterProductId.value = idSp }

// #170: không còn hàng tab — menu trái "Sản Phẩm" xổ Danh sách sản phẩm (/san-pham) và Danh sách biến thể
// (?tab=chitiet). Nhập kho (?tab=nhapkho) / Đánh giá (?tab=danhgia) không nằm trên menu, mở từ các nút.
// tab và ?tab= luôn khớp nhau (bấm menu → đổi tab; code đổi tab → cập nhật URL).
const route = useRoute()
const router = useRouter()
const TABS = ['sanpham', 'chitiet', 'nhapkho', 'danhgia']
const tabTuUrl = () => (TABS.includes(route.query.tab) ? route.query.tab : 'sanpham')
const tab = ref(tabTuUrl())
watch(() => route.query.tab, () => { tab.value = tabTuUrl() })
watch(tab, (t) => {
  if (t === tabTuUrl()) return
  const q = { ...route.query }
  if (t === 'sanpham') delete q.tab
  else q.tab = t
  router.push({ path: route.path, query: q })
})
const TIEU_DE = { sanpham: 'Danh sách sản phẩm', chitiet: 'Danh sách biến thể', nhapkho: 'Nhập kho', danhgia: 'Đánh giá sản phẩm' }

function onImgError(e) { e.target.style.visibility = 'hidden' }

// ảnh của biến thể: chọn từ thư viện có sẵn
const ctImgOpen = ref(false)

// "Tải ảnh từ máy" — upload a local file for the variant image, as an
// alternative to picking one from the built-in image library.
const ctFileInput = ref(null)
function ctTriggerUpload() { ctFileInput.value?.click() }
async function ctUploadImage(ev) {
  const file = ev.target.files && ev.target.files[0]
  ev.target.value = '' // allow re-selecting the same file later
  if (!file) return
  const { ok, error } = validateImageFile(file)
  if (!ok) { notify(error, 'warning'); return }
  try {
    const res = await uploadApi.image(file)
    ctForm.value.imageUrl = res.url
    notify('Đã tải ảnh lên', 'success')
  } catch (e) {
    notify(crudErrorMessage(e) || 'Tải ảnh thất bại', 'warning')
  }
}

/* ============================ TAB 1 — Sản phẩm ============================ */
// #170: bộ lọc theo mẫu (thu gọn được) — tìm, thương hiệu, số lượng, khoảng giá, loại, còn / hết hàng
const boLocMo = ref(true)
const spGiaMax = computed(() => giaToiDa(filtered.value))
const locRong = () => ({ tuKhoa: '', thuongHieu: '', soLuong: '', loai: '', trangThai: '', giaTu: 0, giaDen: null })
const spLoc = ref(locRong())
const giaDenHieuLuc = computed(() => (spLoc.value.giaDen == null ? spGiaMax.value : Math.min(spLoc.value.giaDen, spGiaMax.value)))
const buocGia = computed(() => (spGiaMax.value > 2000000 ? 50000 : 10000))
function keoGiaTu(v) { spLoc.value.giaTu = Math.min(Number(v), giaDenHieuLuc.value) }
function keoGiaDen(v) { spLoc.value.giaDen = Math.max(Number(v), spLoc.value.giaTu) }
function datLaiLoc() { spLoc.value = locRong() }
const spThuongHieu = computed(() => [...new Set(filtered.value.map(p => p.thuongHieu).filter(Boolean))].sort((x, y) => x.localeCompare(y, 'vi')))
const spLoai = computed(() => [...new Set(filtered.value.map(p => p.loaiSP).filter(Boolean))].sort((x, y) => x.localeCompare(y, 'vi')))
const spRows = computed(() => locSanPham(filtered.value, { ...spLoc.value, giaDen: giaDenHieuLuc.value, giaMax: spGiaMax.value }))
const spSoDong = ref(10)
const SO_DONG = [10, 15, 20, 50]
function spTaiExcel() {
  if (!spRows.value.length) { notify('Không có sản phẩm nào để tải', 'warning'); return }
  const a = document.createElement('a')
  a.href = URL.createObjectURL(new Blob([csvSanPham(spRows.value)], { type: 'text/csv;charset=utf-8' }))
  a.download = `san-pham-${stamp()}.csv`
  a.click()
  URL.revokeObjectURL(a.href)
}
// Quét QR / mã vạch: mã sản phẩm hoặc mã biến thể → lọc ra và mở chi tiết sản phẩm đó
const quetMo = ref(false)
const khacMo = ref(false)   // menu nhỏ: Xuất / Import JSON, Danh sách bị ẩn
function daQuet(ma) {
  const p = timTheoMaQuet(filtered.value, ma)
  if (!p) { notify('Không tìm thấy sản phẩm có mã ' + ma, 'warning'); return }
  datLaiLoc()
  spLoc.value.tuKhoa = p.ma
  xemSP(p)
}
// Đánh giá (không có trên menu): mở từ chi tiết sản phẩm, lọc sẵn theo tên sản phẩm
const dgTuKhoa = ref('')
function xemDanhGia(p) { spModalOpen.value = false; dgTuKhoa.value = p.ten || ''; tab.value = 'danhgia' }

function blankSP() {
  return {
    id: null, ma: '', ten: '', loaiSP: '', chatLieu: chatLieuList[0] || '',
    kieuDang: '', coGiay: '', dayGiay: '', thuongHieu: thuongHieuList[0] || '',
    xuatXu: '', moTa: '', imageUrl: '', thoiHanBaoHanh: 12, bienThe: [], anh: [],
  }
}
const spForm = ref(blankSP())
const spSelectedId = ref(null)
// Tab Sản phẩm không còn inspector bên phải (UC-AD-37): chi tiết / sửa mở trong modal qua nút mắt.
const spModalOpen = ref(false)
function selectSP(p) {
  spSelectedId.value = p.id
  spForm.value = { ...blankSP(), ...JSON.parse(JSON.stringify(p)) }
  // Ảnh chung đến từ server với mau = null; ô chọn màu dùng '' cho "Chung".
  spForm.value.anh = (Array.isArray(spForm.value.anh) ? spForm.value.anh : []).map(x => ({ url: x.url, mau: x.mau || '' }))
}

function xemSP(p) {
  selectSP(p)
  spModalOpen.value = true
}
function moThemSP() {
  spLamMoi()
  spModalOpen.value = true
}
// double-click a product → jump to its variants (Sản phẩm chi tiết tab), filtered by product id
function openBienThe(p) {
  selectSP(p)
  ctFilterProductId.value = p.id
  ctSearch.value = ''
  ctSelectedKey.value = null
  tab.value = 'chitiet'
}
// Từ inspector sản phẩm → sang tab biến thể, form đã điền sẵn sản phẩm cha.
function themBienTheCho(p) {
  spModalOpen.value = false
  ctFilterProductId.value = p.id
  ctSearch.value = ''
  ctLamMoi()
  ctForm.value.idSanPham = p.id
  tab.value = 'chitiet'
}
// "Làm mới" = XOÁ TRẮNG inspector (trước đây nó nạp lại sản phẩm đang chọn).
function spLamMoi() {
  spSelectedId.value = null
  spForm.value = blankSP()
}

/** Luôn TẠO MỚI từ nội dung inspector, bỏ id + mã + biến thể của bản gốc. */
async function spTaoMoi() {
  if (!spForm.value.ten) { notify('Nhập tên sản phẩm', 'warning'); return }
  try {
    await add({ ...spForm.value, id: null, ma: '', bienThe: [] })
    notify('Đã thêm sản phẩm', 'success')
    spLamMoi()
    spModalOpen.value = false
  } catch (e) {
    notify(crudErrorMessage(e), 'warning')
  }
}

/** Chỉ CẬP NHẬT sản phẩm đang chọn. */
async function spLuu() {
  if (!spForm.value.id) { notify('Chọn sản phẩm trong danh sách để sửa', 'warning'); return }
  if (!spForm.value.ten) { notify('Nhập tên sản phẩm', 'warning'); return }
  try {
    await update({ ...spForm.value })
    notify('Đã cập nhật sản phẩm', 'success')
    spModalOpen.value = false
  } catch (e) {
    notify(crudErrorMessage(e), 'warning')
  }
}
async function spAn() {
  if (!spForm.value.id) { notify('Chọn sản phẩm để ẩn', 'warning'); return }
  if (!confirm(`Ẩn (xóa mềm) sản phẩm ${spForm.value.ma}?`)) return
  try {
    await remove(spForm.value.ma)
    spLamMoi()
    spModalOpen.value = false
  } catch (e) {
    notify(crudErrorMessage(e), 'warning')
  }
}

/* ---- Xuất / nhập JSON danh sách sản phẩm ---- */
function spXuatJson() {
  const rows = spRows.value
  if (!rows.length) { notify('Không có sản phẩm nào để xuất', 'warning'); return }
  const ok = downloadJson(`san-pham-${stamp()}.json`, {
    exportedAt: new Date().toISOString(),
    count: rows.length,
    sanPham: rows,
  })
  notify(ok ? `Đã xuất ${rows.length} sản phẩm` : 'Không xuất được file', ok ? 'success' : 'warning')
}

const spJsonInput = ref(null)
function spTriggerImport() { spJsonInput.value?.click() }

async function spNhapJson(ev) {
  const file = ev.target.files?.[0]
  if (!file) return
  ev.target.value = ''

  let items
  try {
    const parsed = JSON.parse(await file.text())
    // Accept both the shape spXuatJson() writes and a bare array.
    items = Array.isArray(parsed) ? parsed : parsed?.sanPham
  } catch (e) {
    notify('File JSON không hợp lệ', 'warning')
    return
  }
  if (!Array.isArray(items) || !items.length) { notify('File JSON không có sản phẩm nào', 'warning'); return }

  let ok = 0
  const loi = []
  for (const [i, item] of items.entries()) {
    if (!item?.ten) { loi.push(`mục ${i + 1}: thiếu tên`); continue }
    try {
      // Drop server-side identity so an import always creates new rows rather
      // than silently overwriting whatever happens to share an id.
      const { id, bienThe, ...rest } = item
      await add({ ...blankSP(), ...rest, id: null, bienThe: [] })
      ok++
    } catch (e) {
      loi.push(`mục ${i + 1} (${item.ten}): ${crudErrorMessage(e)}`)
    }
  }
  if (ok) notify(`Đã nhập ${ok}/${items.length} sản phẩm`, 'success')
  if (loi.length) notify(`${loi.length} mục lỗi — ${loi.slice(0, 3).join('; ')}`, 'warning')
}

/* ============= TAB 2 — Sản phẩm chi tiết (biến thể), wired to backend ============= */
const ctSearch = ref('')
// scope the variant list to a single product (set via the dropdown or by
// double-clicking a product row); null = no filter, show every product's variants
const ctFilterProductId = ref(null)
const ctFilterProductLabel = computed(() => {
  if (ctFilterProductId.value == null) return ''
  const p = filtered.value.find(x => x.id === ctFilterProductId.value)
  return p ? p.ten : ''
})
function ctClearProductFilter() { ctFilterProductId.value = null }
// flatten every product's variants; each row carries the server variant id (idSpct)
const ctTatCa = computed(() => {
  const rows = []
  filtered.value.forEach(p => (p.bienThe || []).forEach(v => {
    rows.push({
      key: v.id != null ? 'v' + v.id : (p.id + '-' + v.ma), idSpct: v.id, idSanPham: p.id,
      ma: v.ma, tenSP: p.ten, mau: v.mau, size: v.size, gia: v.gia, giaNhap: v.giaNhap ?? '',
      ton: v.ton, tonToiThieu: v.tonToiThieu ?? 5, trangThai: trangThaiSo(v.trangThai), imageUrl: v.imageUrl || p.imageUrl,
      ngayDuKienRaMat: ngayInput(v.ngayDuKienRaMat), ngayDuKienCoHang: ngayInput(v.ngayDuKienCoHang),
    })
  }))
  return rows
})
const { trang: spTrang, dong: spDong, batDau: spBd } = usePhanTrang(spRows, spSoDong)
const ctRows = computed(() => {
  const k = ctSearch.value.trim().toLowerCase()
  return ctTatCa.value
    .filter(r => ctFilterProductId.value == null || r.idSanPham === ctFilterProductId.value)
    .filter(r => !k || (r.ma || '').toLowerCase().includes(k) || (r.tenSP || '').toLowerCase().includes(k))
})
const { trang: ctTrang, dong: ctDong, batDau: ctBd } = usePhanTrang(ctRows)
const ctSelectedKey = ref(null)
const ctNhap = ref(0)
function blankCT() {
  return {
    idSpct: null, idSanPham: '', ma: '', tenSP: '', mau: mauSacList[0] || '', size: kichThuocList[0] || '',
    gia: 0, giaNhap: '', ton: 0, tonToiThieu: 5, trangThai: TT_DANG_BAN, imageUrl: '', ngayDuKienRaMat: '', ngayDuKienCoHang: '',
  }
}
const ctForm = ref(blankCT())
function selectCT(r) { ctSelectedKey.value = r.key; ctForm.value = { ...r }; ctNhap.value = 0 }
// "Làm mới" = XOÁ TRẮNG inspector (trước đây nó nạp lại biến thể đang chọn).
function ctLamMoi() { ctSelectedKey.value = null; ctForm.value = blankCT() }

// Cùng bộ ràng buộc mà entity SanPhamChiTiet enforce ở backend — chặn sớm ở đây để
// người dùng thấy lỗi ngay tại ô nhập thay vì đợi một toast 400 từ server.
function ctLoi(f, { batBuocTon }) {
  if (!f.mau) return 'Chọn màu sắc cho biến thể'
  if (!f.size) return 'Chọn kích cỡ cho biến thể'
  if (!(Number(f.gia) > 0)) return 'Đơn giá bán phải lớn hơn 0'
  if (f.giaNhap !== '' && f.giaNhap != null && Number(f.giaNhap) < 0) return 'Giá nhập không được âm'
  if (Number(f.ton) < 0) return 'Số lượng tồn không được âm'
  if (!(Number(f.tonToiThieu) >= 0)) return 'Tồn tối thiểu phải là số không âm'
  // Chỉ "Đang bán" mới bắt buộc có hàng; Hết hàng / Đặt trước / Ngừng bán được phép tồn 0.
  if (batBuocTon && f.trangThai === TT_DANG_BAN && !(Number(f.ton) > 0)) {
    return 'Biến thể Đang bán phải có số lượng > 0 (chọn Đặt trước nếu chưa có hàng)'
  }
  if (f.ngayDuKienRaMat && f.ngayDuKienCoHang && f.ngayDuKienCoHang < f.ngayDuKienRaMat) {
    return 'Ngày dự kiến có hàng không được trước ngày dự kiến ra mắt'
  }
  return ''
}
// Không gửi `ma`: SKU là của server (SPCT<id>-<màu>-<cỡ>), client gửi lên cũng bị bỏ qua.
// gia_nhap không bắt buộc (NULL = chưa khai báo, không tính vào ROI). Ô trống gửi null.
function ctDto(f) {
  return {
    mau: f.mau, size: f.size, gia: f.gia, ton: f.ton, tonToiThieu: Number(f.tonToiThieu),
    giaNhap: f.giaNhap === '' || f.giaNhap == null ? null : Number(f.giaNhap), trangThai: f.trangThai, imageUrl: f.imageUrl,
    ngayDuKienRaMat: f.ngayDuKienRaMat || null, ngayDuKienCoHang: f.ngayDuKienCoHang || null,
  }
}

/** Luôn TẠO MỚI biến thể từ nội dung inspector, kể cả khi đang chọn một biến thể khác. */
async function ctTaoMoi() {
  const f = ctForm.value
  // selectCT() giữ lại idSanPham của dòng đang chọn, nên "chọn một biến thể, đổi màu,
  // Tạo mới" tạo đúng biến thể mới cho cùng sản phẩm cha.
  if (!f.idSanPham) { notify('Chọn sản phẩm cho biến thể', 'warning'); return }
  const loi = ctLoi(f, { batBuocTon: true })
  if (loi) { notify(loi, 'warning'); return }
  try {
    await bienTheApi.create(f.idSanPham, ctDto(f))
    notify('Đã thêm biến thể', 'success')
    await load(); ctLamMoi()
  } catch (e) { notify(crudErrorMessage(e), 'warning') }
}

/** Chỉ CẬP NHẬT biến thể đang chọn. */
async function ctLuu() {
  const f = ctForm.value
  if (!f.idSpct) { notify('Chọn biến thể trong danh sách để sửa', 'warning'); return }
  const loi = ctLoi(f, { batBuocTon: false })
  if (loi) { notify(loi, 'warning'); return }
  try {
    await bienTheApi.update(f.idSpct, ctDto(f))
    notify('Đã cập nhật biến thể', 'success')
    await load()
  } catch (e) { notify(crudErrorMessage(e), 'warning') }
}
// Nhập kho đi qua phiếu nhập (UC-AD-58): mở tab "Nhập kho" với biến thể này đã thêm sẵn.
const nkThemTruoc = ref(null)
function ctTaoPhieuNhap() {
  if (!ctForm.value.idSpct) { notify('Chọn biến thể để nhập kho', 'warning'); return }
  nkThemTruoc.value = { ...ctForm.value }
  tab.value = 'nhapkho'
}
const ctLsOpen = ref(false)
// Biến thể dưới mức tồn tối thiểu (bỏ Ngừng bán / Đặt trước) — tô cảnh báo ở cột Tồn.
function ctSapHet(r) { return (r.trangThai === 1 || r.trangThai === 2) && Number(r.ton) <= Number(r.tonToiThieu) }
async function ctAn() {
  if (!ctForm.value.idSpct) { notify('Chọn biến thể để ẩn', 'warning'); return }
  if (!confirm('Ẩn (xóa mềm) biến thể ' + ctForm.value.ma + '?')) return
  try { await bienTheApi.remove(ctForm.value.idSpct); notify('Đã ẩn biến thể', 'success'); await load(); ctLamMoi() }
  catch (e) { notify('Thao tác thất bại', 'warning') }
}
</script>

<template>
  <AppShell>
    <DemoDataBanner v-if="isDemo" what="danh sách sản phẩm" @retry="load" />
    <div class="ds-head">
      <h5 class="ds-title" data-testid="sp-tieu-de">
        <button v-if="tab === 'nhapkho' || tab === 'danhgia'" class="btn btn-sm btn-light me-2" title="Quay lại" data-testid="sp-quay-lai" @click="tab = tab === 'nhapkho' ? 'chitiet' : 'sanpham'"><i class="bi bi-arrow-left"></i></button>
        Quản lý sản phẩm / {{ TIEU_DE[tab] }}
      </h5>
      <div v-if="tab === 'sanpham'" class="d-flex gap-2 flex-wrap">
        <button class="btn btn-sm btn-outline-primary" @click="quetMo = true" data-testid="sp-quet"><i class="bi bi-qr-code-scan"></i> Quét QR</button>
        <button class="btn btn-sm btn-outline-primary" @click="spTaiExcel" data-testid="sp-excel"><i class="bi bi-download"></i> Tải Excel</button>
        <button class="btn btn-sm btn-primary" @click="moThemSP" data-testid="sp-them"><i class="bi bi-plus-lg"></i> Thêm mới</button>
        <div class="position-relative" @focusout="e => { if (!e.currentTarget.contains(e.relatedTarget)) khacMo = false }">
          <button class="btn btn-sm btn-outline-secondary" :aria-expanded="khacMo" title="Thao tác khác" data-testid="sp-khac" @click="khacMo = !khacMo"><i class="bi bi-three-dots"></i></button>
          <ul v-if="khacMo" class="dropdown-menu dropdown-menu-end show ds-khac" @click="khacMo = false">
            <li><button class="dropdown-item" @click="spXuatJson"><i class="bi bi-filetype-json"></i> Xuất JSON</button></li>
            <li><button class="dropdown-item" @click="spTriggerImport"><i class="bi bi-upload"></i> Import JSON</button></li>
            <li><hr class="dropdown-divider"></li>
            <li><button class="dropdown-item" @click="openRecycle" data-testid="sp-bi-an"><i class="bi bi-eye-slash"></i> Danh sách bị ẩn</button></li>
          </ul>
          <input ref="spJsonInput" type="file" accept=".json,application/json" class="d-none" @change="spNhapJson">
        </div>
      </div>
    </div>


    <!-- ==================== DANH SÁCH SẢN PHẨM (#170, theo mẫu) ==================== -->
    <div v-show="tab === 'sanpham'">
      <div class="card ds-card mb-3">
        <button type="button" class="ds-loc-head" :aria-expanded="boLocMo" data-testid="bo-loc" @click="boLocMo = !boLocMo">
          <span><i class="bi" :class="boLocMo ? 'bi-caret-up-fill' : 'bi-caret-down-fill'"></i> Bộ lọc tìm kiếm</span>
          <small>Nhấn để thu gọn / mở rộng</small>
        </button>
        <div v-show="boLocMo" class="ds-loc">
          <div class="ds-loc-grid">
            <div>
              <label class="form-label" for="sp-tim">Tìm kiếm</label>
              <input id="sp-tim" class="form-control form-control-sm" v-model="spLoc.tuKhoa" placeholder="Tìm kiếm theo tên / mã sản phẩm..." data-testid="sp-tim">
            </div>
            <div>
              <label class="form-label" for="sp-th">Thương hiệu</label>
              <select id="sp-th" class="form-select form-select-sm" v-model="spLoc.thuongHieu" data-testid="sp-th">
                <option value="">-- Chọn thương hiệu --</option>
                <option v-for="v in spThuongHieu" :key="v" :value="v">{{ v }}</option>
              </select>
            </div>
            <div>
              <label class="form-label" for="sp-sl">Số lượng</label>
              <select id="sp-sl" class="form-select form-select-sm" v-model="spLoc.soLuong" data-testid="sp-sl">
                <option value="">-- Chọn số lượng --</option>
                <option v-for="o in LOC_SO_LUONG" :key="o.value" :value="o.value">{{ o.label }}</option>
              </select>
            </div>
            <div>
              <label class="form-label mb-0">Khoảng giá: <b class="ds-gia" data-testid="sp-gia-nhan">{{ vnd(spLoc.giaTu) }} - {{ vnd(giaDenHieuLuc) }}</b></label>
              <div class="ds-range">
                <div class="ds-range-ray"></div>
                <div class="ds-range-chon" :style="{ left: (spGiaMax ? spLoc.giaTu / spGiaMax * 100 : 0) + '%', right: (spGiaMax ? 100 - giaDenHieuLuc / spGiaMax * 100 : 0) + '%' }"></div>
                <input type="range" min="0" :max="spGiaMax" :step="buocGia" :value="spLoc.giaTu" aria-label="Giá từ" data-testid="sp-gia-tu" @input="keoGiaTu($event.target.value)">
                <input type="range" min="0" :max="spGiaMax" :step="buocGia" :value="giaDenHieuLuc" aria-label="Giá đến" data-testid="sp-gia-den" @input="keoGiaDen($event.target.value)">
              </div>
              <small class="text-muted">Giá tối đa hiện tại: {{ vnd(spGiaMax) }}</small>
            </div>
            <div>
              <label class="form-label" for="sp-loai">Loại sản phẩm</label>
              <select id="sp-loai" class="form-select form-select-sm" v-model="spLoc.loai" data-testid="sp-loai">
                <option value="">-- Chọn loại sản phẩm --</option>
                <option v-for="v in spLoai" :key="v" :value="v">{{ v }}</option>
              </select>
            </div>
            <div>
              <label class="form-label d-block">Trạng thái</label>
              <div class="d-flex gap-3 small" data-testid="sp-tt">
                <label class="form-check m-0"><input class="form-check-input" type="radio" value="" v-model="spLoc.trangThai"> Tất cả</label>
                <label class="form-check m-0"><input class="form-check-input" type="radio" value="con" v-model="spLoc.trangThai"> Còn hàng</label>
                <label class="form-check m-0"><input class="form-check-input" type="radio" value="het" v-model="spLoc.trangThai"> Hết hàng</label>
              </div>
            </div>
          </div>
          <div class="text-end"><button class="btn btn-sm btn-link text-dark fw-semibold text-decoration-none" @click="datLaiLoc" data-testid="sp-dat-lai"><i class="bi bi-arrow-counterclockwise"></i> Đặt lại</button></div>
        </div>
      </div>

      <div class="card ds-card">
        <div class="ds-tong">Tổng số sản phẩm <span data-testid="sp-tong">{{ spRows.length }}</span></div>
        <div class="table-responsive">
          <table class="table align-middle mb-0 ds-table" data-testid="sp-bang">
            <thead><tr>
              <th>STT</th><th>Mã sản phẩm</th><th>Tên sản phẩm</th><th>Loại sản phẩm</th><th>Thương hiệu</th>
              <th>Hàng tồn</th><th>Khoảng giá</th><th>Trạng thái</th><th>Hành động</th>
            </tr></thead>
            <tbody>
              <tr v-for="(p, i) in spDong" :key="p.id" @dblclick="openBienThe(p)" title="Double-click để xem biến thể">
                <td>{{ spBd + i + 1 }}</td>
                <td class="fw-semibold">{{ p.ma }}</td>
                <td>{{ p.ten }}</td>
                <td>{{ p.loaiSP || '—' }}</td>
                <td>{{ p.thuongHieu || '—' }}</td>
                <td>{{ rollup(p).tongTon }}</td>
                <td class="text-nowrap">{{ khoangGia(p) }}</td>
                <td><span class="ds-tt" :class="(Number(rollup(p).tongTon) || 0) > 0 ? 'con' : 'het'">{{ (Number(rollup(p).tongTon) || 0) > 0 ? 'Còn hàng' : 'Hết hàng' }}</span></td>
                <td>
                  <button class="btn btn-sm ds-mat" :title="`Xem chi tiết ${p.ma}`" :aria-label="`Xem chi tiết ${p.ma}`" @click.stop="xemSP(p)" @dblclick.stop data-testid="sp-mat">
                    <i class="bi bi-eye"></i>
                  </button>
                </td>
              </tr>
              <tr v-if="spRows.length === 0"><td colspan="9" class="text-center text-muted py-4">Không có sản phẩm</td></tr>
            </tbody>
          </table>
        </div>
        <div class="d-flex align-items-end gap-3 flex-wrap">
          <PhanTrang class="flex-grow-1" :trang="spTrang" :so-muc="spRows.length" :moi-trang="spSoDong" nhan="Phân trang sản phẩm" @doi="spTrang = $event" />
          <select class="form-select form-select-sm ds-so-dong" v-model.number="spSoDong" aria-label="Số bản ghi / trang" data-testid="sp-so-dong">
            <option v-for="n in SO_DONG" :key="n" :value="n">{{ n }} bản ghi / trang</option>
          </select>
        </div>
      </div>
      <QrScanner v-model:open="quetMo" @detected="daQuet" />
    </div>

    <!-- ==================== TAB 2: SẢN PHẨM CHI TIẾT ==================== -->
    <div v-show="tab === 'chitiet'" class="sp-grid">
      <div class="sp-master">
        <div class="card sp-panel">
          <header class="sp-panel-head flex-wrap gap-2">
            <h6 class="sp-title">CHI TIẾT SẢN PHẨM</h6>
            <div class="d-flex gap-2 align-items-center flex-wrap">
              <select class="form-select form-select-sm" style="width:220px" v-model="ctFilterProductId">
                <option :value="null">Tất cả sản phẩm</option>
                <option v-for="p in filtered" :key="p.id" :value="p.id">{{ p.ten }}</option>
              </select>
              <span v-if="ctFilterProductId != null" class="badge bg-primary-subtle text-primary-emphasis border ct-filter-chip">
                {{ ctFilterProductLabel }}
                <button type="button" class="ct-filter-chip-x" @click="ctClearProductFilter" title="Bỏ lọc theo sản phẩm">✕</button>
              </span>
              <div class="input-group input-group-sm sp-search">
                <span class="input-group-text bg-white"><i class="bi bi-search"></i></span>
                <input class="form-control" v-model="ctSearch" placeholder="Tìm sản phẩm chi tiết" />
              </div>
              <button class="btn btn-sm btn-primary" @click="nhieuBtOpen = true"><i class="bi bi-grid-3x3-gap"></i> Thêm nhiều biến thể</button>
            </div>
          </header>
          <div class="table-scroll" style="height: 460px">
            <table class="table table-sm table-hover align-middle sp-table mb-0">
              <thead><tr>
                <th class="text-center">STT</th><th>Mã SP</th><th>Tên sp</th><th>Màu sắc</th>
                <th>Kích cỡ</th><th class="text-end">Đơn giá</th><th class="text-end">Giá nhập</th><th class="text-end">Tồn</th><th>Trạng thái</th>
              </tr></thead>
              <tbody>
                <tr v-for="(r, i) in ctDong" :key="r.key" :class="{ 'row-active': r.key === ctSelectedKey }" @click="selectCT(r)">
                  <td class="text-center">{{ ctBd + i + 1 }}</td><td class="fw-medium">{{ r.ma }}</td><td>{{ r.tenSP }}</td>
                  <td>{{ r.mau }}</td><td>{{ r.size }}</td><td class="text-end">{{ vnd(r.gia) }}</td>
                  <td class="text-end">{{ r.giaNhap === '' ? '—' : vnd(r.giaNhap) }}</td><td class="text-end">{{ r.ton }}<i v-if="ctSapHet(r)" class="bi bi-exclamation-triangle-fill text-warning ms-1" :title="`Dưới mức tối thiểu ${r.tonToiThieu}`"></i></td><td>{{ nhanTrangThai(r.trangThai) }}</td>
                </tr>
                <tr v-if="ctRows.length === 0"><td colspan="9" class="text-center text-muted py-3">Không có biến thể</td></tr>
              </tbody>
            </table>
          </div>
          <PhanTrang :trang="ctTrang" :so-muc="ctRows.length" :moi-trang="15" don-vi="biến thể" nhan="Phân trang biến thể" @doi="ctTrang = $event" />
          <footer class="sp-master-foot">
            <button class="btn btn-sm btn-outline-secondary" @click="openCtRecycle">Xem danh sách bị ẩn</button>
          </footer>
        </div>
      </div>

      <div class="sp-detail">
        <div class="sp-tab-r">{{ ctForm.idSpct ? 'Sửa biến thể' : 'Thêm biến thể' }}</div>
        <div class="sp-panel-green">
          <h6 class="green-title">Thông tin biến thể</h6>
          <div class="green-img">
            <button type="button" class="img-choose" @click="ctImgOpen = true" title="Chọn ảnh">
              <img :src="ctForm.imageUrl || PLACEHOLDER" alt="" @error="onImgError">
              <span class="img-choose-overlay"><i class="bi bi-images"></i> Chọn ảnh</span>
            </button>
            <div class="mt-2">
              <button type="button" class="btn btn-sm btn-light" @click="ctTriggerUpload">
                <i class="bi bi-upload"></i> Tải ảnh từ máy
              </button>
              <input ref="ctFileInput" type="file" accept="image/png,image/jpeg" class="d-none" @change="ctUploadImage">
            </div>
          </div>
          <dl class="green-fields">
            <!-- Luôn cho chọn, kể cả khi đang chọn một biến thể: nếu khoá lại thì không
                 thể "Tạo mới" một biến thể cho sản phẩm khác từ nội dung đang có. -->
            <div class="gf"><dt>Sản phẩm <span class="req">*</span></dt><dd>
              <select class="form-select form-select-sm" v-model="ctForm.idSanPham">
                <option value="">-- Chọn sản phẩm --</option>
                <option v-for="p in filtered" :key="p.id" :value="p.id">{{ p.ma }} · {{ p.ten }}</option>
              </select>
            </dd></div>
            <!-- Mã biến thể do server sinh: SPCT<id>-<mã màu>-<mã cỡ>. Trước đây là ô
                 nhập tự do và mọi biến thể của cùng sản phẩm dùng chung một mã. -->
            <div class="gf"><dt>Mã biến thể</dt><dd>
              <p class="ins-static" :class="{ 'chua-co': !ctForm.ma }">{{ ctForm.ma || 'Tự sinh khi lưu' }}</p>
            </dd></div>
            <div class="gf"><dt>Màu sắc <span class="req">*</span></dt><dd><AppSelect v-model="ctForm.mau" :options="mauSacList" /></dd></div>
            <div class="gf"><dt>Kích cỡ <span class="req">*</span></dt><dd><AppSelect v-model="ctForm.size" :options="kichThuocList" /></dd></div>
            <div class="gf"><dt>Đơn giá (bán) <span class="req">*</span></dt><dd><ONhapTien class="form-control form-control-sm text-end" :class="{ 'is-invalid': !(Number(ctForm.gia) > 0) }" v-model="ctForm.gia" /></dd></div>
            <div class="gf"><dt>Giá nhập (vốn)</dt><dd><ONhapTien class="form-control form-control-sm text-end" :class="{ 'is-invalid': ctForm.giaNhap !== '' && Number(ctForm.giaNhap) < 0 }" v-model="ctForm.giaNhap" placeholder="Bỏ trống nếu chưa có" /></dd></div>
            <div class="gf"><dt>Số lượng tồn <span class="req">*</span></dt><dd><input type="number" min="0" class="form-control form-control-sm text-end" :class="{ 'is-invalid': !ctForm.idSpct && !(Number(ctForm.ton) > 0) }" v-model.number="ctForm.ton"></dd></div>
            <div class="gf"><dt>Tồn tối thiểu</dt><dd><input type="number" min="0" class="form-control form-control-sm text-end" :class="{ 'is-invalid': !(Number(ctForm.tonToiThieu) >= 0) }" v-model.number="ctForm.tonToiThieu" title="Tồn bằng hoặc dưới mức này thì báo sắp hết hàng"></dd></div>
            <div class="gf"><dt>Trạng thái</dt><dd>
              <select class="form-select form-select-sm" v-model.number="ctForm.trangThai">
                <option v-for="t in TRANG_THAI_BIEN_THE" :key="t.value" :value="t.value">{{ t.label }}</option>
              </select>
            </dd></div>
            <div class="gf"><dt>Dự kiến ra mắt</dt><dd><input type="date" class="form-control form-control-sm" v-model="ctForm.ngayDuKienRaMat"></dd></div>
            <div class="gf"><dt>Dự kiến có hàng</dt><dd><input type="date" class="form-control form-control-sm" v-model="ctForm.ngayDuKienCoHang"></dd></div>
          </dl>
          <p class="ct-hint">
            Biến thể phải có màu, kích cỡ và đơn giá &gt; 0. Đang bán cần số lượng &gt; 0;
            chưa có hàng thì chọn Đặt trước và nhập ngày dự kiến có hàng để khách đặt trước.
          </p>
          <div class="ct-nhapkho" v-if="ctForm.idSpct">
            <button class="btn btn-sm btn-light" @click="ctTaoPhieuNhap"><i class="bi bi-box-arrow-in-down"></i> Tạo phiếu nhập</button>
            <button class="btn btn-sm btn-light" @click="ctLsOpen = true"><i class="bi bi-clock-history"></i> Lịch sử tồn</button>
          </div>
        </div>
        <div class="green-actions">
          <button class="btn btn-primary w-100" @click="ctTaoMoi">Tạo mới</button>
          <button class="btn btn-primary w-100" :disabled="!ctForm.idSpct" @click="ctLuu">Lưu (Sửa)</button>
          <button class="btn btn-primary w-100" @click="ctLamMoi">Làm mới</button>
          <button class="btn btn-outline-danger w-100" :disabled="!ctForm.idSpct" @click="ctAn">Ẩn (Xóa mềm)</button>
        </div>
      </div>
    </div>

    <!-- Danh mục / Thuộc tính: gộp vào đây thay vì màn riêng. Lazy bằng v-if để
         panel chỉ gọi API khi người dùng thực sự mở tab. -->
    <div v-if="tab === 'nhapkho'"><NhapKhoPanel :key="nkThemTruoc?.idSpct ?? 'nk'" :bien-the="ctTatCa" :them-truoc="nkThemTruoc" @changed="load" /></div>
    <LichSuTonModal v-model:open="ctLsOpen" :id-spct="ctForm.idSpct" :nhan="ctForm.ma" />
    <div v-if="tab === 'danhgia'"><DanhGiaPanel :tu-khoa="dgTuKhoa" /></div>

    <!-- Chi tiết sản phẩm (UC-AD-37) — mở bằng nút mắt ở từng dòng hoặc "Thêm sản phẩm". -->
    <SanPhamModal v-model:open="spModalOpen" v-model:form="spForm" :ds="dsLuaChon"
                  @luu="spLuu" @tao-moi="spTaoMoi" @an="spAn" @them-bien-the="themBienTheCho" @xem-bien-the="p => { spModalOpen = false; openBienThe(p) }" @xem-danh-gia="xemDanhGia" />

    <ImagePicker v-model:open="ctImgOpen" v-model="ctForm.imageUrl" />

    <TaoNhieuBienThe v-model:open="nhieuBtOpen" :san-phams="filtered" :id-san-pham="ctFilterProductId ?? (ctForm.idSanPham || null)"
                     :maus="mauSacList" :sizes="kichThuocList" @xong="xongNhieuBienThe" />

    <!-- Thùng rác: biến thể / sản phẩm đã ẩn (xóa mềm) -->
    <ThungRacModal ref="ctThungRac" tieu-de="Biến thể đã ẩn" rong="Không có biến thể nào bị ẩn."
                   loi-tai="Không tải được danh sách biến thể bị ẩn" :tai="bienTheApi.recycle" :khoi-phuc="r => bienTheApi.restore(r.id)" @da-khoi-phuc="load">
      <template #dau><th>Mã biến thể</th><th>Sản phẩm</th><th>Màu</th><th>Cỡ</th><th class="text-end">Đơn giá</th><th class="text-end">Tồn</th></template>
      <template #dong="{ r }">
        <td class="fw-semibold">{{ r.ma }}</td><td>{{ r.tenSanPham || '—' }}</td>
        <td>{{ r.mau || '—' }}</td><td>{{ r.size || '—' }}</td>
        <td class="text-end">{{ vnd(r.gia) }}</td><td class="text-end">{{ r.ton }}</td>
      </template>
    </ThungRacModal>
    <ThungRacModal ref="spThungRac" tieu-de="Sản phẩm đã ẩn" rong="Không có sản phẩm nào bị ẩn."
                   :tai="sanPhamApi.recycle" :khoi-phuc="r => sanPhamApi.restore(r.ma)" :khoa="r => r.id ?? r.ma" @da-khoi-phuc="load">
      <template #dau><th>Mã</th><th>Tên sản phẩm</th><th>Thương hiệu</th></template>
      <template #dong="{ r }"><td class="fw-semibold">{{ r.ma }}</td><td>{{ r.ten }}</td><td>{{ r.thuongHieu }}</td></template>
    </ThungRacModal>
  </AppShell>
</template>

<style scoped>
/* #170: danh sách sản phẩm theo mẫu */
.ds-head { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; margin-bottom: 16px; }
.ds-title { margin: 0; font-weight: 700; color: var(--c-text); display: flex; align-items: center; }
.ds-card { padding: 14px 16px; border: 1px solid var(--c-border); }
.ds-loc-head { width: 100%; display: flex; justify-content: space-between; align-items: center; border: 0; border-radius: 6px; background: #1F2933; color: #fff; padding: 10px 14px; font-weight: 600; font-size: 14px; }
.ds-loc-head small { font-weight: 400; font-size: 11.5px; opacity: .85; }
.ds-loc { padding: 14px 4px 0; }
.ds-loc .form-label { font-size: 13px; margin-bottom: 4px; }
.ds-loc-grid { display: grid; grid-template-columns: 2fr 1.2fr 1.2fr; gap: 14px 20px; }
.ds-gia { color: var(--c-primary); }
.ds-range { position: relative; height: 26px; }
.ds-range-ray, .ds-range-chon { position: absolute; top: 11px; height: 4px; border-radius: 2px; }
.ds-range-ray { left: 0; right: 0; background: #E5E9EF; }
.ds-range-chon { background: var(--c-primary); }
.ds-range input[type=range] { position: absolute; left: 0; top: 4px; width: 100%; margin: 0; background: none; pointer-events: none; -webkit-appearance: none; appearance: none; height: 18px; }
.ds-range input[type=range]::-webkit-slider-thumb { pointer-events: auto; -webkit-appearance: none; width: 16px; height: 16px; border-radius: 50%; background: #fff; border: 2px solid var(--c-primary); cursor: pointer; }
.ds-range input[type=range]::-moz-range-thumb { pointer-events: auto; width: 14px; height: 14px; border-radius: 50%; background: #fff; border: 2px solid var(--c-primary); cursor: pointer; }
.ds-tong { font-weight: 700; margin-bottom: 10px; }
.ds-table thead th { background: #1F2933; color: #fff; font-size: 13px; font-weight: 600; text-align: center; white-space: nowrap; padding: 11px 8px; }
.ds-table tbody td { text-align: center; font-size: 13.5px; padding: 11px 8px; }
.ds-tt { display: inline-block; font-size: 11.5px; font-weight: 600; padding: 3px 10px; border-radius: 6px; }
.ds-tt.con { background: #DCFCE7; color: #15803D; }
.ds-tt.het { background: #FEE2E2; color: #B91C1C; }
.ds-mat { border: 1px solid var(--c-primary); color: var(--c-primary); background: #fff; width: 34px; height: 30px; display: inline-flex; align-items: center; justify-content: center; }
.ds-mat:hover { background: var(--c-primary-subtle, #E8F0FC); }
.ds-khac { position: absolute; right: 0; top: calc(100% + 4px); z-index: 20; }
.ds-so-dong { width: auto; margin-top: 18px; }
@media (max-width: 992px) { .ds-loc-grid { grid-template-columns: 1fr; } }
.sp-tabs { display: flex; gap: 4px; margin-bottom: 12px; }
.sp-tab {
  padding: 8px 20px;
  border: 1px solid var(--c-border);
  border-bottom: none;
  border-radius: var(--radius-sm) var(--radius-sm) 0 0;
  background: #eef1f4; color: var(--c-text-muted); font-weight: 500; cursor: pointer;
}
.sp-tab.active { background: var(--c-primary); color: #fff; border-color: var(--c-primary); }
.req { color: #ffd9d9; font-weight: 700; }
/* Giá trị chỉ đọc do server sinh (mã). Là <p>, không phải input đã disable. */
.ins-static { margin: 0; padding: 6px 0; font-size: 13px; font-weight: 600; letter-spacing: .3px; word-break: break-all; }
.ins-static.chua-co { font-weight: 400; opacity: .75; font-style: italic; }
.ct-hint { margin: 10px 0 0; font-size: 12px; line-height: 1.45; opacity: .9; }

.btn-eye { color: var(--c-primary); border: 1px solid var(--c-border); background: #fff; }
.btn-eye:hover { background: var(--c-primary-subtle); color: var(--c-primary); }
.row-active .btn-eye { border-color: #fff; }

.ct-nhapkho { display: flex; align-items: center; gap: 8px; margin-top: 12px; padding-top: 10px; border-top: 1px solid rgba(255,255,255,.25); font-size: 13px; }

.sp-grid { display: grid; grid-template-columns: minmax(0, 1fr) 400px; gap: 16px; align-items: start; }
.sp-master { min-width: 0; }
.sp-panel { padding: 10px 12px; }
.sp-panel-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 8px; }
.sp-title { margin: 0; font-weight: 700; letter-spacing: .3px; }
.sp-search { max-width: 280px; }
.ct-filter-chip { display: inline-flex; align-items: center; gap: 6px; font-weight: 500; }
.ct-filter-chip-x { border: none; background: none; padding: 0; line-height: 1; color: inherit; cursor: pointer; font-size: 12px; }

.table-scroll { overflow: auto; border: 1px solid var(--c-border); border-radius: var(--radius-sm); }
.sp-table { min-width: 640px; }
.sp-table thead th {
  position: sticky; top: 0; z-index: 1;
  background: var(--c-primary); color: #fff; font-weight: 600; font-size: 12px; white-space: nowrap;
}
.sp-table tbody td { font-size: 13px; }
.sp-table tbody tr { cursor: pointer; }
.row-active > td { background: var(--c-primary); color: #fff; }
.sp-master-foot { display: flex; justify-content: center; margin-top: 8px; }

/* right inspector */
.sp-detail { position: sticky; top: 16px; }
.sp-tab-r {
  display: inline-block; padding: 6px 18px; background: #eef1f4; color: var(--c-text-muted);
  border: 1px solid var(--c-border); border-bottom: none;
  border-radius: var(--radius-sm) var(--radius-sm) 0 0; font-weight: 500;
}
.sp-panel-green {
  background: var(--c-primary); color: #fff; padding: 14px;
  border-radius: 0 var(--radius) var(--radius) var(--radius);
}
.green-title { font-weight: 700; margin: 0 0 12px; }
.green-img { text-align: center; margin-bottom: 12px; }
.img-choose {
  position: relative; display: inline-block; border: none; padding: 0;
  background: #fff; border-radius: var(--radius-sm); cursor: pointer; overflow: hidden;
}
.img-choose img { max-height: 120px; max-width: 100%; padding: 6px; display: block; }
.img-choose-overlay {
  position: absolute; inset: 0; display: flex; align-items: center; justify-content: center; gap: 6px;
  background: rgba(15,82,186, 0.72); color: #fff; font-size: 13px; font-weight: 600;
  opacity: 0; transition: opacity var(--transition);
}
.img-choose:hover .img-choose-overlay { opacity: 1; }

.green-fields { display: flex; flex-direction: column; gap: 8px; margin: 0; }
.gf { display: grid; grid-template-columns: 120px 1fr; align-items: center; gap: 8px; }
.gf dt { font-weight: 500; font-size: 13px; opacity: .95; }
.gf dd { margin: 0; }


.green-actions { display: flex; flex-direction: column; gap: 8px; margin-top: 14px; }
.green-actions .btn-primary { background: #fff; color: var(--c-primary); border-color: #fff; font-weight: 600; }
.green-actions .btn-primary:hover:not(:disabled) { background: #f0f0f0; }
.green-actions .btn-outline-danger { background: #fff; color: var(--c-danger); border-color: var(--c-danger); font-weight: 600; }
.green-actions .btn-light:disabled { opacity: .5; }

@media (max-width: 992px) {
  .sp-grid { grid-template-columns: 1fr; }
  .sp-detail { position: static; }
}
</style>
