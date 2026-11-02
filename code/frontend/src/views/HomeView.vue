<script setup>
import BrandLogo from '../components/ui/BrandLogo.vue'
import { useChinhSach } from '../composables/useChinhSach'
import { camKetNgan } from '../utils/chinhSach'
import StoreFooter from '../components/ui/StoreFooter.vue'
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { bienTheApi } from '../api/bienThe'
import { loaiSanPhamApi } from '../api/catalog'
import { useCart } from '../composables/useCart'
import { useCustomerAuth } from '../composables/useCustomerAuth'
import { useToast } from '../composables/useToast'
import { useYeuThich } from '../composables/useYeuThich'
import VoucherStrip from '../components/ui/VoucherStrip.vue'
import SaoDiem from '../components/ui/SaoDiem.vue'
import { danhGiaApi } from '../api/danhGia'
import { diemVN } from '../utils/danhGia'
import ToastHost from '../components/ui/ToastHost.vue'   // storefront không nằm trong AppShell nên phải tự gắn
import DatTruocModal from '../components/ui/DatTruocModal.vue'
import { choPhepDatTruoc, choPhepMua, ngayVN, trangThaiSo, TT_DAT_TRUOC } from '../utils/bienThe'
import { tienCocToiThieu } from '../utils/datTruoc'
import DemoDataBanner from '../components/ui/DemoDataBanner.vue'
import ChuongThongBao from '../components/ui/ChuongThongBao.vue'
import { vnd } from '../utils/format'
import { filterByCategory, filterByKeyword, filterByAttrs, uniqueValues, giaHienThi, phanTramGiam } from '../utils/catalog'
import { gioHangApi } from '../api/gioHang'
import { sanPhamPublicApi } from '../api/sanPham'
import FlashSaleBlock from '../components/ui/FlashSaleBlock.vue'
import { duongDanSanPham } from '../utils/slug'
import SanPhamCuon from '../components/ui/SanPhamCuon.vue'
import { docDaXem, ghiDaXem, locDaXem } from '../utils/daXem'
import { apGiaKhuyenMai } from '../utils/chuongTrinh'
import { goiY, themLichSu, docLichSu, ghiLichSu, debounce } from '../utils/timKiem'

const router = useRouter()

const IMG = n => `/images/shoes/img_shoe_${n}.png`
const activeCat = ref(0)   // 0 = "Tất cả" (không lọc)
const sort = ref('hot')
// `kwInput` is what is typed, `kw` is what the grid is filtered by — committed
// by the search button or Enter.
const kwInput = ref('')
const kw = ref('')
// True while `products` holds mockProducts because the API call failed.
const isDemo = ref(false)
// Thẻ sản phẩm không có nút thêm giỏ (UC-AD-35): khách vào trang chi tiết chọn size/màu, số lượng rồi mới thêm.
const { soLuong: cartCount } = useCart()
const { customer, isAuthed, logout, canDangNhap } = useCustomerAuth()
const { notify } = useToast()
// Nút tim (UC-AD-56): khách vãng lai lưu trên máy, đã đăng nhập lưu ở tài khoản.
const { ids: yeuThichIds, laThich, batTatThich } = useYeuThich()
async function bamTim(p) {
  const id = p.idSanPham ?? p.id
  try {
    const thich = await batTatThich(id)
    notify(thich ? (isAuthed.value ? 'Đã thêm vào Yêu thích' : 'Đã thêm vào Yêu thích — đăng nhập để lưu vào tài khoản') : 'Đã bỏ khỏi Yêu thích', 'success')
  } catch {
    notify('Không lưu được Yêu thích, thử lại sau', 'danger')
  }
}

// SALE hiển thị trên tile chỉ mang tính trang trí (backend loai_san_pham
// không lưu %giảm giá riêng) — lặp vòng qua danh sách này theo thứ tự danh mục.
const DECOR_SALE = [50, 30, 40, 25, 35, 45]
const categories = ref([])

async function loadCategories() {
  try {
    const rows = await loaiSanPhamApi.findAll()
    // Danh mục đang tắt (trang_thai = 0) không hiện ở cửa hàng.
    categories.value = (rows || []).filter(c => c.trangThai !== false).map((c, i) => ({
      id: c.id,
      name: c.ten,
      img: IMG(10001 + (i % 6)),
      sale: DECOR_SALE[i % DECOR_SALE.length],
    }))
  } catch (e) {
    console.warn('API offline, categories unavailable', e)
    categories.value = []
  }
}
function categoryCount(id) {
  return products.value.filter(p => p.idLoaiSanPham === id).length
}

const mockProducts = [
  { id: 1, ten: 'Giày thể thao Nike Air Zoom', brand: 'Nike', gia: 200000, sale: 50, ban: 120, ton: 12, img: IMG('10007') },
  { id: 2, ten: 'Giày da Adidas công sở', brand: 'Adidas', gia: 250000, sale: 30, ban: 98, ton: 4, img: IMG('10008') },
  { id: 3, ten: 'Sandal Puma thoáng khí', brand: 'Puma', gia: 320000, sale: 40, ban: 75, ton: 0, img: IMG('10009') },
  { id: 4, ten: 'Dép Gucci thời trang cao cấp', brand: 'Gucci', gia: 350000, sale: 0, ban: 54, ton: 7, img: IMG('10010') },
  { id: 5, ten: 'Giày tây Vans sang trọng', brand: 'Vans', gia: 400000, sale: 35, ban: 63, ton: 0, img: IMG('10011') },
  { id: 6, ten: 'Giày chạy bộ Reebok cổ điển', brand: 'Reebok', gia: 450000, sale: 45, ban: 88, ton: 9, img: IMG('10012') },
  { id: 7, ten: 'Nike Air Max phối màu', brand: 'Nike', gia: 520000, sale: 20, ban: 140, ton: 15, img: IMG('10013') },
  { id: 8, ten: 'Adidas Ultraboost êm chân', brand: 'Adidas', gia: 610000, sale: 15, ban: 110, ton: 3, img: IMG('10014') },
  { id: 9, ten: 'Puma Suede lifestyle', brand: 'Puma', gia: 380000, sale: 30, ban: 66, ton: 0, img: IMG('10015') },
  { id: 10, ten: 'Vans Old Skool canvas', brand: 'Vans', gia: 290000, sale: 25, ban: 132, ton: 6, img: IMG('10016') },
]
const products = ref([])

const brandOf = ten => ['Nike', 'Adidas', 'Puma', 'Gucci', 'Vans', 'Reebok'].find(b => (ten || '').includes(b)) || 'BShoes'

async function loadProducts() {
  try {
    // /store (không phải /pos-products): giữ cả SP hết hàng để khách đặt trước
    const rows = await bienTheApi.store()
    if (rows && rows.length) {
      products.value = rows.map((p, i) => ({
        id: p.id, idSanPham: p.idSanPham, maSanPham: p.maSanPham, ma: p.ma, loaiSP: p.loaiSP,
        ten: p.ten, brand: p.thuongHieu || brandOf(p.ten), gia: p.gia, ton: p.ton ?? 0,
        mau: p.mau, size: p.size,
        trangThai: p.trangThai, ngayDuKienCoHang: p.ngayDuKienCoHang,
        mauSize: [p.mau, p.size].filter(Boolean).join(' / '),
        idLoaiSanPham: p.idLoaiSanPham,
        // Không bịa % giảm giá cho dữ liệu thật: giá cũ / giá sau giảm chỉ hiện khi có
        // chương trình giảm giá thật (chuong_trinh_giam_gia — UC-AD-25).
        sale: 0, ban: 60 + (i * 13) % 90,
        img: p.imageUrl || IMG(10007 + (i % 10)),
      }))
      isDemo.value = false
      loadKhuyenMai()
    } else {
      // Reachable backend with no products is real (empty) data, not an outage.
      products.value = []
      isDemo.value = false
    }
  } catch (e) {
    console.warn('API offline, using mock storefront', e)
    products.value = mockProducts.map(p => ({ ...p, idSanPham: p.id }))
    isDemo.value = true
  }
}
// Sao trên thẻ sản phẩm (UC-AD-44): điểm trung bình + số đánh giá thật, theo id sản phẩm.
const danhGiaSp = ref(new Map())
async function loadDanhGia() {
  try { danhGiaSp.value = new Map(((await danhGiaApi.tongHop()) || []).map(t => [t.idSanPham, t])) } catch { danhGiaSp.value = new Map() }
}
onMounted(() => { loadProducts(); loadCategories(); loadFlashSale(); loadDanhGia() })
// Cam kết freeship / đổi trả lấy từ chính sách thật (UC-AD-48), không ghi cứng.
const { chinhSach } = useChinhSach()
const camKet = computed(() => camKetNgan(chinhSach.value))

// ---- Flash Sale (UC-AD-55): dữ liệu thật từ chương trình giảm giá đang / sắp chạy ----
const flashSale = ref(null)
async function loadFlashSale() {
  try { flashSale.value = await sanPhamPublicApi.flashSale() }
  catch (e) { flashSale.value = null }      // không có / lỗi thì ẩn khối, trang vẫn chạy
}
// Banner: chương trình đang chạy giảm sâu nhất (để hiện "giảm đến X%"); không có thì banner thường.
const flashNoiBat = computed(() => {
  const ds = (flashSale.value?.chuongTrinh || []).filter(c => c.dangChay && c.phanTramToiDa > 0)
  return ds.sort((a, b) => b.phanTramToiDa - a.phanTramToiDa)[0] || null
})
// Chương trình vừa hết giờ / vừa mở bán: tải lại khối và giá khuyến mãi — giá về bình thường
// hoặc giảm ngay mà không cần tải lại trang.
function flashDoiGio() { loadFlashSale(); loadKhuyenMai() }

// ---- đã xem gần đây (UC-AD-59): chỉ hiện sản phẩm còn mua được ----
const daXemLuu = ref(docDaXem())
const daXem = computed(() => {
  if (isDemo.value || !products.value.length) return []
  const conBan = new Map()
  for (const p of productsKm.value) {
    if (p.idSanPham == null || !choPhepMua(p)) continue
    const cu = conBan.get(p.idSanPham)
    const gia = giaHienThi(p)
    if (!cu || gia < cu.giaTu) conBan.set(p.idSanPham, { giaTu: gia })
  }
  return locDaXem(daXemLuu.value, conBan)
})
function xoaDaXem() { daXemLuu.value = []; ghiDaXem([]) }

// ---- giá sau giảm theo chương trình giảm giá (UC-SP-05 / UC-AD-25) ----
// Cùng API và cùng cách áp giá với giỏ hàng (apGiaKhuyenMai); server tính lại khi đặt hàng.
const kmTheoId = ref({})
async function loadKhuyenMai() {
  const ids = products.value.map(p => p.id)
  const kq = {}
  try {
    for (let i = 0; i < ids.length; i += 100) {   // API nhận tối đa 100 id mỗi lần
      Object.assign(kq, await gioHangApi.giaKhuyenMai(ids.slice(i, i + 100)) || {})
    }
  } catch (e) { console.warn('Không tải được giá khuyến mãi', e) }
  kmTheoId.value = kq
}
const productsKm = computed(() => apGiaKhuyenMai(products.value, kmTheoId.value).dong.map(p =>
  p.km ? { ...p, sale: phanTramGiam(p.gia, p.giaBan) } : { ...p, giaBan: undefined }))

function timKiem(tu) {
  if (typeof tu === 'string') kwInput.value = tu
  kw.value = kwInput.value.trim()
  dongGoiY()
  if (kw.value) {
    lichSu.value = themLichSu(lichSu.value, kw.value)
    ghiLichSu(lichSu.value)
    document.getElementById('products')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }
}
function xoaTimKiem() { kwInput.value = ''; kw.value = ''; goiYDs.value = [] }

// ---- gợi ý khi gõ + lịch sử tìm kiếm (UC-AD-53) ----
// Lọc trên danh sách đã tải nên không gọi API; debounce để gõ nhanh không tính lại mỗi phím.
const lichSu = ref(docLichSu())
const moGoiY = ref(false)
const goiYDs = ref([])
const viTri = ref(-1)          // dòng đang chọn bằng phím lên / xuống
const tinhGoiY = debounce(v => { goiYDs.value = goiY(productsKm.value, v); viTri.value = -1 }, 250)
watch(kwInput, v => tinhGoiY(v))
const dangGoTu = computed(() => kwInput.value.trim().length >= 2)
const hienLichSu = computed(() => moGoiY.value && !dangGoTu.value && lichSu.value.length > 0)
const hienGoiY = computed(() => moGoiY.value && dangGoTu.value)
function dongGoiY() { moGoiY.value = false; viTri.value = -1; tinhGoiY.cancel() }
function roiO() { setTimeout(dongGoiY, 150) }      // để kịp nhận click vào dòng gợi ý
function phimTimKiem(e) {
  const ds = hienGoiY.value ? goiYDs.value : hienLichSu.value ? lichSu.value : []
  if (e.key === 'ArrowDown' && ds.length) { e.preventDefault(); moGoiY.value = true; viTri.value = (viTri.value + 1) % ds.length }
  else if (e.key === 'ArrowUp' && ds.length) { e.preventDefault(); viTri.value = (viTri.value - 1 + ds.length) % ds.length }
  else if (e.key === 'Escape') dongGoiY()
  else if (e.key === 'Enter') {
    if (viTri.value >= 0 && hienGoiY.value) { chonGoiY(goiYDs.value[viTri.value]); return }
    if (viTri.value >= 0 && hienLichSu.value) { timKiem(lichSu.value[viTri.value]); return }
    timKiem()
  }
}
function chonGoiY(g) {
  lichSu.value = themLichSu(lichSu.value, kwInput.value)
  ghiLichSu(lichSu.value)
  dongGoiY()
  router.push(duongDanSanPham(g))
}
function xoaLichSu() { lichSu.value = []; ghiLichSu([]) }
// Không tìm thấy: gợi ý 5 mẫu bán chạy (một thẻ / mẫu).
const banChay = computed(() => {
  const da = new Set()
  return productsKm.value.filter(p => !laHangDatTruoc(p) && choPhepMua(p))
    .sort((a, b) => b.ban - a.ban)
    .filter(p => { const k = p.idSanPham ?? p.id; if (da.has(k)) return false; da.add(k); return true })
    .slice(0, 5)
})

// ---- lọc theo thương hiệu / màu / size / khoảng giá (UC-SP-02) ----
const loc = ref({ thuongHieu: '', mau: '', size: '', giaMin: '', giaMax: '' })
const dangLoc = computed(() => Object.values(loc.value).some(v => v !== '' && v != null))
function xoaLoc() { loc.value = { thuongHieu: '', mau: '', size: '', giaMin: '', giaMax: '' } }
const brandOptions = computed(() => uniqueValues(products.value, 'brand'))
const mauOptions = computed(() => uniqueValues(products.value, 'mau'))
const sizeOptions = computed(() => uniqueValues(products.value, 'size'))
const giaSai = computed(() => {
  const { giaMin, giaMax } = loc.value
  return giaMin !== '' && giaMax !== '' && Number(giaMin) > Number(giaMax)
})

// Hàng chỉ bán qua đặt trước (trạng thái biến thể = Đặt trước) có hàng riêng ở trên,
// không lặp lại trong lưới sản phẩm (UC-AD-31).
const laHangDatTruoc = p => trangThaiSo(p.trangThai) === TT_DAT_TRUOC
// Gom theo sản phẩm (UC-AD-33): một thẻ / mẫu, khách chọn size / màu ở trang chi tiết.
const hangDatTruoc = computed(() => {
  const theoSp = new Map()
  for (const v of productsKm.value.filter(laHangDatTruoc)) {
    const key = v.idSanPham ?? v.id
    const g = theoSp.get(key) || { ...v, idSanPham: key, bienThe: [] }
    g.bienThe.push(v)
    theoSp.set(key, g)
  }
  return [...theoSp.values()].map(g => {
    const giaTu = Math.min(...g.bienThe.map(b => Number(b.gia) || 0))
    const ngay = g.bienThe.map(b => b.ngayDuKienCoHang).filter(Boolean).sort()[0]
    return {
      ...g, gia: giaTu, ngayDuKienCoHang: ngay,
      sizes: [...new Set(g.bienThe.map(b => b.size).filter(Boolean))],
      maus: [...new Set(g.bienThe.map(b => b.mau).filter(Boolean))],
    }
  })
})
const sorted = computed(() => {
  const a = filterByAttrs(
    filterByKeyword(filterByCategory(productsKm.value.filter(p => !laHangDatTruoc(p)), activeCat.value), kw.value),
    loc.value)
  if (sort.value === 'asc') return [...a].sort((x, y) => giaHienThi(x) - giaHienThi(y))
  if (sort.value === 'desc') return [...a].sort((x, y) => giaHienThi(y) - giaHienThi(x))
  return [...a].sort((x, y) => y.ban - x.ban)
})
// Giá gạch ngang: có chương trình thật thì là đơn giá gốc; dữ liệu demo thì suy từ % trang trí.
const oldPrice = p => p.km ? p.gia : Math.round(p.gia / (1 - p.sale / 100))

// ---- đặt trước (pre-order) ----
const preOrder = ref(null)      // biến thể đang đặt, null = đóng modal
// Đặt trước phải đăng nhập (UC-AD-31) — cọc gắn với tài khoản khách.
function openPreOrder(p) { if (canDangNhap(router)) preOrder.value = p }
function closePreOrder() { preOrder.value = null }

// image_url trong dữ liệu có thể trỏ tới file không tồn tại → thay bằng ảnh mẫu (chỉ 1 lần
// để không lặp vô hạn nếu chính ảnh mẫu cũng lỗi).
function anhDuPhong(e) {
  if (e.target.dataset.duPhong) return
  e.target.dataset.duPhong = '1'
  e.target.src = IMG('10001')
}

// ---- xem chi tiết ----
function xemChiTiet(p) {
  if (p.idSanPham) router.push(duongDanSanPham(p))
}
</script>

<template>
  <div class="store">
    <ToastHost />
    <div v-if="isDemo" class="container pt-2">
      <DemoDataBanner what="danh sách sản phẩm" @retry="loadProducts" />
    </div>
    <!-- utility -->
    <div class="util"><div class="container d-flex justify-content-center justify-content-md-between py-1">
      <div class="d-none d-md-flex gap-3"><a href="#">bshoes.vn</a><a href="#">Tải ứng dụng</a><a href="#">Kết nối</a></div>
      <div class="d-flex gap-3">
        <ChuongThongBao /><router-link to="/hoi-dap"><i class="bi bi-question-circle"></i> Hỗ trợ</router-link>
        <template v-if="isAuthed">
          <router-link :to="{ path: '/tai-khoan', query: { tab: 'don-hang' } }"><i class="bi bi-receipt"></i> Đơn hàng của tôi</router-link>
          <router-link :to="{ path: '/tai-khoan', query: { tab: 'dia-chi' } }"><i class="bi bi-geo-alt"></i> Địa chỉ của tôi</router-link>
          <router-link :to="{ path: '/tai-khoan', query: { tab: 'yeu-thich' } }"><i class="bi bi-heart"></i> Yêu thích ({{ yeuThichIds.length }})</router-link>
          <router-link to="/tai-khoan" class="text-success"><i class="bi bi-person-circle"></i> {{ customer?.ten }}</router-link>
          <a href="#" @click.prevent="logout"><i class="bi bi-box-arrow-right"></i> Đăng xuất</a>
        </template>
        <template v-else>
          <router-link to="/dang-nhap"><i class="bi bi-box-arrow-in-right"></i> Đăng nhập</router-link>
          <router-link to="/dang-ky"><i class="bi bi-person-plus"></i> Đăng ký</router-link>
        </template>
      </div>
    </div></div>

    <!-- header -->
    <header class="shop-head py-3"><div class="container head-row d-flex align-items-center gap-4">
      <router-link to="/home" class="brand text-nowrap"><BrandLogo :size="42" khau-hieu="Bee Shoes · giày chính hãng" /></router-link>
      <div class="search-box flex-grow-1">
        <div class="search-wrap input-group">
          <input class="form-control" v-model="kwInput" @keydown="phimTimKiem" @focus="moGoiY = true" @input="moGoiY = true" @blur="roiO"
                 placeholder="Tìm giày, thương hiệu, mã sản phẩm..." aria-label="Tìm kiếm sản phẩm"
                 role="combobox" aria-autocomplete="list" :aria-expanded="hienGoiY || hienLichSu" aria-controls="goi-y-tim-kiem">
          <button class="btn px-4" @click="timKiem()" aria-label="Tìm"><i class="bi bi-search"></i></button>
        </div>
        <div v-if="hienGoiY || hienLichSu" id="goi-y-tim-kiem" class="suggest" role="listbox">
          <template v-if="hienLichSu">
            <div class="suggest-head"><span>Tìm kiếm gần đây</span><a href="#" @mousedown.prevent="xoaLichSu">Xóa</a></div>
            <div v-for="(h, i) in lichSu" :key="h" class="suggest-row" :class="{ on: i === viTri }" role="option"
                 @mousedown.prevent="timKiem(h)"><i class="bi bi-clock-history text-muted"></i> {{ h }}</div>
          </template>
          <template v-else>
            <div v-for="(g, i) in goiYDs" :key="g.idSanPham" class="suggest-row" :class="{ on: i === viTri }" role="option"
                 @mousedown.prevent="chonGoiY(g)">
              <img :src="g.img" :alt="g.ten" loading="lazy" @error="anhDuPhong">
              <span class="flex-grow-1 text-truncate">{{ g.ten }}</span>
              <b class="text-nowrap" style="color:#0F52BA">{{ vnd(g.gia) }}</b>
            </div>
            <div v-if="!goiYDs.length" class="suggest-row text-muted">Không có gợi ý cho "{{ kwInput.trim() }}"</div>
            <div class="suggest-row suggest-all" @mousedown.prevent="timKiem()"><i class="bi bi-search"></i> Tìm "{{ kwInput.trim() }}"</div>
          </template>
        </div>
      </div>
      <router-link to="/" class="icon-btn" title="Trang quản trị"><i class="bi bi-speedometer2"></i></router-link>
      <router-link to="/gio-hang" class="icon-btn" title="Giỏ hàng của tôi">
        <i class="bi bi-cart3"></i><span class="dot" v-if="cartCount">{{ cartCount }}</span>
      </router-link>
    </div></header>

    <!-- category nav -->
    <nav class="catnav"><div class="container d-flex">
      <a href="#products" :class="{active:activeCat===0}" @click.prevent="activeCat=0">Tất cả</a>
      <a v-for="c in categories" :key="c.id" href="#products" :class="{active:c.id===activeCat}" @click.prevent="activeCat=c.id">{{ c.name }}</a>
    </div></nav>

    <div class="container py-4">
      <!-- hero -->
      <div class="hero p-4 p-md-5 mb-4 d-flex align-items-center justify-content-between flex-wrap">
        <div class="hero-text" style="max-width:540px">
          <template v-if="flashNoiBat">
            <a href="#flash-sale" class="badge badge-sale mb-2 text-decoration-none"><i class="bi bi-lightning-charge-fill"></i> FLASH SALE · {{ flashNoiBat.ten }}</a>
            <h1 class="fw-bold mb-2">Giày chính hãng<br>giảm đến <span class="text-warning">{{ flashNoiBat.phanTramToiDa }}%</span></h1>
          </template>
          <template v-else>
            <span class="badge badge-sale mb-2">HÀNG CHÍNH HÃNG</span>
            <h1 class="fw-bold mb-2">Giày chính hãng<br>giá tốt mỗi ngày</h1>
          </template>
          <p class="mb-3 opacity-75">Nike · Adidas · Puma · New Balance · Converse · Hoka<template v-if="camKet"> — {{ camKet }}</template>.</p>
          <div class="d-flex flex-wrap gap-2">
            <a href="#products" class="btn btn-mua px-4">Mua ngay <i class="bi bi-arrow-right"></i></a>
            <a href="#flash-sale" v-if="flashNoiBat" class="btn btn-hero-phu px-4"><i class="bi bi-lightning-charge"></i> Xem flash sale</a>
          </div>
          <div class="hero-cam-ket d-flex flex-wrap gap-3 mt-4">
            <span><i class="bi bi-patch-check-fill"></i> 100% chính hãng</span>
            <span><i class="bi bi-arrow-repeat"></i> Đổi trả dễ dàng</span>
            <span><i class="bi bi-truck"></i> Giao hàng toàn quốc</span>
          </div>
        </div>
        <div class="hero-san-khau d-none d-md-flex"><img class="hero-img" :src="IMG('10005')" alt="Giày nổi bật"></div>
      </div>

      <!-- flash sale (UC-AD-55) — ẩn khi không có chương trình nào đang / sắp chạy -->
      <FlashSaleBlock :du-lieu="flashSale" @doi-gio="flashDoiGio" />

      <!-- categories -->
      <div class="sec p-3 p-md-4 mb-4">
        <div class="d-flex justify-content-between align-items-center mb-3">
          <h5 class="fw-bold mb-0">Danh mục giày</h5>
          <a href="#products" class="text-decoration-none" style="color:#0F52BA">Xem tất cả <i class="bi bi-chevron-right"></i></a>
        </div>
        <div class="row row-cols-3 row-cols-md-6 g-2">
          <div class="col" v-for="c in categories" :key="c.id">
            <a href="#products" class="cat-tile" @click.prevent="activeCat=c.id">
              <div class="cat-thumb"><img :src="c.img" :alt="c.name" loading="lazy"><span class="sale">SALE -{{ c.sale }}%</span></div>
              <div class="cat-name">{{ c.name }}</div><div class="text-muted" style="font-size:11px">{{ categoryCount(c.id) }} mẫu</div>
            </a>
          </div>
        </div>
      </div>

      <!-- hàng chỉ bán qua đặt trước, cọc 15% (UC-AD-31) -->
      <div v-if="hangDatTruoc.length" class="sec p-3 p-md-4 mb-3 pre-sec" id="dat-truoc">
        <div class="d-flex align-items-baseline gap-2 mb-1 flex-wrap">
          <span class="fw-bold fs-6"><i class="bi bi-bookmark-star-fill"></i> Hàng đặt trước – sắp ra mắt</span>
          <span class="ms-auto text-muted small">{{ hangDatTruoc.length }} mẫu</span>
        </div>
        <p class="text-muted small mb-3">Chưa mở bán: đặt cọc <b>15%</b> để giữ hàng, trả phần còn lại khi nhận.</p>
        <div class="row row-cols-2 row-cols-md-3 row-cols-lg-5 g-3">
          <div class="col" v-for="p in hangDatTruoc" :key="p.idSanPham">
            <div class="p-card">
              <div class="p-thumb" @click="xemChiTiet(p)" style="cursor:pointer">
                <span class="tag-pre">ĐẶT TRƯỚC</span>
                <img :src="p.img" :alt="p.ten" loading="lazy" @error="anhDuPhong">
              </div>
              <div class="p-body">
                <div class="p-brand">{{ p.brand }}</div>
                <div class="p-name p-link" @click="xemChiTiet(p)">{{ p.ten }}</div>
                <div class="text-muted small" v-if="p.maus.length > 1">Màu: {{ p.maus.join(' · ') }}</div>
                <div class="text-muted small" v-if="p.sizes.length">Size: {{ p.sizes.join(' · ') }}</div>
                <div class="p-price mt-1"><span v-if="p.bienThe.length > 1" class="small fw-normal text-muted">Từ </span>{{ vnd(p.gia) }}</div>
                <div class="small text-muted">Cọc từ <b>{{ vnd(tienCocToiThieu(p.gia)) }}</b></div>
                <button class="btn btn-pre w-100 mt-2" @click="xemChiTiet(p)">
                  <i class="bi bi-bookmark-star"></i> Chọn size &amp; đặt trước
                </button>
                <div v-if="p.ngayDuKienCoHang" class="small text-muted mt-1 text-center">
                  Dự kiến có hàng {{ ngayVN(p.ngayDuKienCoHang) }}
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- mã giảm giá, lưu vào ví (UC-AD-54) -->
      <VoucherStrip class="sec p-3 p-md-4 mb-3" />

      <!-- đã xem gần đây (UC-AD-59) -->
      <div v-if="daXem.length" class="sec p-3 p-md-4 mb-3">
        <SanPhamCuon tieu-de="Đã xem gần đây" icon="bi-clock-history" :ds="daXem" xoa-duoc @xoa="xoaDaXem" />
      </div>

      <!-- products -->
      <div class="sec p-3 p-md-4" id="products">
        <div class="sortbar d-flex align-items-center gap-2 mb-3 flex-wrap">
          <span class="fw-bold me-2">Sản phẩm</span><span class="text-muted">Sắp xếp theo:</span>
          <a href="#" :class="{active:sort==='hot'}" @click.prevent="sort='hot'">Bán chạy</a> |
          <a href="#" :class="{active:sort==='asc'}" @click.prevent="sort='asc'">Giá thấp → cao</a> |
          <a href="#" :class="{active:sort==='desc'}" @click.prevent="sort='desc'">Giá cao → thấp</a>
          <span class="ms-auto text-muted small">{{ sorted.length }} sản phẩm</span>
        </div>
        <div v-if="kw" class="d-flex align-items-center gap-2 mb-2 small">
          <span>Kết quả cho <b>"{{ kw }}"</b></span>
          <button class="btn btn-sm btn-link p-0" @click="xoaTimKiem">Bỏ tìm kiếm</button>
        </div>
        <div v-if="kw && sorted.length === 0" class="not-found text-center py-4">
          <i class="bi bi-search" style="font-size:32px;color:#c3ccd6"></i>
          <div class="fw-semibold mt-2">Không tìm thấy sản phẩm nào cho "{{ kw }}"</div>
          <div class="text-muted small mb-3">Thử từ khóa ngắn hơn, bỏ bớt bộ lọc, hoặc xem các mẫu bán chạy dưới đây.</div>
          <div class="row row-cols-2 row-cols-md-3 row-cols-lg-5 g-3 text-start">
            <div class="col" v-for="p in banChay" :key="p.id">
              <div class="p-card p-link" @click="xemChiTiet(p)">
                <div class="p-thumb"><img :src="p.img" :alt="p.ten" loading="lazy" @error="anhDuPhong"></div>
                <div class="p-body"><div class="p-name">{{ p.ten }}</div><span class="p-price">{{ vnd(giaHienThi(p)) }}</span></div>
              </div>
            </div>
          </div>
        </div>
        <div class="filterbar d-flex align-items-center gap-2 mb-3 flex-wrap">
          <span class="text-muted small"><i class="bi bi-funnel"></i> Lọc:</span>
          <select class="form-select form-select-sm" style="width:150px" v-model="loc.thuongHieu" aria-label="Thương hiệu">
            <option value="">Thương hiệu</option>
            <option v-for="b in brandOptions" :key="b" :value="b">{{ b }}</option>
          </select>
          <select class="form-select form-select-sm" style="width:130px" v-model="loc.mau" aria-label="Màu sắc">
            <option value="">Màu sắc</option>
            <option v-for="m in mauOptions" :key="m" :value="m">{{ m }}</option>
          </select>
          <select class="form-select form-select-sm" style="width:110px" v-model="loc.size" aria-label="Kích cỡ">
            <option value="">Size</option>
            <option v-for="s in sizeOptions" :key="s" :value="s">{{ s }}</option>
          </select>
          <input type="number" min="0" step="10000" class="form-control form-control-sm" style="width:120px"
                 :class="{ 'is-invalid': giaSai }" v-model="loc.giaMin" placeholder="Giá từ">
          <span class="text-muted">–</span>
          <input type="number" min="0" step="10000" class="form-control form-control-sm" style="width:120px"
                 :class="{ 'is-invalid': giaSai }" v-model="loc.giaMax" placeholder="Giá đến">
          <button v-if="dangLoc" class="btn btn-sm btn-outline-secondary" @click="xoaLoc">Xóa lọc</button>
          <span v-if="giaSai" class="small text-danger">Giá từ lớn hơn giá đến</span>
        </div>
        <div class="row row-cols-2 row-cols-md-3 row-cols-lg-5 g-3">
          <div class="col" v-for="p in sorted" :key="p.id">
            <div class="p-card" :class="{ soldout: !choPhepMua(p) }">
              <div class="p-thumb" @click="xemChiTiet(p)" style="cursor:pointer">
                <span class="sale" v-if="p.sale && p.ton > 0">-{{ p.sale }}%</span>
                <span class="tag-pre" v-if="!choPhepMua(p)">{{ choPhepDatTruoc(p) && p.ton > 0 ? 'ĐẶT TRƯỚC' : 'HẾT HÀNG' }}</span>
                <button type="button" class="wish" :class="{ on: laThich(p.idSanPham ?? p.id) }" @click.stop="bamTim(p)"
                        :aria-pressed="laThich(p.idSanPham ?? p.id)" :aria-label="laThich(p.idSanPham ?? p.id) ? `Bỏ ${p.ten} khỏi Yêu thích` : `Thêm ${p.ten} vào Yêu thích`">
                  <i class="bi" :class="laThich(p.idSanPham ?? p.id) ? 'bi-heart-fill' : 'bi-heart'"></i>
                </button>
                <img :src="p.img" :alt="p.ten" loading="lazy" @error="anhDuPhong">
              </div>
              <div class="p-body">
                <div class="p-brand">{{ p.brand }}</div>
                <div class="p-name p-link" @click="xemChiTiet(p)">{{ p.ten }}</div>
                <div class="p-star my-1" v-if="danhGiaSp.get(p.idSanPham)">
                  <SaoDiem :diem="danhGiaSp.get(p.idSanPham).trungBinh" co="12px" />
                  <span class="text-muted ms-1" style="font-size:11px">{{ diemVN(danhGiaSp.get(p.idSanPham).trungBinh) }} ({{ danhGiaSp.get(p.idSanPham).soLuot }})</span>
                </div>
                <div class="p-star my-1 text-muted" v-else style="font-size:11px">Chưa có đánh giá</div>
                <div class="d-flex align-items-baseline gap-2">
                  <span class="p-price">{{ vnd(giaHienThi(p)) }}</span>
                  <span class="p-old" v-if="p.sale && p.ton > 0">{{ vnd(oldPrice(p)) }}</span>
                </div>
                <div v-if="p.km" class="p-km small text-truncate" :title="p.km.tenChuongTrinh">
                  <i class="bi bi-lightning-charge-fill"></i> {{ p.km.tenChuongTrinh }}
                </div>
                <button v-if="!choPhepMua(p) && choPhepDatTruoc(p)" class="btn btn-pre w-100 mt-2" @click="openPreOrder(p)">
                  <i class="bi bi-bookmark-star"></i> Đặt trước – cọc 15%
                </button>
                <div v-if="choPhepDatTruoc(p) && p.ngayDuKienCoHang" class="small text-muted mt-1 text-center">
                  Dự kiến có hàng {{ ngayVN(p.ngayDuKienCoHang) }}
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- modal đặt trước (dùng chung với trang chi tiết) -->
    <DatTruocModal :product="preOrder" @close="closePreOrder" @done="loadProducts" />
    <StoreFooter />
  </div>
</template>

<style scoped>
.store { background: var(--bg-store); min-height:100vh; }
.store a { text-decoration:none; }
.util { background:#EEF2F8; font-size:12px; color:#556; }
.util .d-flex { flex-wrap:wrap; row-gap:2px; }
.util a { color:#556; } .util a:hover { color:#0F52BA; }
.shop-head { position:sticky; top:0; z-index:40; background:rgba(255,255,255,.86); backdrop-filter:saturate(180%) blur(12px); -webkit-backdrop-filter:saturate(180%) blur(12px); border-bottom:1px solid rgba(15,82,186,.08); box-shadow:0 6px 24px rgba(11,52,133,.06); }
.brand { color:#0F52BA; font-weight:800; font-size:26px; letter-spacing:.3px; }
.brand small { color:#9aa4b2; font-weight:500; font-size:12px; }
.search-box { position:relative; }
@media (max-width: 576px) {
  .head-row { flex-wrap:wrap; row-gap:10px !important; column-gap:16px !important; }
  .head-row .brand { margin-right:auto; }
  .head-row .search-box { order:3; flex-basis:100%; }
}
.search-wrap .form-control { border-radius:999px 0 0 999px; background:#F3F6FB; border-color:#E2E8F2; padding-left:18px; }
.search-wrap .form-control:focus { background:#fff; }
.suggest { position:absolute; z-index:30; top:calc(100% + 4px); left:0; right:0; background:#fff; border:1px solid #e5e9ef; border-radius:12px; box-shadow:0 12px 28px rgba(16,24,40,.14); overflow:hidden; }
.suggest-head { display:flex; justify-content:space-between; padding:8px 14px 4px; font-size:12px; color:#6b7280; }
.suggest-head a { color:#0F52BA; }
.suggest-row { display:flex; align-items:center; gap:10px; padding:8px 14px; font-size:14px; cursor:pointer; }
.suggest-row img { width:36px; height:36px; object-fit:contain; background:#f7f9fb; border-radius:6px; }
.suggest-row:hover, .suggest-row.on { background:#E8F0FC; }
.suggest-all { border-top:1px solid #eef1f4; color:#0F52BA; font-weight:600; }
.search-wrap .btn { border-radius:0 999px 999px 0; background:linear-gradient(135deg,#2E6FD6,#0F52BA); color:#fff; }
.search-wrap .btn:hover { background:#0B3485; color:#fff; }
.icon-btn { color:#374151; font-size:20px; position:relative; }
.icon-btn:hover { color:#0F52BA; }
.icon-btn .dot { position:absolute; top:-4px; right:-8px; background:#F5B301; color:#3D2C00; font-weight:700; font-size:10px; border-radius:999px; padding:0 5px; }
.catnav .container { overflow-x:auto; scrollbar-width:none; }
.catnav .container::-webkit-scrollbar { display:none; }
.catnav { background:linear-gradient(90deg,#0B3485,#0F52BA 55%,#1A5FCB); box-shadow:inset 0 -1px 0 rgba(255,255,255,.08); }
.catnav a { position:relative; color:rgba(255,255,255,.86); padding:12px 16px; font-weight:600; font-size:14px; display:inline-block; white-space:nowrap; transition:color .15s; }
.catnav a::after { content:""; position:absolute; left:16px; right:16px; bottom:6px; height:3px; border-radius:3px; background:#F5B301; transform:scaleX(0); transition:transform .2s; }
.catnav a:hover, .catnav a.active { color:#fff; }
.catnav a:hover::after, .catnav a.active::after { transform:scaleX(1); }
.hero { position:relative; color:#fff; border-radius:22px; overflow:hidden; isolation:isolate; min-height:340px;
  background:
    radial-gradient(520px 320px at 82% 40%, rgba(46,111,214,.75), transparent 70%),
    radial-gradient(420px 260px at 0% 100%, rgba(245,179,1,.22), transparent 70%),
    linear-gradient(125deg,#0B3485 0%,#0F52BA 55%,#1D63D0 100%);
  box-shadow:0 24px 48px -18px rgba(11,52,133,.55); }
.hero::before { content:""; position:absolute; inset:0; z-index:-1; background:var(--honeycomb-sang); background-size:42px 75px; mask-image:linear-gradient(90deg,transparent 30%,#000); -webkit-mask-image:linear-gradient(90deg,transparent 30%,#000); }
.hero h1 { font-size:clamp(28px,4.2vw,46px); line-height:1.12; letter-spacing:-.02em; }
.hero h1 .text-warning { color:#F5B301 !important; }
.hero .badge-sale { background:rgba(245,179,1,.18); color:#FFD666; border:1px solid rgba(245,179,1,.45); font-weight:700; letter-spacing:.08em; padding:6px 12px; border-radius:999px; }
.btn-mua { background:#F5B301; color:#2B1F00; font-weight:700; border-radius:999px; padding-top:10px; padding-bottom:10px; box-shadow:0 8px 20px -6px rgba(245,179,1,.7); }
.btn-mua:hover { background:#FFC21A; color:#2B1F00; transform:translateY(-1px); }
.btn-hero-phu { color:#fff; border:1px solid rgba(255,255,255,.45); border-radius:999px; padding-top:10px; padding-bottom:10px; font-weight:600; }
.btn-hero-phu:hover { background:rgba(255,255,255,.12); color:#fff; }
.hero-cam-ket span { font-size:13px; color:rgba(255,255,255,.85); }
.hero-cam-ket i { color:#F5B301; margin-right:4px; }
.hero-san-khau { position:relative; width:360px; height:340px; align-items:center; justify-content:center; }
.hero-san-khau::before { content:""; position:absolute; width:330px; height:330px; border-radius:50%; border:1px dashed rgba(245,179,1,.55); animation:xoay 40s linear infinite; }
@keyframes xoay { to { transform:rotate(360deg); } }
.hero-san-khau::after { content:""; position:absolute; bottom:-6px; width:220px; height:22px; border-radius:50%; background:rgba(4,20,60,.5); filter:blur(12px); }
.hero-img { position:relative; z-index:1; width:290px; height:290px; object-fit:contain; padding:26px; background:#fff; border-radius:50%; border:6px solid rgba(255,255,255,.25); background-clip:padding-box; box-shadow:0 0 0 1px rgba(255,255,255,.4), 0 26px 50px -12px rgba(4,20,60,.6); animation:giay-bay 5s ease-in-out infinite; }
@keyframes giay-bay { 0%,100% { transform:translateY(0); } 50% { transform:translateY(-10px); } }
@media (prefers-reduced-motion: reduce) { .hero-img, .hero-san-khau::before { animation:none; } }
.sec { background:rgba(255,255,255,.86); backdrop-filter:blur(3px); -webkit-backdrop-filter:blur(3px); border-radius:16px; border:1px solid rgba(15,82,186,.06); box-shadow:0 1px 2px rgba(16,24,40,.04), 0 10px 30px -18px rgba(11,52,133,.25); }
.cat-tile { text-align:center; padding:10px 6px; border-radius:10px; transition:.15s; display:block; color:#1f2933; }
.cat-tile:hover { background:#F3F7FE; transform:translateY(-2px); }
.cat-thumb { position:relative; width:96px; height:96px; margin:0 auto 8px; border-radius:50%; background:radial-gradient(circle at 50% 35%, #FFFFFF, #E8F0FC 60%, #D6E3F8); display:flex; align-items:center; justify-content:center; }
.cat-thumb img { width:78px; height:78px; object-fit:contain; }
.cat-thumb .sale { position:absolute; bottom:2px; left:50%; transform:translateX(-50%); background:#E5484D; color:#fff; font-size:10px; font-weight:700; padding:1px 6px; border-radius:4px; white-space:nowrap; }
.cat-name { font-size:13px; font-weight:600; }
.sortbar a { color:#556; font-weight:600; font-size:14px; padding:0 4px; }
.sortbar a.active, .sortbar a:hover { color:#0F52BA; }
.p-card { background:#fff; border:1px solid #eef1f4; border-radius:14px; overflow:hidden; transition:.15s; height:100%; }
.p-card:hover { border-color:rgba(15,82,186,.25); box-shadow:0 14px 30px -12px rgba(11,52,133,.3); transform:translateY(-4px); }
.p-thumb { position:relative; aspect-ratio:1/1; background:radial-gradient(circle at 50% 40%, #fff, #F1F5FB); display:flex; align-items:center; justify-content:center; }
.p-thumb img { width:82%; height:82%; object-fit:contain; }
.p-thumb .sale { position:absolute; top:8px; left:8px; background:#E5484D; color:#fff; font-size:11px; font-weight:700; padding:2px 7px; border-radius:6px; }
.p-thumb .wish { position:absolute; top:6px; right:6px; z-index:2; color:#9aa4b2; font-size:18px; border:none; background:rgba(255,255,255,.85); border-radius:50%; width:32px; height:32px; line-height:1; padding:0; }
.p-thumb .wish:hover { color:#e03131; }
.p-thumb .wish.on { color:#e03131; }
.p-body { padding:10px 12px 12px; }
.p-name { font-size:13.5px; font-weight:600; line-height:1.3; height:2.6em; overflow:hidden; }
.p-brand { font-size:11px; color:#9aa4b2; }
.p-price { color:#0F52BA; font-weight:800; font-size:15px; }
.p-old { color:#aab; text-decoration:line-through; font-size:12px; }
.p-km { color:#d9480f; font-size:11px; font-weight:600; }
.p-star { color:#E8A317; font-size:12px; }
.btn-cart { background:#0F52BA; color:#fff; border-radius:8px; font-size:12px; font-weight:600; }
.btn-cart:hover { background:#0C4399; color:#fff; }
.btn-cart:disabled { background:#8FAEDF; }
/* hết hàng → đặt trước */
.p-card.soldout .p-thumb img { filter:grayscale(.75); opacity:.75; }
.p-thumb .tag-pre { position:absolute; top:8px; left:8px; background:#556; color:#fff; font-size:10px; font-weight:700; padding:2px 7px; border-radius:6px; }
.btn-pre { background:#fff; color:#0F52BA; border:1.5px solid #0F52BA; border-radius:8px; font-size:12px; font-weight:600; }
.btn-pre:hover { background:#0F52BA; color:#fff; }
.pre-sec { border: 1.5px dashed #0F52BA; }
.pre-sec .tag-pre { background:#0F52BA; }
/* CSS của modal đặt trước đã chuyển sang components/ui/DatTruocModal.vue */
.p-link { cursor:pointer; }
.p-link:hover { color:#0F52BA; }
</style>
