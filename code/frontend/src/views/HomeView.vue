<script setup>
// Trang chủ cửa hàng. Các khối lớn là component riêng (components/cua-hang): HeaderCuaHang (dải chiến dịch,
// tài khoản, tìm kiếm, thanh danh mục), ChienDich (xu hướng, banner, thẻ khuyến mãi, dải danh mục nhanh),
// KhoiDatTruoc (hàng đặt trước), TheMau (thẻ sản phẩm). File này giữ trạng thái chung (danh mục trên URL,
// từ khóa, tổng quan) và lưới sản phẩm.
import StoreFooter from '../components/ui/StoreFooter.vue'
import { ref, computed, onMounted, watch, nextTick } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { loaiSanPhamApi } from '../api/catalog'
import { cuaHangApi } from '../api/cuaHang'
import { useChinhSach } from '../composables/useChinhSach'
import { camKetNgan } from '../utils/chinhSach'
import { useCustomerAuth } from '../composables/useCustomerAuth'
import { useToast } from '../composables/useToast'
import { useYeuThich } from '../composables/useYeuThich'
import VoucherStrip from '../components/ui/VoucherStrip.vue'
import ToastHost from '../components/ui/ToastHost.vue'   // storefront không nằm trong AppShell nên phải tự gắn
import DemoDataBanner from '../components/ui/DemoDataBanner.vue'
import { sanPhamPublicApi } from '../api/sanPham'
import FlashSaleBlock from '../components/ui/FlashSaleBlock.vue'
import { duongDanSanPham, duongDanDanhMuc, timDanhMuc } from '../utils/slug'
import SanPhamCuon from '../components/ui/SanPhamCuon.vue'
import BoLocSanPham from '../components/ui/BoLocSanPham.vue'
import PhanTrang from '../components/ui/PhanTrang.vue'
import HeaderCuaHang from '../components/cua-hang/HeaderCuaHang.vue'
import ChienDich from '../components/cua-hang/ChienDich.vue'
import KhoiDatTruoc from '../components/cua-hang/KhoiDatTruoc.vue'
import TheMau from '../components/cua-hang/TheMau.vue'
import ThemNhanhGio from '../components/cua-hang/ThemNhanhGio.vue'
import { docTrang } from '../utils/phanTrang'
import { slideTrangChu } from '../utils/trangChu'
import { thamSoMau, trangTuServer, theTuServer, moiNhat, conBanTuServer } from '../utils/cuaHang'
import { docDaXem, ghiDaXem, locDaXem } from '../utils/daXem'
import { debounce } from '../utils/timKiem'
import { apDungMeta, metaTrang } from '../utils/seo'

const router = useRouter()
const route = useRoute()

const IMG = n => `/images/shoes/img_shoe_${n}.png`
// Danh mục đang xem lấy từ URL /home?danh-muc=<slug> (UC-AD-73): chia sẻ / F5 / Back giữ đúng danh mục.
// 0 = "Tất cả" (không lọc).
const slugDm = computed(() => String(route.query['danh-muc'] || ''))
const dmDangChon = computed(() => timDanhMuc(categories.value, slugDm.value))
const activeCat = computed(() => dmDangChon.value?.id ?? 0)
const dmKhongCo = computed(() => !!slugDm.value && categories.value.length > 0 && !dmDangChon.value)
const sort = ref('hot')
// `kwInput` is what is typed, `kw` is what the grid is filtered by — committed
// by the search button or Enter.
const kwInput = ref('')
const kw = ref('')
// True while the grid shows mockProducts because the API call failed.
const isDemo = ref(false)
const { isAuthed } = useCustomerAuth()
const { notify } = useToast()
// Nút tim (UC-AD-56): khách vãng lai lưu trên máy, đã đăng nhập lưu ở tài khoản.
const { laThich, batTatThich } = useYeuThich()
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

// ---- tổng quan (UC-AD-78): số mẫu theo danh mục + ảnh, lựa chọn bộ lọc — server tính, không tải cả kho ----
const tongQuan = ref(null)
async function loadTongQuan() {
  try { tongQuan.value = await cuaHangApi.tongQuan() } catch (e) { console.warn('Không tải được tổng quan cửa hàng', e) }
}
const dmTheoId = computed(() => new Map((tongQuan.value?.danhMuc || []).map(d => [d.id, d])))
function categoryCount(id) { return dmTheoId.value.get(id)?.soMau || 0 }   // số mẫu, không phải số biến thể (UC-AD-76)
const anhDanhMuc = id => dmTheoId.value.get(id)?.anh
const soMauDatTruoc = computed(() => tongQuan.value?.soMauDatTruoc || 0)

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
// API không trả lời: hiện thẻ minh họa (có nhãn "dữ liệu mẫu") để trang không trống.
const theDemo = () => mockProducts.map(p => ({
  ...theTuServer({ idSanPham: p.id, ten: p.ten, thuongHieu: p.brand, anh: p.img, giaTu: p.gia, coTheMua: p.ton > 0, datTruoc: !(p.ton > 0) }),
  saleToiDa: p.sale, sale: p.sale, gia: Math.round(p.gia / (1 - p.sale / 100)),
}))

const khoiDt = ref(null)
onMounted(async () => {
  await Promise.all([loadTongQuan(), loadCategories(), loadFlashSale(), loadNoiBat(), loadDaXem(), lanDauLuoi])
  // mở thẳng link danh mục / trang (từ trang chi tiết, link chia sẻ, F5) → đưa tới lưới sản phẩm,
  // đợi các khối phía trên có dữ liệu để vị trí lưới không còn xê dịch
  await nextTick()                     // khối đặt trước chỉ dựng sau khi có tổng quan
  if (khoiDt.value) await khoiDt.value.lanDau
  if (slugDm.value || route.query.trang) { await nextTick(); cuonToi('products') }
})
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
function flashDoiGio() { loadFlashSale(); loadNoiBat(); taiLuoi(); khoiDt.value?.taiLai() }

// ---- đã xem gần đây (UC-AD-59): chỉ hiện sản phẩm còn mua được, giá "Từ" mới nhất từ server ----
const daXemLuu = ref(docDaXem())
const daXemConBan = ref(null)
async function loadDaXem() {
  const ids = daXemLuu.value.map(x => x.id)
  if (!ids.length) { daXemConBan.value = new Map(); return }
  try { daXemConBan.value = conBanTuServer(await cuaHangApi.theoId(ids)) } catch { daXemConBan.value = null }
}
const daXem = computed(() => (isDemo.value || !daXemConBan.value ? [] : locDaXem(daXemLuu.value, daXemConBan.value)))
function xoaDaXem() { daXemLuu.value = []; ghiDaXem([]) }

// ---- tìm kiếm: ô tìm ở HeaderCuaHang, lưới lọc theo từ khóa đã chốt ----
function timKiem(tu) {
  kw.value = tu
  if (tu) document.getElementById('products')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}
function xoaTimKiem() { kwInput.value = ''; kw.value = '' }
// Gợi ý thương hiệu (UC-AD-81): bỏ từ khóa, lọc lưới theo hãng rồi đưa tới lưới.
function locThuongHieu(ten) {
  kw.value = ''
  loc.value = { ...loc.value, thuongHieu: ten }
  nextTick(() => cuonToi('products'))
}

// ---- xu hướng / thẻ khuyến mãi / bán chạy (UC-AD-72): vài thẻ đầu do server xếp sẵn ----
const xuHuongThe = ref([])
const theKmThe = ref([])
async function loadNoiBat() {
  try {
    const [hot, giam] = await Promise.all([
      cuaHangApi.mau(thamSoMau({ phamVi: 'dang-ban', sapXep: 'ban-chay', moiTrang: 8 })),
      cuaHangApi.mau(thamSoMau({ phamVi: 'dang-ban', sapXep: 'giam-sau', moiTrang: 3 })),
    ])
    xuHuongThe.value = trangTuServer(hot).the
    theKmThe.value = trangTuServer(giam).the
  } catch {
    xuHuongThe.value = []
    theKmThe.value = []
  }
}
const xuHuongDs = computed(() => xuHuongThe.value.map((p, i) => ({ hang: i + 1, khoa: p.khoa, ten: p.ten, brand: p.brand, giaTu: p.giaTu, sale: p.saleToiDa, p })))
const theKm = computed(() => theKmThe.value.map(p => ({ khoa: p.khoa, ten: p.ten, img: p.img, giaTu: p.giaTu, sale: p.saleToiDa, p })))
// Không tìm thấy: gợi ý 5 mẫu bán chạy (một thẻ / mẫu).
const banChay = computed(() => xuHuongThe.value.slice(0, 5))

// ---- lọc theo thương hiệu / màu / size / khoảng giá (UC-SP-02) ----
const loc = ref({ thuongHieu: '', mau: '', size: '', giaMin: '', giaMax: '' })
// Loại giày (UC-AD-74) chính là danh mục trên URL — đồng bộ với thanh danh mục, không lưu riêng trong `loc`.
const dangLoc = computed(() => activeCat.value !== 0 || Object.values(loc.value).some(v => v !== '' && v != null))
function xoaLoc() {
  loc.value = { thuongHieu: '', mau: '', size: '', giaMin: '', giaMax: '' }
  if (activeCat.value) chonDanhMuc(0)
}
const brandOptions = computed(() => tongQuan.value?.locLuoi?.thuongHieu || [])
const mauOptions = computed(() => tongQuan.value?.locLuoi?.mau || [])
const sizeOptions = computed(() => tongQuan.value?.locLuoi?.size || [])

// Thẻ đầu khối đặt trước — ảnh cho slide "Sắp ra mắt".
const theDatTruocDau = ref([])
function nhanTheDau(ds) { if (!theDatTruocDau.value.length) theDatTruocDau.value = ds }

// ---- lưới sản phẩm: mỗi mẫu một thẻ (UC-AD-76), server lọc / gom / xếp / cắt trang (UC-AD-78) ----
// Xem tất cả: hàng đặt trước đã có khối riêng nên không lặp lại. Xem một danh mục: hiện đủ mẫu của danh mục,
// kể cả hàng đặt trước (thẻ có nhãn ĐẶT TRƯỚC); mẫu đang bán luôn đứng trước, mẫu đặt trước sau (UC-AD-77).
const MOI_TRANG_SP = 10
const trangSp = computed(() => docTrang(route.query.trang))
const luoi = ref({ the: [], tong: 0, trang: 1 })
const daTaiLuoi = ref(false)
const layLuoi = moiNhat()
async function taiLuoi() {
  try {
    const kq = await layLuoi()(cuaHangApi.mau(thamSoMau({
      phamVi: 'luoi', danhMuc: activeCat.value, tuKhoa: kw.value, loc: loc.value, sapXep: sort.value,
      trang: trangSp.value, moiTrang: MOI_TRANG_SP,
    })))
    if (kq.cu) return
    luoi.value = trangTuServer(kq.v)
    isDemo.value = false
  } catch (e) {
    console.warn('API offline, using mock storefront', e)
    luoi.value = { the: theDemo(), tong: mockProducts.length, trang: 1 }
    isDemo.value = true
  }
  daTaiLuoi.value = true
}
// Chọn ô lọc → tải ngay; gõ giá → đợi ngừng gõ (không gọi API mỗi phím).
const taiLuoiCham = debounce(taiLuoi, 300)
let locCu = { ...loc.value }
watch([activeCat, kw, sort, trangSp], () => { taiLuoiCham.cancel(); taiLuoi() })
watch(loc, l => {
  const goGia = l.giaMin !== locCu.giaMin || l.giaMax !== locCu.giaMax
  locCu = { ...l }
  if (route.query.trang) return          // watch bên dưới đưa về trang 1 → watch(trangSp) tải
  goGia ? taiLuoiCham() : taiLuoi()
}, { deep: true })
// danh mục trên URL chỉ biết id khi đã tải danh sách danh mục
let xongLanDau
const lanDauLuoi = new Promise(r => { xongLanDau = r })
watch(categories, () => { if (slugDm.value) taiLuoi().then(xongLanDau) })
if (!slugDm.value) taiLuoi().then(xongLanDau)
function taiLai() { loadTongQuan(); loadNoiBat(); taiLuoi(); khoiDt.value?.taiLai() }

// ---- xem chi tiết ----
// #178: nút giỏ trên thẻ — hộp chọn màu / size nhanh
const themNhanh = ref(null)
function xemChiTiet(p) {
  if (p.idSanPham) router.push(duongDanSanPham(p))
}

// ---- trang chủ kiểu trang chiến dịch (UC-AD-72) ----
const slides = computed(() => slideTrangChu({
  flash: flashNoiBat.value, danhMuc: categories.value, soMau: categoryCount, anhDanhMuc,
  datTruoc: theDatTruocDau.value, soDatTruoc: soMauDatTruoc.value, cs: chinhSach.value, camKet: camKet.value, anhMacDinh: IMG('10005'),
}))
// Lối tắt cuối dải danh mục nhanh — chỉ hiện khi khối tương ứng có trên trang.
const loiTat = computed(() => [
  flashNoiBat.value && { ten: 'Flash sale', phu: `Giảm đến ${flashNoiBat.value.phanTramToiDa}%`, icon: 'bi-lightning-charge-fill', den: { hash: 'flash-sale' } },
  soMauDatTruoc.value && { ten: 'Đặt trước', phu: `Cọc ${chinhSach.value?.tyLeCocPhanTram || 15}%`, icon: 'bi-bookmark-star-fill', den: { hash: 'dat-truoc' } },
  { ten: 'Mã giảm giá', phu: 'Lưu vào ví', icon: 'bi-ticket-perforated-fill', den: { hash: 'ma-giam-gia' } },
  { ten: 'Đổi trả', phu: `${chinhSach.value?.hanTraHangNgay || 30} ngày`, icon: 'bi-arrow-repeat', den: { path: '/doi-tra' } },
].filter(Boolean))
function cuonToi(id) {
  (document.getElementById(id) || document.getElementById('products'))?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}
const hrefDanhMuc = c => router.resolve(duongDanDanhMuc(c?.name)).href
// Bấm danh mục: đổi URL (lịch sử trình duyệt ghi lại) rồi cuộn tới lưới; bấm lại danh mục đang xem thì chỉ cuộn.
function chonDanhMuc(id) {
  const den = duongDanDanhMuc(categories.value.find(c => c.id === id)?.name)
  if ((den.query?.['danh-muc'] || '') === slugDm.value) cuonToi('products')
  else router.push(den)
}
// Đổi danh mục bằng nút Back / Forward hay bằng chonDanhMuc → cuộn tới lưới đã lọc.
watch(slugDm, () => nextTick(() => cuonToi('products')))
// ---- phân trang sản phẩm đang bán: 10 / trang, trang nằm trên URL ?trang= (UC-AD-75) ----
let khongCuonKhiDoiTrang = false
function doiTrangSp(t) { router.push({ query: { ...route.query, trang: t > 1 ? String(t) : undefined } }) }
// Chuyển trang (kể cả Back / Forward) → cuộn lên đầu lưới.
watch(() => route.query.trang, () => {
  if (khongCuonKhiDoiTrang) { khongCuonKhiDoiTrang = false; return }
  nextTick(() => cuonToi('products'))
})
// Đổi bộ lọc / sắp xếp / từ khóa → về trang 1 (replace: không thêm lịch sử, không giật cuộn khi đang gõ giá).
watch([loc, sort, kw], () => {
  if (!route.query.trang) return
  khongCuonKhiDoiTrang = true
  router.replace({ query: { ...route.query, trang: undefined } })
}, { deep: true })

// Tiêu đề tab + meta mô tả / Open Graph theo danh mục đang xem (UC-AD-82): chia sẻ link /home?danh-muc=running
// hiện "Giày Running chính hãng | BShoes" cùng ảnh danh mục.
watch([dmDangChon, tongQuan], ([dm]) => {
  const n = dm ? categoryCount(dm.id) : 0
  apDungMeta(metaTrang(dm
    ? { tieuDe: `Giày ${dm.name} chính hãng`, moTa: `${n ? n + ' mẫu giày' : 'Giày'} ${dm.name} chính hãng tại BShoes: Nike, Adidas, Biti's, Kamito, Li-Ning… Đổi trả 30 ngày, giao toàn quốc.`, anh: anhDanhMuc(dm.id), duongDan: route.fullPath }
    : { tieuDe: 'Giày chính hãng giá tốt', duongDan: '/home' }, window.location.origin))
}, { immediate: true })

function denMuc(den) {
  if (den?.path) router.push(den.path)
  else if (den?.danhMuc != null) chonDanhMuc(den.danhMuc)
  else if (den?.hash) cuonToi(den.hash)
}
</script>

<template>
  <div class="store">
    <ThemNhanhGio ref="themNhanh" />
    <ToastHost />
    <div v-if="isDemo" class="container pt-2">
      <DemoDataBanner what="danh sách sản phẩm" @retry="taiLai" />
    </div>
    <HeaderCuaHang v-model:tu-khoa="kwInput" :danh-muc="categories" :dang-chon="activeCat" :flash="flashNoiBat"
                   @tim="timKiem" @chon-danh-muc="chonDanhMuc" @den="denMuc" @loc-thuong-hieu="locThuongHieu" />

    <ChienDich :xu-huong="xuHuongDs" :the-km="theKm" :slides="slides" :danh-muc="categories" :dang-chon="activeCat"
               :loi-tat="loiTat" :so-mau="categoryCount" :anh-danh-muc="anhDanhMuc" @den="denMuc" @chon-danh-muc="chonDanhMuc" />

    <div class="container pb-4 sau-chien-dich">
      <!-- flash sale (UC-AD-55) — ẩn khi không có chương trình nào đang / sắp chạy -->
      <div class="khung-sale mb-4">
        <div class="ks-dau" aria-hidden="true"><span class="ks-hoa-van"></span><span class="ks-tieu-de">HỘI ONG SĂN SALE</span><span class="ks-hoa-van"></span></div>
        <FlashSaleBlock :du-lieu="flashSale" @doi-gio="flashDoiGio" @gio="the => themNhanh?.mo(the)" />
      </div>

      <!-- hàng chỉ bán qua đặt trước, cọc 15% (UC-AD-31) -->
      <KhoiDatTruoc v-if="soMauDatTruoc" ref="khoiDt" :danh-muc="categories" :lua-chon="tongQuan?.locDatTruoc"
                    :so-mau="soMauDatTruoc" :ty-le-coc="chinhSach?.tyLeCocPhanTram || 15" @the-dau="nhanTheDau" />

      <!-- mã giảm giá, lưu vào ví (UC-AD-54) -->
      <VoucherStrip id="ma-giam-gia" class="sec p-3 p-md-4 mb-3" />

      <!-- đã xem gần đây (UC-AD-59) -->
      <div v-if="daXem.length" class="sec p-3 p-md-4 mb-3">
        <SanPhamCuon tieu-de="Đã xem gần đây" icon="bi-clock-history" :ds="daXem" xoa-duoc nut-gio @xoa="xoaDaXem" @gio="the => themNhanh?.mo(the)" />
      </div>

      <!-- products -->
      <div class="sec p-3 p-md-4" id="products">
        <nav v-if="dmDangChon" class="small text-muted mb-2" aria-label="Đường dẫn">
          <a :href="hrefDanhMuc(null)" @click.prevent="chonDanhMuc(0)">Trang chủ</a><span class="mx-1">/</span><span class="text-dark">{{ dmDangChon.name }}</span>
        </nav>
        <div v-if="dmKhongCo" class="alert alert-warning py-2 small d-flex align-items-center gap-2">
          <i class="bi bi-exclamation-triangle"></i> Không tìm thấy danh mục "{{ slugDm }}" — đang hiện tất cả sản phẩm.
        </div>
        <div class="sortbar d-flex align-items-center gap-2 mb-3 flex-wrap">
          <h2 class="dm-tieu-de me-2 mb-0">{{ dmDangChon ? dmDangChon.name : 'Sản phẩm' }}</h2>
          <button v-if="dmDangChon" type="button" class="btn btn-sm btn-outline-primary rounded-pill me-2" @click="chonDanhMuc(0)">
            <i class="bi bi-x"></i> Xem tất cả
          </button>
          <span class="text-muted">Sắp xếp theo:</span>
          <a href="#" :class="{active:sort==='hot'}" @click.prevent="sort='hot'">Bán chạy</a> |
          <a href="#" :class="{active:sort==='asc'}" @click.prevent="sort='asc'">Giá thấp → cao</a> |
          <a href="#" :class="{active:sort==='desc'}" @click.prevent="sort='desc'">Giá cao → thấp</a>
          <span class="ms-auto text-muted small">{{ luoi.tong }} mẫu</span>
        </div>
        <div v-if="kw" class="d-flex align-items-center gap-2 mb-2 small">
          <span>Kết quả cho <b>"{{ kw }}"</b></span>
          <button class="btn btn-sm btn-link p-0" @click="xoaTimKiem">Bỏ tìm kiếm</button>
        </div>
        <div v-if="!kw && luoi.tong === 0 && daTaiLuoi" class="text-center py-4">
          <i class="bi bi-box-seam" style="font-size:32px;color:#c3ccd6"></i>
          <div class="fw-semibold mt-2">{{ dmDangChon ? `Danh mục ${dmDangChon.name} chưa có sản phẩm phù hợp` : 'Chưa có sản phẩm phù hợp' }}</div>
          <div class="text-muted small mb-3">{{ dangLoc ? 'Thử bỏ bớt bộ lọc.' : 'Hàng mới sẽ sớm được cập nhật.' }}</div>
          <button v-if="dmDangChon" type="button" class="btn btn-sm btn-primary rounded-pill px-3" @click="chonDanhMuc(0)">Xem tất cả sản phẩm</button>
        </div>
        <div v-if="kw && luoi.tong === 0 && daTaiLuoi" class="not-found text-center py-4">
          <i class="bi bi-search" style="font-size:32px;color:#c3ccd6"></i>
          <div class="fw-semibold mt-2">Không tìm thấy sản phẩm nào cho "{{ kw }}"</div>
          <div class="text-muted small mb-3">Thử từ khóa ngắn hơn, bỏ bớt bộ lọc, hoặc xem các mẫu bán chạy dưới đây.</div>
          <div class="row row-cols-2 row-cols-md-3 row-cols-lg-5 g-3 text-start">
            <div class="col" v-for="p in banChay" :key="p.khoa">
              <TheMau :p="p" :thich="laThich(p.idSanPham)" @xem="xemChiTiet" @tim="bamTim" @gio="the => themNhanh?.mo(the)" />
            </div>
          </div>
        </div>
        <BoLocSanPham v-model="loc" :loai="activeCat" @update:loai="chonDanhMuc" :danh-muc="categories"
                      :thuong-hieu="brandOptions" :mau="mauOptions" :size="sizeOptions" @xoa="xoaLoc" />
        <div class="row row-cols-2 row-cols-md-3 row-cols-lg-5 g-3">
          <div class="col" v-for="p in luoi.the" :key="p.khoa">
            <TheMau :p="p" :thich="laThich(p.idSanPham)" @xem="xemChiTiet" @tim="bamTim" @gio="the => themNhanh?.mo(the)" />
          </div>
        </div>
        <PhanTrang :trang="luoi.trang" :so-muc="luoi.tong" :moi-trang="MOI_TRANG_SP" don-vi="mẫu" nhan="Phân trang sản phẩm" @doi="doiTrangSp" />
      </div>
    </div>

    <StoreFooter />
  </div>
</template>

<style scoped>
.store { background: var(--bg-store); min-height:100vh; }
.store a { text-decoration:none; }
.sec { background:rgba(255,255,255,.86); backdrop-filter:blur(3px); -webkit-backdrop-filter:blur(3px); border-radius:16px; border:1px solid rgba(15,82,186,.06); box-shadow:0 1px 2px rgba(16,24,40,.04), 0 10px 30px -18px rgba(11,52,133,.25); }
.sortbar a { color:#556; font-weight:600; font-size:14px; padding:0 4px; }
.sortbar a.active, .sortbar a:hover { color:#0F52BA; }
.dm-tieu-de { font-size:18px; font-weight:800; color:#0B3485; }

.sau-chien-dich { padding-top:76px; }
.khung-sale { position:relative; isolation:isolate; padding:0 10px 10px; border-radius:20px;
  background:linear-gradient(160deg,#0B3485,#0F52BA 60%,#1D63D0); box-shadow:0 24px 48px -24px rgba(11,52,133,.6); }
.khung-sale::before { content:""; position:absolute; inset:0; z-index:-1; border-radius:inherit; background:var(--honeycomb-sang); background-size:42px 75px; }
.khung-sale:not(:has(#flash-sale)) { display:none; }
.khung-sale :deep(.fs) { margin-bottom:0 !important; background:linear-gradient(180deg,#fff4ef,#fff 120px) !important; backdrop-filter:none; }
.ks-dau { display:flex; align-items:center; gap:14px; padding:12px 6px; }
.ks-tieu-de { color:#F5B301; font-weight:900; letter-spacing:.14em; font-size:clamp(16px,2.2vw,24px); white-space:nowrap; text-shadow:0 2px 0 rgba(0,0,0,.25); }
.ks-hoa-van { flex:1; height:22px; opacity:.9;
  background:url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='26' height='22'%3E%3Cpath d='M13 1l10 6v8l-10 6-10-6V7z' fill='none' stroke='%23F5B301' stroke-width='1.5'/%3E%3Cpath d='M13 7l4 2.5v3L13 15l-4-2.5v-3z' fill='%23F5B301'/%3E%3C/svg%3E") repeat-x center / auto 22px; }
@media (max-width: 576px) {
  .ks-hoa-van { display:none; }
  .ks-dau { justify-content:center; }
}

/* UC-AD-73: cuộn tới khối không bị header dính che */
#products, #flash-sale, #dat-truoc, #ma-giam-gia { scroll-margin-top:100px; }
</style>
