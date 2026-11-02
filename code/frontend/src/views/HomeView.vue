<script setup>
import BrandLogo from '../components/ui/BrandLogo.vue'
import { useChinhSach } from '../composables/useChinhSach'
import { camKetNgan } from '../utils/chinhSach'
import StoreFooter from '../components/ui/StoreFooter.vue'
import { ref, computed, onMounted, watch, nextTick } from 'vue'
import { useRouter, useRoute } from 'vue-router'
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
import { choPhepMua, ngayVN, trangThaiSo, TT_DAT_TRUOC } from '../utils/bienThe'
import { tienCocToiThieu } from '../utils/datTruoc'
import DemoDataBanner from '../components/ui/DemoDataBanner.vue'
import ChuongThongBao from '../components/ui/ChuongThongBao.vue'
import { vnd } from '../utils/format'
import { filterByCategory, filterByKeyword, filterByAttrs, uniqueValues, giaHienThi, phanTramGiam } from '../utils/catalog'
import { gioHangApi } from '../api/gioHang'
import { sanPhamPublicApi } from '../api/sanPham'
import FlashSaleBlock from '../components/ui/FlashSaleBlock.vue'
import { duongDanSanPham, duongDanDanhMuc, timDanhMuc } from '../utils/slug'
import SanPhamCuon from '../components/ui/SanPhamCuon.vue'
import BannerTruot from '../components/ui/BannerTruot.vue'
import BoLocSanPham from '../components/ui/BoLocSanPham.vue'
import PhanTrang from '../components/ui/PhanTrang.vue'
import { catTrang, docTrang } from '../utils/phanTrang'
import { xuHuong, theKhuyenMai, oCamKet, slideTrangChu, gomMau, demMau } from '../utils/trangChu'
import { CUA_HANG } from '../config/cuaHang'
import { docDaXem, ghiDaXem, locDaXem } from '../utils/daXem'
import { apGiaKhuyenMai } from '../utils/chuongTrinh'
import { goiY, themLichSu, docLichSu, ghiLichSu, debounce } from '../utils/timKiem'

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
// True while `products` holds mockProducts because the API call failed.
const isDemo = ref(false)
// Thẻ sản phẩm không có nút thêm giỏ (UC-AD-35): khách vào trang chi tiết chọn size/màu, số lượng rồi mới thêm.
const { soLuong: cartCount } = useCart()
const { customer, isAuthed, logout } = useCustomerAuth()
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
function categoryCount(id) { return demMau(products.value, id) }   // số mẫu, không phải số biến thể (UC-AD-76)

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
onMounted(async () => {
  loadDanhGia()
  await Promise.all([loadProducts(), loadCategories(), loadFlashSale()])
  // mở thẳng link danh mục / trang (từ trang chi tiết, link chia sẻ, F5) → đưa tới lưới sản phẩm
  if (slugDm.value || route.query.trang) { await nextTick(); cuonToi('products') }
})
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
// Loại giày (UC-AD-74) chính là danh mục trên URL — đồng bộ với thanh danh mục, không lưu riêng trong `loc`.
const dangLoc = computed(() => activeCat.value !== 0 || Object.values(loc.value).some(v => v !== '' && v != null))
function xoaLoc() {
  loc.value = { thuongHieu: '', mau: '', size: '', giaMin: '', giaMax: '' }
  if (activeCat.value) chonDanhMuc(0)
}
const brandOptions = computed(() => uniqueValues(products.value, 'brand'))
const mauOptions = computed(() => uniqueValues(products.value, 'mau'))
const sizeOptions = computed(() => uniqueValues(products.value, 'size'))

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
// ---- khối hàng đặt trước: bộ lọc riêng + phân trang 5 mẫu / trang (UC-AD-75) ----
const LOC_TRONG = () => ({ thuongHieu: '', mau: '', size: '', giaMin: '', giaMax: '' })
const locDt = ref(LOC_TRONG())
const loaiDt = ref(0)
const bienTheDatTruoc = computed(() => productsKm.value.filter(laHangDatTruoc))
const danhMucDt = computed(() => categories.value.filter(c => bienTheDatTruoc.value.some(v => v.idLoaiSanPham === c.id)))
const thuongHieuDt = computed(() => uniqueValues(bienTheDatTruoc.value, 'brand'))
const mauDt = computed(() => uniqueValues(bienTheDatTruoc.value, 'mau'))
const sizeDt = computed(() => uniqueValues(bienTheDatTruoc.value, 'size'))
// Mẫu khớp khi có ít nhất 1 biến thể khớp; thẻ vẫn liệt kê đủ màu / size của mẫu. Mẫu sắp về sớm nhất đứng trước.
const hangDatTruocLoc = computed(() => {
  const khop = new Set(filterByAttrs(filterByCategory(bienTheDatTruoc.value, loaiDt.value), locDt.value).map(v => v.idSanPham ?? v.id))
  return hangDatTruoc.value.filter(g => khop.has(g.idSanPham))
    .sort((a, b) => String(a.ngayDuKienCoHang || '9999').localeCompare(String(b.ngayDuKienCoHang || '9999')))
})
const MOI_TRANG_DT = 5
const trangDt = ref(1)
const hangDatTruocTrang = computed(() => catTrang(hangDatTruocLoc.value, trangDt.value, MOI_TRANG_DT))
watch([locDt, loaiDt], () => { trangDt.value = 1 }, { deep: true })
function doiTrangDt(t) { trangDt.value = t; cuonToi('dat-truoc') }
function xoaLocDt() { locDt.value = LOC_TRONG(); loaiDt.value = 0 }

// Lưới sản phẩm: mỗi mẫu một thẻ (UC-AD-76) — lọc trên biến thể (màu / size / giá), rồi gom theo sản phẩm.
const sorted = computed(() => {
  const khop = filterByAttrs(
    // Xem tất cả: hàng đặt trước đã có khối riêng nên không lặp lại. Xem một danh mục: hiện đủ mẫu của danh mục,
    // kể cả hàng đặt trước (thẻ có nhãn ĐẶT TRƯỚC) — không thì danh mục toàn hàng sắp về sẽ trống.
    filterByKeyword(filterByCategory(productsKm.value.filter(p => activeCat.value || !laHangDatTruoc(p)), activeCat.value), kw.value),
    loc.value)
  const a = gomMau(khop, productsKm.value)
  if (sort.value === 'asc') return a.sort((x, y) => x.giaTu - y.giaTu)
  if (sort.value === 'desc') return a.sort((x, y) => y.giaTu - x.giaTu)
  return a.sort((x, y) => y.ban - x.ban)
})
// Giá gạch ngang: có chương trình thật thì là đơn giá gốc; dữ liệu demo thì suy từ % trang trí.
const oldPrice = p => p.km ? p.gia : Math.round(p.gia / (1 - p.sale / 100))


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

// ---- trang chủ kiểu trang chiến dịch (UC-AD-72) ----
// Mọi khối đều lấy từ dữ liệu thật đã tải: sản phẩm còn bán, chương trình giảm giá, chính sách.
const hangDangBan = computed(() => productsKm.value.filter(p => !laHangDatTruoc(p) && choPhepMua(p)))
const xuHuongDs = computed(() => xuHuong(hangDangBan.value, 8))
const theKm = computed(() => theKhuyenMai(hangDangBan.value, 3))
const camKetO = computed(() => oCamKet(chinhSach.value))
const thangNay = new Date().getMonth() + 1
const anhDanhMuc = id => products.value.find(p => p.idLoaiSanPham === id)?.img
const slides = computed(() => slideTrangChu({
  flash: flashNoiBat.value, danhMuc: categories.value, soMau: categoryCount, anhDanhMuc,
  datTruoc: hangDatTruoc.value, cs: chinhSach.value, camKet: camKet.value, anhMacDinh: IMG('10005'),
}))
// Lối tắt cuối dải danh mục nhanh — chỉ hiện khi khối tương ứng có trên trang.
const loiTat = computed(() => [
  flashNoiBat.value && { ten: 'Flash sale', phu: `Giảm đến ${flashNoiBat.value.phanTramToiDa}%`, icon: 'bi-lightning-charge-fill', den: { hash: 'flash-sale' } },
  hangDatTruoc.value.length && { ten: 'Đặt trước', phu: `Cọc ${chinhSach.value?.tyLeCocPhanTram || 15}%`, icon: 'bi-bookmark-star-fill', den: { hash: 'dat-truoc' } },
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
const MOI_TRANG_SP = 10
const trangSp = computed(() => docTrang(route.query.trang))
const sanPhamTrang = computed(() => catTrang(sorted.value, trangSp.value, MOI_TRANG_SP))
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

function denMuc(den) {
  if (den?.path) router.push(den.path)
  else if (den?.danhMuc != null) chonDanhMuc(den.danhMuc)
  else if (den?.hash) cuonToi(den.hash)
}
</script>

<template>
  <div class="store">
    <ToastHost />
    <div v-if="isDemo" class="container pt-2">
      <DemoDataBanner what="danh sách sản phẩm" @retry="loadProducts" />
    </div>
    <!-- dải chiến dịch trên cùng (UC-AD-72) -->
    <a href="#flash-sale" class="top-ad" @click.prevent="denMuc({ hash: flashNoiBat ? 'flash-sale' : 'products' })">
      <div class="container d-flex align-items-center justify-content-center gap-2 gap-md-3">
        <BrandLogo :size="26" :chu="false" />
        <span class="ta-chu text-truncate"><b>BEE SALE</b> · {{ flashNoiBat ? `Giày chính hãng giảm đến ${flashNoiBat.phanTramToiDa}%` : 'Giày chính hãng giá tốt mỗi ngày' }}<span v-if="camKet" class="d-none d-lg-inline"> · {{ camKet }}</span></span>
        <span class="ta-nut d-none d-sm-inline">Săn ngay <i class="bi bi-chevron-right"></i></span>
        <span class="ta-giay d-none d-xxl-flex" aria-hidden="true"><img v-for="k in ['10005', '10012', '10016']" :key="k" :src="IMG(k)" alt=""></span>
      </div>
    </a>
    <!-- utility -->
    <div class="util"><div class="container d-flex justify-content-center justify-content-md-between py-1">
      <div class="d-none d-md-flex gap-3">
        <span><i class="bi bi-telephone"></i> Hotline: <a :href="`tel:${CUA_HANG.hotlineTel}`"><b>{{ CUA_HANG.hotline }}</b></a> (miễn phí)</span>
        <router-link to="/bao-hanh">Tra cứu bảo hành</router-link><router-link to="/doi-tra">Đổi trả</router-link>
      </div>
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
      <div class="cam-ket d-none d-xxl-flex">
        <div v-for="o in camKetO" :key="o.don" class="ck"><span class="ck-so">{{ o.so }}</span><span class="ck-chu"><b>{{ o.don }}</b>{{ o.nhan }}</span></div>
      </div>
      <a href="#ma-giam-gia" class="uu-dai d-none d-lg-inline-flex" @click.prevent="denMuc({ hash: 'ma-giam-gia' })">ƯU ĐÃI<small>tháng {{ String(thangNay).padStart(2, '0') }}</small></a>
      <router-link to="/" class="icon-btn" title="Trang quản trị"><i class="bi bi-speedometer2"></i></router-link>
      <router-link to="/gio-hang" class="icon-btn" title="Giỏ hàng của tôi">
        <i class="bi bi-cart3"></i><span class="dot" v-if="cartCount">{{ cartCount }}</span>
      </router-link>
    </div></header>

    <!-- category nav -->
    <nav class="catnav"><div class="container d-flex">
      <a :href="hrefDanhMuc(null)" :class="{active:activeCat===0}" :aria-current="activeCat===0 ? 'page' : undefined" @click.prevent="chonDanhMuc(0)">Tất cả</a>
      <a v-for="c in categories" :key="c.id" :href="hrefDanhMuc(c)" :class="{active:c.id===activeCat}"
         :aria-current="c.id===activeCat ? 'page' : undefined" @click.prevent="chonDanhMuc(c.id)">{{ c.name }}</a>
      <div class="nav-phu ms-auto d-none d-lg-flex">
        <router-link to="/doi-tra"><i class="bi bi-arrow-repeat"></i> Đổi trả &amp; bảo hành</router-link>
        <router-link to="/hoi-dap"><i class="bi bi-question-circle"></i> Hỏi đáp</router-link>
      </div>
    </div></nav>

    <!-- vùng chiến dịch (UC-AD-72): nền sapphire tràn màn hình, xu hướng | banner trượt | thẻ khuyến mãi -->
    <section class="chien-dich">
      <img class="cd-tia trai d-none d-xxl-block" src="/tia-vang.svg" alt="">
      <img class="cd-tia phai d-none d-xxl-block" src="/tia-vang.svg" alt="">
      <div class="container">
        <div class="cd-luoi">
          <aside class="xu-huong d-none d-lg-flex" aria-labelledby="xh-tieu-de">
            <h6 id="xh-tieu-de"><i class="bi bi-fire"></i> XU HƯỚNG MUA SẮM</h6>
            <ol>
              <li v-for="x in xuHuongDs" :key="x.khoa">
                <router-link :to="duongDanSanPham(x.p)">
                  <span class="xh-so">#{{ x.hang }}</span>
                  <span class="xh-chu"><b>{{ x.ten }}</b><small>{{ x.brand }} · từ {{ vnd(x.giaTu) }}</small></span>
                </router-link>
              </li>
            </ol>
          </aside>
          <BannerTruot :slides="slides" @chon="s => denMuc(s.den)" />
          <div class="the-km">
            <router-link v-for="t in theKm" :key="t.khoa" :to="duongDanSanPham(t.p)" class="tk">
              <span class="tk-chu">
                <span class="tk-giam" :class="{ hot: !t.sale }">{{ t.sale ? `-${t.sale}%` : 'BÁN CHẠY' }}</span>
                <b>{{ t.ten }}</b><span class="tk-gia">{{ vnd(t.giaTu) }}</span>
              </span>
              <img :src="t.img" :alt="t.ten" loading="lazy" @error="anhDuPhong">
            </router-link>
          </div>
        </div>
        <!-- dải danh mục nhanh -->
        <nav class="dai-nhanh" aria-label="Danh mục nhanh">
          <a v-for="c in categories" :key="c.id" :href="hrefDanhMuc(c)" :class="{ on: activeCat === c.id }" @click.prevent="chonDanhMuc(c.id)">
            <span class="dn-anh"><img :src="anhDanhMuc(c.id) || c.img" :alt="c.name" loading="lazy" @error="anhDuPhong"></span>
            <b>{{ c.name }}</b><small>{{ categoryCount(c.id) }} mẫu</small>
          </a>
          <a v-for="l in loiTat" :key="l.ten" href="#" @click.prevent="denMuc(l.den)">
            <span class="dn-anh icon"><i class="bi" :class="l.icon"></i></span><b>{{ l.ten }}</b><small>{{ l.phu }}</small>
          </a>
        </nav>
      </div>
    </section>

    <div class="container pb-4 sau-chien-dich">
      <!-- flash sale (UC-AD-55) — ẩn khi không có chương trình nào đang / sắp chạy -->
      <div class="khung-sale mb-4">
        <div class="ks-dau" aria-hidden="true"><span class="ks-hoa-van"></span><span class="ks-tieu-de">HỘI ONG SĂN SALE</span><span class="ks-hoa-van"></span></div>
        <FlashSaleBlock :du-lieu="flashSale" @doi-gio="flashDoiGio" />
      </div>

      <!-- hàng chỉ bán qua đặt trước, cọc 15% (UC-AD-31) -->
      <div v-if="hangDatTruoc.length" class="sec p-3 p-md-4 mb-3 pre-sec" id="dat-truoc">
        <div class="d-flex align-items-baseline gap-2 mb-1 flex-wrap">
          <span class="fw-bold fs-6"><i class="bi bi-bookmark-star-fill"></i> Hàng đặt trước – sắp ra mắt</span>
          <span class="ms-auto text-muted small">{{ hangDatTruoc.length }} mẫu</span>
        </div>
        <p class="text-muted small mb-3">Chưa mở bán: đặt cọc <b>{{ chinhSach?.tyLeCocPhanTram || 15 }}%</b> để giữ hàng, trả phần còn lại khi nhận.</p>
        <BoLocSanPham v-model="locDt" v-model:loai="loaiDt" :danh-muc="danhMucDt" :thuong-hieu="thuongHieuDt" :mau="mauDt" :size="sizeDt" @xoa="xoaLocDt" />
        <div v-if="!hangDatTruocLoc.length" class="text-center py-4">
          <i class="bi bi-bookmark-x" style="font-size:30px;color:#c3ccd6"></i>
          <div class="fw-semibold mt-2">Không có mẫu sắp ra mắt nào khớp bộ lọc</div>
          <button type="button" class="btn btn-sm btn-primary rounded-pill px-3 mt-2" @click="xoaLocDt">Xóa lọc</button>
        </div>
        <div class="row row-cols-2 row-cols-md-3 row-cols-lg-5 g-3">
          <div class="col" v-for="p in hangDatTruocTrang" :key="p.idSanPham">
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
        <PhanTrang :trang="trangDt" :so-muc="hangDatTruocLoc.length" :moi-trang="MOI_TRANG_DT" don-vi="mẫu sắp ra mắt"
                   nhan="Phân trang hàng đặt trước" @doi="doiTrangDt" />
      </div>

      <!-- mã giảm giá, lưu vào ví (UC-AD-54) -->
      <VoucherStrip id="ma-giam-gia" class="sec p-3 p-md-4 mb-3" />

      <!-- đã xem gần đây (UC-AD-59) -->
      <div v-if="daXem.length" class="sec p-3 p-md-4 mb-3">
        <SanPhamCuon tieu-de="Đã xem gần đây" icon="bi-clock-history" :ds="daXem" xoa-duoc @xoa="xoaDaXem" />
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
          <span class="ms-auto text-muted small">{{ sorted.length }} mẫu</span>
        </div>
        <div v-if="kw" class="d-flex align-items-center gap-2 mb-2 small">
          <span>Kết quả cho <b>"{{ kw }}"</b></span>
          <button class="btn btn-sm btn-link p-0" @click="xoaTimKiem">Bỏ tìm kiếm</button>
        </div>
        <div v-if="!kw && sorted.length === 0 && products.length" class="text-center py-4">
          <i class="bi bi-box-seam" style="font-size:32px;color:#c3ccd6"></i>
          <div class="fw-semibold mt-2">{{ dmDangChon ? `Danh mục ${dmDangChon.name} chưa có sản phẩm phù hợp` : 'Chưa có sản phẩm phù hợp' }}</div>
          <div class="text-muted small mb-3">{{ dangLoc ? 'Thử bỏ bớt bộ lọc.' : 'Hàng mới sẽ sớm được cập nhật.' }}</div>
          <button v-if="dmDangChon" type="button" class="btn btn-sm btn-primary rounded-pill px-3" @click="chonDanhMuc(0)">Xem tất cả sản phẩm</button>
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
        <BoLocSanPham v-model="loc" :loai="activeCat" @update:loai="chonDanhMuc" :danh-muc="categories"
                      :thuong-hieu="brandOptions" :mau="mauOptions" :size="sizeOptions" @xoa="xoaLoc" />
        <div class="row row-cols-2 row-cols-md-3 row-cols-lg-5 g-3">
          <div class="col" v-for="p in sanPhamTrang" :key="p.khoa">
            <div class="p-card" :class="{ soldout: !p.coTheMua }">
              <div class="p-thumb" @click="xemChiTiet(p)" style="cursor:pointer">
                <span class="sale" v-if="p.saleToiDa && p.coTheMua">-{{ p.saleToiDa }}%</span>
                <span class="tag-pre" v-if="!p.coTheMua">{{ p.datTruoc ? 'ĐẶT TRƯỚC' : 'HẾT HÀNG' }}</span>
                <button type="button" class="wish" :class="{ on: laThich(p.idSanPham) }" @click.stop="bamTim(p)"
                        :aria-pressed="laThich(p.idSanPham)" :aria-label="laThich(p.idSanPham) ? `Bỏ ${p.ten} khỏi Yêu thích` : `Thêm ${p.ten} vào Yêu thích`">
                  <i class="bi" :class="laThich(p.idSanPham) ? 'bi-heart-fill' : 'bi-heart'"></i>
                </button>
                <img :src="p.img" :alt="p.ten" loading="lazy" @error="anhDuPhong">
              </div>
              <div class="p-body">
                <div class="p-brand">{{ p.brand }}</div>
                <div class="p-name p-link" @click="xemChiTiet(p)">{{ p.ten }}</div>
                <div class="p-bien-the text-truncate" :title="`Màu: ${p.maus.join(', ')} · Size: ${p.sizes.join(', ')}`">
                  <span v-if="p.maus.length">{{ p.maus.length }} màu</span><span v-if="p.maus.length && p.sizes.length"> · </span><span v-if="p.sizes.length">Size {{ p.sizes.length > 1 ? `${p.sizes[0]}–${p.sizes[p.sizes.length - 1]}` : p.sizes[0] }}</span>
                </div>
                <div class="p-star my-1" v-if="danhGiaSp.get(p.idSanPham)">
                  <SaoDiem :diem="danhGiaSp.get(p.idSanPham).trungBinh" co="12px" />
                  <span class="text-muted ms-1" style="font-size:11px">{{ diemVN(danhGiaSp.get(p.idSanPham).trungBinh) }} ({{ danhGiaSp.get(p.idSanPham).soLuot }})</span>
                </div>
                <div class="p-star my-1 text-muted" v-else style="font-size:11px">Chưa có đánh giá</div>
                <div class="d-flex align-items-baseline gap-2 flex-wrap">
                  <span class="p-price"><span v-if="p.nhieuGia" class="p-tu">Từ </span>{{ vnd(p.giaTu) }}</span>
                  <span class="p-old" v-if="p.sale && p.coTheMua">{{ vnd(oldPrice(p)) }}</span>
                </div>
                <div v-if="p.km && p.coTheMua" class="p-km small text-truncate" :title="p.km.tenChuongTrinh">
                  <i class="bi bi-lightning-charge-fill"></i> {{ p.km.tenChuongTrinh }}
                </div>
                <button v-if="p.datTruoc" type="button" class="btn btn-pre w-100 mt-2" @click="xemChiTiet(p)">
                  <i class="bi bi-bookmark-star"></i> Chọn size &amp; đặt trước
                </button>
                <div v-if="p.datTruoc && p.ngayDuKienCoHang" class="small text-muted mt-1 text-center">
                  Dự kiến có hàng {{ ngayVN(p.ngayDuKienCoHang) }}
                </div>
              </div>
            </div>
          </div>
        </div>
        <PhanTrang :trang="trangSp" :so-muc="sorted.length" :moi-trang="MOI_TRANG_SP" don-vi="mẫu" nhan="Phân trang sản phẩm" @doi="doiTrangSp" />
      </div>
    </div>

    <StoreFooter />
  </div>
</template>

<style scoped>
.store { background: var(--bg-store); min-height:100vh; }
.store a { text-decoration:none; }
.util { background:#0B3485; font-size:12px; color:rgba(255,255,255,.75); }
.util .d-flex { flex-wrap:wrap; row-gap:2px; }
.util a, .util :deep(.btn-link) { color:rgba(255,255,255,.88); } .util a:hover { color:#F5B301; }
.util b { color:#fff; }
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
.sec { background:rgba(255,255,255,.86); backdrop-filter:blur(3px); -webkit-backdrop-filter:blur(3px); border-radius:16px; border:1px solid rgba(15,82,186,.06); box-shadow:0 1px 2px rgba(16,24,40,.04), 0 10px 30px -18px rgba(11,52,133,.25); }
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
.p-link { cursor:pointer; }
.p-link:hover { color:#0F52BA; }

/* ---- trang chủ kiểu trang chiến dịch (UC-AD-72) ---- */
.top-ad { display:block; position:relative; isolation:isolate; overflow:hidden; color:#fff; font-size:13.5px;
  background:linear-gradient(90deg,#06173F,#0B3485 28%,#0F52BA 72%,#06173F); }
.top-ad::before { content:""; position:absolute; inset:0; z-index:-1; background:var(--honeycomb-sang); background-size:28px 50px; }
.top-ad .container { position:relative; min-height:44px; }
.top-ad b { color:#F5B301; letter-spacing:.08em; }
.top-ad:hover { color:#fff; }
.ta-nut { flex:none; background:#F5B301; color:#2B1F00; font-weight:700; font-size:12px; border-radius:999px; padding:3px 12px; }
.ta-giay { position:absolute; right:12px; top:50%; transform:translateY(-50%); }
.ta-giay img { width:38px; height:38px; object-fit:contain; background:#fff; border-radius:50%; padding:3px; margin-left:-10px; border:2px solid #F5B301; }

.cam-ket { flex:none; gap:18px; }
.ck { display:flex; align-items:center; gap:6px; }
.ck-so { font-size:30px; font-weight:800; line-height:1; color:#0F52BA; letter-spacing:-.03em; }
.ck-chu { display:flex; flex-direction:column; font-size:11px; line-height:1.25; color:#6B7280; }
.ck-chu b { font-size:12px; color:#0B3485; }
.uu-dai { flex:none; flex-direction:column; align-items:center; text-align:center; line-height:1.15; padding:7px 14px; border-radius:12px;
  background:linear-gradient(135deg,#F5B301,#FFC21A); color:#2B1F00; font-weight:800; font-size:12.5px; box-shadow:0 6px 16px -6px rgba(245,179,1,.8); }
.uu-dai small { font-weight:600; font-size:11px; }
.uu-dai:hover { color:#2B1F00; filter:brightness(1.05); }
.nav-phu a { font-size:13px; font-weight:500; }
.nav-phu a + a { border-left:1px solid rgba(255,255,255,.2); }

.chien-dich { position:relative; isolation:isolate; overflow-x:clip; padding-top:20px;
  background:
    radial-gradient(620px 320px at 10% 0%, rgba(245,179,1,.24), transparent 70%),
    radial-gradient(720px 380px at 92% 12%, rgba(46,111,214,.65), transparent 70%),
    url("/nen-giay-sang.svg") 0 0 / 680px 560px,
    var(--honeycomb-sang),
    linear-gradient(180deg,#0B3485 0%,#0F52BA 70%,#1A5FCB 100%);
  border-bottom-left-radius:50% 56px; border-bottom-right-radius:50% 56px; }
.cd-tia { position:absolute; z-index:-1; top:24px; width:210px; opacity:.85; pointer-events:none; }
.cd-tia.trai { left:max(-80px, calc(50% - 660px - 230px)); }
.cd-tia.phai { right:max(-80px, calc(50% - 660px - 230px)); top:200px; width:170px; }
.cd-luoi { display:grid; grid-template-columns:250px minmax(0,1fr) 250px; gap:14px; }
.xu-huong { flex-direction:column; background:#fff; border-radius:16px; padding:12px 6px 6px; box-shadow:0 18px 40px -18px rgba(4,20,60,.55); }
.xu-huong h6 { margin:0 8px 4px; padding-bottom:8px; border-bottom:2px solid #F5B301; font-size:12.5px; font-weight:800; letter-spacing:.06em; color:#0B3485; }
.xu-huong h6 i { color:#E5484D; }
.xu-huong ol { list-style:none; margin:0; padding:0; display:flex; flex-direction:column; flex:1; justify-content:space-between; }
.xu-huong li a { display:flex; gap:8px; padding:6px 8px; border-radius:10px; color:#1F2933; }
.xu-huong li a:hover { background:#F3F7FE; }
.xh-so { flex:none; width:24px; font-weight:800; font-size:13px; color:#0F52BA; }
.xu-huong li:nth-child(-n+3) .xh-so { color:#E8A317; }
.xh-chu { min-width:0; display:flex; flex-direction:column; }
.xh-chu b { font-size:13px; font-weight:600; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.xh-chu small { font-size:11.5px; color:#6B7280; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.the-km { display:flex; flex-direction:column; gap:12px; }
.tk { flex:1; display:flex; align-items:center; gap:8px; min-height:104px; padding:12px 12px 12px 16px; border-radius:16px; overflow:hidden;
  color:#fff; background:linear-gradient(135deg,#0F52BA,#06173F); border:1px solid rgba(255,255,255,.18);
  box-shadow:0 18px 36px -18px rgba(4,20,60,.6); transition:transform .15s; }
.tk:nth-child(2) { color:#2B1F00; background:linear-gradient(135deg,#F5B301,#FFD666); }
.tk:nth-child(3) { color:#0B3485; background:linear-gradient(135deg,#fff,#E8F0FC); }
.tk:hover { transform:translateY(-2px); color:inherit; }
.tk:nth-child(1):hover { color:#fff; }
.tk-chu { flex:1; min-width:0; display:flex; flex-direction:column; align-items:flex-start; gap:3px; }
.tk-chu b { font-size:13.5px; line-height:1.25; display:-webkit-box; -webkit-line-clamp:2; -webkit-box-orient:vertical; overflow:hidden; }
.tk-giam { background:#E5484D; color:#fff; font-weight:800; font-size:11.5px; border-radius:6px; padding:1px 7px; }
.tk-giam.hot { background:#F5B301; color:#2B1F00; }
.tk:nth-child(2) .tk-giam.hot { background:#0B3485; color:#fff; }
.tk-gia { font-weight:800; font-size:15px; }
.tk:nth-child(1) .tk-gia { color:#FFD666; }
.tk:nth-child(3) .tk-gia { color:#0F52BA; }
.tk img { flex:none; width:82px; height:82px; object-fit:contain; background:#fff; border-radius:50%; padding:6px; box-shadow:0 8px 18px -8px rgba(0,0,0,.45); }
.dai-nhanh { position:relative; z-index:2; display:flex; gap:4px; margin:16px 0 -52px; padding:12px; overflow-x:auto; scrollbar-width:none;
  background:#fff; border-radius:16px; border:1px solid rgba(15,82,186,.08); box-shadow:0 18px 40px -20px rgba(4,20,60,.45); }
.dai-nhanh::-webkit-scrollbar { display:none; }
.dai-nhanh a { flex:1 0 96px; display:flex; flex-direction:column; align-items:center; gap:2px; padding:6px 4px; border-radius:12px; text-align:center; color:#1F2933; }
.dai-nhanh a:hover, .dai-nhanh a.on { background:#F3F7FE; }
.dai-nhanh a.on b { color:#0F52BA; }
.dn-anh { width:58px; height:58px; margin-bottom:4px; border-radius:50%; display:flex; align-items:center; justify-content:center;
  background:radial-gradient(circle at 50% 35%,#fff,#E8F0FC 65%,#D6E3F8); }
.dn-anh img { width:48px; height:48px; object-fit:contain; }
.dn-anh.icon { background:linear-gradient(135deg,#F5B301,#FFD666); color:#2B1F00; font-size:24px; }
.dai-nhanh b { font-size:12.5px; font-weight:600; white-space:nowrap; }
.dai-nhanh small { font-size:11px; color:#6B7280; white-space:nowrap; }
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
@media (max-width: 991.98px) {
  .cd-luoi { grid-template-columns:minmax(0,1fr); }
  .the-km { flex-direction:row; overflow-x:auto; scrollbar-width:none; }
  .the-km::-webkit-scrollbar { display:none; }
  .tk { flex:0 0 260px; }
}
@media (max-width: 576px) {
  .chien-dich { padding-top:12px; border-bottom-left-radius:50% 28px; border-bottom-right-radius:50% 28px; }
  .dai-nhanh { padding:8px; }
  .dai-nhanh a { flex-basis:80px; }
  .ks-hoa-van { display:none; }
  .ks-dau { justify-content:center; }
}

/* UC-AD-73: cuộn tới khối không bị header dính che */
#products, #flash-sale, #dat-truoc, #ma-giam-gia { scroll-margin-top:100px; }
.dm-tieu-de { font-size:18px; font-weight:800; color:#0B3485; }
.p-bien-the { font-size:11.5px; color:#6B7280; margin-top:2px; }
.p-tu { font-size:12px; font-weight:500; color:#6B7280; }
</style>
