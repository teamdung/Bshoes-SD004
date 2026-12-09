<script setup>
// Màn Sản phẩm (trang người bán): Danh sách sản phẩm (#170), Danh sách biến thể (#173, DanhSachBienThe),
// Nhập kho, Đánh giá — chọn bằng ?tab=. Thêm mới / nút mắt mở trang riêng SanPhamFormView (#172).
import { ref, computed, watch } from 'vue'
import AppShell from '../components/layout/AppShell.vue'
import QrScanner from '../components/ui/QrScanner.vue'
import DemoDataBanner from '../components/ui/DemoDataBanner.vue'
import DanhGiaPanel from '../components/panels/DanhGiaPanel.vue'
import { useSanPham } from '../composables/useSanPham'
import { useToast } from '../composables/useToast'
import { crudErrorMessage } from '../composables/useCrud'
import { vnd } from '../utils/format'
import { downloadJson, stamp } from '../utils/csv'
import { sanPhamApi } from '../api/sanPham'
import { rollup, khoangGia, LOC_SO_LUONG, giaToiDa, locSanPham, timTheoMaQuet, csvSanPham, luaChonLoc } from '../utils/sanPhamQl'
import ThungRacModal from '../components/san-pham/ThungRacModal.vue'
import NhapKhoPanel from '../components/panels/NhapKhoPanel.vue'
import PhanTrang from '../components/ui/PhanTrang.vue'
import { usePhanTrang } from '../composables/usePhanTrang'
import { useRoute, useRouter } from 'vue-router'
import DanhSachBienThe from '../components/san-pham/DanhSachBienThe.vue'
import { traiPhang } from '../utils/bienTheQl'

const {
  filtered, load, add, isDemo, dangHoatDong,
  thuongHieuList, chatLieuList, loaiSanPhamList, kieuDangList,
  kieuCoGiayList, kieuDayGiayList, xuatXuList, mauSacList, kichThuocList,
} = useSanPham()
const { notify } = useToast()
// thùng rác (ThungRacModal): nút ở thanh công cụ gọi .mo()
const spThungRac = ref(null)
function openRecycle() { spThungRac.value?.mo() }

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
  delete q.spct; delete q.dg; delete q.sp           // tham số chỉ dùng lúc mở trang
  if (t === 'sanpham') delete q.tab
  else q.tab = t
  router.push({ path: route.path, query: q })
})
const TIEU_DE = { sanpham: 'Danh sách sản phẩm', chitiet: 'Danh sách biến thể', nhapkho: 'Nhập kho', danhgia: 'Đánh giá sản phẩm' }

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
// #265: ô lọc hiện mọi thương hiệu / loại đang hoạt động (kể cả chưa có sản phẩm) + giá trị sản phẩm đang dùng
const spThuongHieu = computed(() => luaChonLoc(dangHoatDong['thuong-hieu'], filtered.value.map(p => p.thuongHieu)))
const spLoai = computed(() => luaChonLoc(dangHoatDong['loai-san-pham'], filtered.value.map(p => p.loaiSP)))
const spRows = computed(() => locSanPham(filtered.value, { ...spLoc.value, giaDen: giaDenHieuLuc.value, giaMax: spGiaMax.value }))
const spSoDong = ref(10)
const { trang: spTrang, dong: spDong, batDau: spBd } = usePhanTrang(spRows, spSoDong)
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
dgTuKhoa.value = String(route.query.dg || '')

function blankSP() {
  return {
    id: null, ma: '', ten: '', loaiSP: '', chatLieu: chatLieuList[0] || '',
    kieuDang: '', coGiay: '', dayGiay: '', thuongHieu: thuongHieuList[0] || '',
    xuatXu: '', moTa: '', imageUrl: '', bienThe: [], anh: [],
  }
}
// #172: Thêm mới / nút mắt mở trang riêng (thay popup cũ)
function xemSP(p) { router.push(`/san-pham/chi-tiet/${p.id}`) }
function moThemSP() { router.push('/san-pham/them') }
// double-click một sản phẩm → Danh sách biến thể lọc theo sản phẩm đó
const btLocSp = ref(route.query.sp ? Number(route.query.sp) : null)
watch(() => route.query.sp, v => { if (v) btLocSp.value = Number(v) })
function openBienThe(p) { btLocSp.value = p.id; tab.value = 'chitiet' }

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

/* ============= Danh sách biến thể (#173) — components/san-pham/DanhSachBienThe.vue ============= */
const dsBienThe = ref(null)
const btDayDu = ref(false)
const ctTatCa = computed(() => traiPhang(filtered.value))   // nguồn cho Nhập kho
// Nhập kho đi qua phiếu nhập (UC-AD-58): mở với biến thể đã chọn sẵn — từ hộp thoại sửa biến thể
// hoặc từ trang Chi tiết sản phẩm (?tab=nhapkho&spct=<id>).
const nkThemTruoc = ref(null)
function moNhapKho(r) { nkThemTruoc.value = { ...r }; tab.value = 'nhapkho' }
watch([() => route.query.spct, ctTatCa], ([id]) => {
  if (!id || nkThemTruoc.value?.idSpct === Number(id)) return
  const r = ctTatCa.value.find(x => x.idSpct === Number(id))
  if (r) nkThemTruoc.value = { ...r }
}, { immediate: true })
</script>

<template>
  <AppShell>
    <DemoDataBanner v-if="isDemo" what="danh sách sản phẩm" @retry="load" />
    <div class="ds-head">
      <h5 class="ds-title" data-testid="sp-tieu-de">
        <button v-if="tab === 'nhapkho' || tab === 'danhgia'" class="btn btn-sm btn-light me-2" title="Quay lại" data-testid="sp-quay-lai" @click="tab = tab === 'nhapkho' ? 'chitiet' : 'sanpham'"><i class="bi bi-arrow-left"></i></button>
        Quản lý sản phẩm / {{ TIEU_DE[tab] }}
      </h5>
      <div v-if="tab === 'chitiet'" class="d-flex gap-2 flex-wrap">
        <button class="btn btn-sm btn-outline-primary" @click="dsBienThe?.moQuet()" data-testid="bt-quet"><i class="bi bi-qr-code-scan"></i> Quét QR</button>
        <button class="btn btn-sm btn-outline-primary" @click="dsBienThe?.taiExcel()" data-testid="bt-excel"><i class="bi bi-download"></i> Tải Excel</button>
        <button class="btn btn-sm" :class="btDayDu ? 'btn-primary' : 'btn-outline-primary'" :aria-pressed="btDayDu" @click="btDayDu = !btDayDu" data-testid="bt-day-du">
          <i class="bi bi-list-check"></i> {{ btDayDu ? 'Ẩn biến thể ngừng bán' : 'Hiển thị đầy đủ biến thể' }}
        </button>
        <button class="btn btn-sm btn-outline-secondary" @click="dsBienThe?.moThungRac()" title="Biến thể đã ẩn (xóa mềm)" data-testid="bt-bi-an"><i class="bi bi-eye-slash"></i> Bị ẩn</button>
        <button class="btn btn-sm btn-secondary" @click="tab = 'sanpham'" data-testid="bt-quay-lai"><i class="bi bi-arrow-left"></i> Quay lại</button>
      </div>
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

    <!-- ==================== DANH SÁCH BIẾN THỂ (#173) ==================== -->
    <div v-if="tab === 'chitiet'">
      <DanhSachBienThe ref="dsBienThe" v-model:id-san-pham="btLocSp" :san-phams="filtered" :maus="mauSacList" :sizes="kichThuocList" :mau-hoat-dong="dangHoatDong['mau-sac']" :size-hoat-dong="dangHoatDong['kich-co']"
                       :day-du="btDayDu" @changed="load" @nhap-kho="moNhapKho" />
    </div>

    <div v-if="tab === 'nhapkho'"><NhapKhoPanel :key="nkThemTruoc?.idSpct ?? 'nk'" :bien-the="ctTatCa" :them-truoc="nkThemTruoc" @changed="load" /></div>
    <div v-if="tab === 'danhgia'"><DanhGiaPanel :tu-khoa="dgTuKhoa" /></div>

    <!-- Thùng rác: biến thể / sản phẩm đã ẩn (xóa mềm) -->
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
