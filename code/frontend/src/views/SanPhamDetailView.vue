<script setup>
// Trang chi tiết sản phẩm ở storefront (công khai). Chọn biến thể (màu/size):
//   đang bán, tồn > 0          -> thêm giỏ / mua ngay
//   trạng thái Đặt trước / tồn 0 -> đặt trước (cùng điều kiện với server, xem utils/bienThe)
// Nút bám theo BIẾN THỂ đang chọn, không phải theo sản phẩm — cùng một mẫu có thể
// hết size 42 nhưng còn size 40.
import BrandLogo from '../components/ui/BrandLogo.vue'
import { useChinhSach } from '../composables/useChinhSach'
import { tien, mienPhiThapNhat } from '../utils/chinhSach'
import StoreFooter from '../components/ui/StoreFooter.vue'
import { ref, computed, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { sanPhamPublicApi } from '../api/sanPham'
import { gioHangApi } from '../api/gioHang'
import { apGiaKhuyenMai } from '../utils/chuongTrinh'
import { phanTramGiam } from '../utils/catalog'
import { useCart } from '../composables/useCart'
import { useCustomerAuth } from '../composables/useCustomerAuth'
import { useToast } from '../composables/useToast'
import { useYeuThich } from '../composables/useYeuThich'
import { yeuThichApi } from '../api/yeuThich'
import { nhanSoNguoi } from '../utils/yeuThich'
import ToastHost from '../components/ui/ToastHost.vue'
import DatTruocModal from '../components/ui/DatTruocModal.vue'
import AppModal from '../components/ui/AppModal.vue'
import SizeGuideModal from '../components/ui/SizeGuideModal.vue'
import { anhTheoMau } from '../utils/anhSanPham'
import SanPhamCuon from '../components/ui/SanPhamCuon.vue'
import VoucherStrip from '../components/ui/VoucherStrip.vue'
import DanhGiaSanPham from '../components/ui/DanhGiaSanPham.vue'
import SaoDiem from '../components/ui/SaoDiem.vue'
import { diemVN } from '../utils/danhGia'
import { themDaXem, docDaXem, ghiDaXem, locDaXem } from '../utils/daXem'
import { cuaHangApi } from '../api/cuaHang'
import { conBanTuServer, ANH_MAC_DINH as PLACEHOLDER } from '../utils/cuaHang'
import { docThamSo, duongDanSanPham, duongDanDanhMuc } from '../utils/slug'
import { metaSanPham, apDungMeta } from '../utils/seo'
import { vnd } from '../utils/format'
import { kepSoLuong } from '../utils/gioHang'
import { choPhepDatTruoc, choPhepMua, muaDuocTheo, chonDuocTheo, ngayVN, trangThaiSo, TT_DAT_TRUOC } from '../utils/bienThe'

const route = useRoute()
const router = useRouter()
const { soLuong: cartCount, add: addToCart } = useCart()
const { canDangNhap, isAuthed } = useCustomerAuth()
const { notify } = useToast()

const sp = ref(null)

// ---- yêu thích (UC-AD-56): nút tim + số người yêu thích ----
const { laThich, batTatThich } = useYeuThich()
const soNguoiThich = ref(0)
const tomTatDg = ref(null)     // UC-AD-44: điểm trung bình + số lượt, khối DanhGiaSanPham báo lên
const daThich = computed(() => laThich(sp.value?.id))
async function taiSoNguoiThich(id) {
  try { soNguoiThich.value = await yeuThichApi.soNguoi(id) } catch { soNguoiThich.value = 0 }
}
watch(() => sp.value?.id, (id) => { soNguoiThich.value = 0; tomTatDg.value = null; if (id != null) taiSoNguoiThich(id) })
async function bamTim() {
  if (!sp.value) return
  try {
    const thich = await batTatThich(sp.value.id)
    notify(thich ? (isAuthed.value ? 'Đã thêm vào Yêu thích' : 'Đã thêm vào Yêu thích — đăng nhập để lưu vào tài khoản') : 'Đã bỏ khỏi Yêu thích', 'success')
    if (isAuthed.value) taiSoNguoiThich(sp.value.id)
  } catch {
    notify('Không lưu được Yêu thích, thử lại sau', 'danger')
  }
}
const dangTai = ref(true)
const loi = ref('')
const chon = ref(null)        // biến thể đang chọn
const qty = ref(1)
const preOrder = ref(null)

// Giữ cả biến thể ngừng bán / hết hàng để ô chọn hiện ra nhưng bị đánh dấu (UC-SP-04),
// thay vì biến mất khiến khách tưởng mẫu không có màu / size đó.
const bienThe = computed(() => sp.value?.bienThe || [])
const mauList = computed(() => [...new Set(bienThe.value.map(b => b.mau).filter(Boolean))])
const sizeList = computed(() => [...new Set(bienThe.value.map(b => b.size).filter(Boolean))])
const mauChon = ref(null)
const sizeChon = ref(null)

// Biến thể = giao của màu + size đang chọn. Chỉ 1 chiều thì khớp theo chiều đó.
watch([mauChon, sizeChon, bienThe], () => {
  const list = bienThe.value.filter(b =>
    (!mauChon.value || b.mau === mauChon.value) && (!sizeChon.value || b.size === sizeChon.value))
  chon.value = list.length === 1 ? list[0] : (list[0] || null)
  qty.value = 1
})

const anh = computed(() => chon.value?.imageUrl || sp.value?.imageUrl || PLACEHOLDER)

// ---- thư viện ảnh (UC-AD-47) ----
// Ảnh riêng của màu đang chọn trước, rồi ảnh chung; sản phẩm cũ chưa có thư viện thì dùng
// ảnh biến thể / ảnh đại diện như trước.
const dsAnh = computed(() => {
  const ds = anhTheoMau(sp.value?.anh, mauChon.value, [chon.value?.imageUrl, sp.value?.imageUrl])
  return ds.length ? ds : [PLACEHOLDER]
})
const anhSo = ref(0)
watch(dsAnh, () => { anhSo.value = 0 })          // đổi màu thì về ảnh đầu của màu đó
const anhChinh = computed(() => dsAnh.value[anhSo.value] || dsAnh.value[0])
function chuyenAnh(buoc) {
  const n = dsAnh.value.length
  anhSo.value = (anhSo.value + buoc + n) % n
}
const phongTo = ref(false)
function phimAnh(e) {
  if (e.key === 'ArrowLeft') { e.preventDefault(); chuyenAnh(-1) }
  if (e.key === 'ArrowRight') { e.preventDefault(); chuyenAnh(1) }
}
const moBangSize = ref(false)
// Giá luôn thuộc về biến thể. Chưa chọn biến thể thì lấy giá thấp nhất (giaTu) do
// backend tổng hợp — sản phẩm cha không còn trường `gia` của riêng nó.
const gia = computed(() => chon.value?.gia ?? sp.value?.giaTu ?? 0)

// UC-SP-05: biến thể trong chương trình giảm giá đang chạy thì hiện giá gốc + giá sau giảm.
// Cùng API / cách áp giá với giỏ hàng; giỏ lưu đơn giá gốc và server tính lại khi đặt.
const kmTheoId = ref({})
async function loadKhuyenMai() {
  const ids = bienThe.value.map(b => b.id).filter(id => id != null).slice(0, 100)
  if (!ids.length) { kmTheoId.value = {}; return }
  try { kmTheoId.value = (await gioHangApi.giaKhuyenMai(ids)) || {} }
  catch (e) { kmTheoId.value = {} }
}
const km = computed(() => {
  if (!chon.value) return null
  const [d] = apGiaKhuyenMai([{ id: chon.value.id, gia: gia.value }], kmTheoId.value).dong
  return d.km ? { ...d.km, giaBan: d.giaBan, phanTram: phanTramGiam(gia.value, d.giaBan) } : null
})
const ton = computed(() => chon.value?.ton ?? 0)
// Khách gõ tay số lượng (UC-AD-35): kẹp về 1…tồn, ghi lại vào ô để thấy giá trị thật sẽ thêm.
function nhapQty(e) {
  const r = kepSoLuong(e.target.value, ton.value)
  qty.value = r.soLuong
  e.target.value = r.soLuong
  if (r.message) notify(r.message, 'warning')
}
const conHang = computed(() => choPhepMua(chon.value))
const duocDatTruoc = computed(() => choPhepDatTruoc(chon.value))
const ngayCoHang = computed(() => ngayVN(chon.value?.ngayDuKienCoHang))
// san_pham.thoi_han_bao_hanh (tháng). 0 = không bảo hành; null = dữ liệu cũ chưa có.
const baoHanh = computed(() => {
  const t = sp.value?.thoiHanBaoHanh
  if (t == null) return ''
  return Number(t) > 0 ? `Bảo hành ${t} tháng` : 'Không bảo hành'
})

// Xét cùng chiều còn lại đang chọn. Ô chỉ bị gạch khi không mua được VÀ không đặt trước
// được; ô chỉ nhận đặt trước hiện kiểu riêng để khách vẫn chọn được (UC-AD-33).
function khongChonMau(m) { return !chonDuocTheo(bienThe.value, { mau: m, size: sizeChon.value }) }
function khongChonSize(s) { return !chonDuocTheo(bienThe.value, { mau: mauChon.value, size: s }) }
function chiDatTruocMau(m) { return !khongChonMau(m) && !muaDuocTheo(bienThe.value, { mau: m, size: sizeChon.value }) }
function chiDatTruocSize(s) { return !khongChonSize(s) && !muaDuocTheo(bienThe.value, { mau: mauChon.value, size: s }) }

async function load() {
  dangTai.value = true
  loi.value = ''
  sp.value = null
  // Tham số là id (link cũ) hoặc slug "<tên>-<mã>" (UC-AD-63); sai dạng thì khỏi gọi API.
  const ts = docThamSo(route.params.id)
  if (!ts) {
    loi.value = 'Không tìm thấy sản phẩm này.'
    dangTai.value = false
    apDungMeta(null)
    return
  }
  try {
    sp.value = ts.id != null ? await sanPhamPublicApi.findById(ts.id) : await sanPhamPublicApi.findByMa(ts.ma)
    if (!sp.value) { loi.value = 'Không tìm thấy sản phẩm này.'; return }
    // Link cũ /san-pham/<id> hoặc slug lệch tên: đổi URL về dạng chuẩn, không thêm lịch sử.
    const chuan = duongDanSanPham(sp.value)
    if (chuan !== route.path && chuan !== '/san-pham/' + sp.value.id) router.replace({ path: chuan, query: route.query, hash: route.hash })
    apDungMeta(metaSanPham(sp.value, window.location.origin))
    const first = bienThe.value[0]
    mauChon.value = first?.mau ?? null
    sizeChon.value = first?.size ?? null
    loadKhuyenMai()
    ghiNhanDaXem()
    loadGoiY()
  } catch (e) {
    apDungMeta(null)
    // Server trả 404/400 nghĩa là id sai, khác hẳn với lỗi mạng / backend tắt.
    const st = e?.response?.status
    loi.value = st === 404 || st === 400
      ? 'Không tìm thấy sản phẩm này.'
      : 'Không tải được sản phẩm (backend offline?).'
  } finally {
    dangTai.value = false
  }
}

function cartItem() {
  return {
    id: chon.value.id,
    ten: sp.value.ten,
    gia: gia.value,
    img: anhChinh.value || anh.value,
    mauSize: [chon.value.mau, chon.value.size].filter(Boolean).join(' / '),
    ton: ton.value,
    trangThai: chon.value.trangThai,
  }
}
// #149: thêm giỏ / mua ngay không cần đăng nhập — khách vãng lai nhập thông tin nhận hàng ở giỏ.
function themGio() {
  if (!chon.value || !conHang.value) return
  const r = addToCart(cartItem(), qty.value)
  notify(r.ok ? `Đã thêm ${qty.value} × "${sp.value.ten}" vào giỏ` : r.message, r.ok ? 'success' : 'warning')
}
function muaNgay() {
  if (!chon.value || !conHang.value) return
  const r = addToCart(cartItem(), qty.value, { tich: true })   // #176: Mua ngay → dòng này tích sẵn
  if (r.ok) router.push('/gio-hang')
  else notify(r.message, 'warning')
}
function moDatTruoc() {
  if (!chon.value) return
  if (!canDangNhap(router)) return   // đặt trước có cọc, phải đăng nhập (UC-AD-31)
  preOrder.value = {
    id: chon.value.id,
    ten: sp.value.ten,
    gia: gia.value,
    img: anh.value,
    mauSize: [chon.value.mau, chon.value.size && 'Size ' + chon.value.size].filter(Boolean).join(' · '),
    ngayDuKienCoHang: chon.value.ngayDuKienCoHang,
  }
}

// ---- gợi ý + đã xem gần đây (UC-AD-59) ----
const goiY = ref({ tuongTu: [], muaCung: [] })
async function loadGoiY() {
  goiY.value = { tuongTu: [], muaCung: [] }
  try { goiY.value = await sanPhamPublicApi.goiY(sp.value.id) } catch (e) { /* không có gợi ý thì thôi */ }
}
const daXemLuu = ref(docDaXem())
const conBan = ref(null)          // id sản phẩm còn bán → giá / ảnh mới nhất; null = chưa tải được
function ghiNhanDaXem() {
  daXemLuu.value = themDaXem(docDaXem(), sp.value)
  ghiDaXem(daXemLuu.value)
}
async function loadConBan() {
  try {
    // chỉ tra các mẫu đã xem (server trả mẫu còn bán), không tải cả danh sách sản phẩm (UC-AD-78)
    const ids = daXemLuu.value.map(x => x.id)
    conBan.value = ids.length ? conBanTuServer(await cuaHangApi.theoId(ids)) : new Map()
  } catch (e) { conBan.value = null }
}
const daXem = computed(() => locDaXem(daXemLuu.value, conBan.value, sp.value?.id ?? null))
function xoaDaXem() { daXemLuu.value = []; ghiDaXem([]) }

onMounted(() => { load(); loadConBan() })
onBeforeUnmount(() => apDungMeta(null))
// Freeship / đổi trả theo chính sách thật (UC-AD-48)
const { chinhSach } = useChinhSach()
const mienPhiShip = computed(() => mienPhiThapNhat(chinhSach.value?.phiShip))   // rời trang chi tiết: tiêu đề / meta về mặc định
// Đổi sản phẩm thì tải lại — trừ khi chỉ là router.replace sang slug chuẩn của chính sản phẩm đang mở.
watch(() => route.params.id, moi => {
  if (sp.value && duongDanSanPham(sp.value) === '/san-pham/' + moi) return
  load()
})
</script>

<template>
  <div class="store">
    <ToastHost />
    <header class="shop-head py-3"><div class="container d-flex align-items-center gap-3">
      <router-link to="/home" class="brand text-nowrap"><BrandLogo :size="36" /></router-link>
      <div class="flex-grow-1"></div>
      <router-link to="/home" class="btn btn-sm btn-outline-primary"><i class="bi bi-arrow-left"></i> Tiếp tục mua sắm</router-link>
      <router-link to="/gio-hang" class="icon-btn ms-2">
        <i class="bi bi-cart3"></i><span class="dot" v-if="cartCount">{{ cartCount }}</span>
      </router-link>
    </div></header>

    <div class="container py-4" style="max-width:1040px">
      <div v-if="dangTai" class="sec p-5 text-center text-muted">Đang tải...</div>
      <div v-else-if="loi" class="sec p-5 text-center">
        <i class="bi bi-exclamation-triangle text-warning" style="font-size:40px"></i>
        <div class="mt-2 mb-3">{{ loi }}</div>
        <router-link to="/home" class="btn btn-cart px-4">Về trang chủ</router-link>
      </div>

      <div v-else class="sec p-3 p-md-4">
        <nav class="small text-muted mb-3">
          <router-link to="/home" style="color:#0F52BA">Trang chủ</router-link>
          <span class="mx-1">/</span><router-link v-if="sp.loaiSP" :to="duongDanDanhMuc(sp.loaiSP)" style="color:#0F52BA">{{ sp.loaiSP }}</router-link><span v-else>Sản phẩm</span>
          <span class="mx-1">/</span><span class="text-dark">{{ sp.ten }}</span>
        </nav>

        <div class="d-grid gap-4" style="grid-template-columns:minmax(0,420px) minmax(0,1fr)">
          <!-- ảnh -->
          <div class="gallery" @keydown="phimAnh">
            <div class="detail-img">
              <button type="button" class="zoom-btn" :aria-label="`Phóng to ảnh ${anhSo + 1} của ${sp.ten}`" @click="phongTo = true">
                <img :src="anhChinh" :alt="`${sp.ten}${mauChon ? ' màu ' + mauChon : ''} – ảnh ${anhSo + 1}`" @error="e => e.target.src = PLACEHOLDER">
              </button>
              <span class="tag-out" v-if="chon && !conHang">{{ duocDatTruoc && (ton > 0 || trangThaiSo(chon.trangThai) === TT_DAT_TRUOC) ? 'ĐẶT TRƯỚC' : 'HẾT HÀNG' }}</span>
              <template v-if="dsAnh.length > 1">
                <button type="button" class="nav-anh trai" aria-label="Ảnh trước" @click="chuyenAnh(-1)"><i class="bi bi-chevron-left"></i></button>
                <button type="button" class="nav-anh phai" aria-label="Ảnh sau" @click="chuyenAnh(1)"><i class="bi bi-chevron-right"></i></button>
                <span class="dem-anh">{{ anhSo + 1 }}/{{ dsAnh.length }}</span>
              </template>
            </div>
            <div v-if="dsAnh.length > 1" class="thumbs" role="tablist" aria-label="Ảnh sản phẩm">
              <button v-for="(u, i) in dsAnh" :key="u" type="button" class="thumb" :class="{ on: i === anhSo }"
                      role="tab" :aria-selected="i === anhSo" :aria-label="`Ảnh ${i + 1}`" @click="anhSo = i">
                <img :src="u" :alt="`${sp.ten} – ảnh nhỏ ${i + 1}`" loading="lazy" @error="e => e.target.src = PLACEHOLDER">
              </button>
            </div>
          </div>

          <!-- thông tin -->
          <div>
            <div class="text-muted small">{{ sp.thuongHieu || 'BShoes' }}</div>
            <div class="d-flex align-items-start gap-2">
              <h4 class="fw-bold mb-1 flex-grow-1">{{ sp.ten }}</h4>
              <button type="button" class="btn-tim" :class="{ on: daThich }" @click="bamTim" :aria-pressed="daThich"
                      :title="daThich ? 'Bỏ yêu thích' : 'Thêm vào Yêu thích'" :aria-label="daThich ? 'Bỏ yêu thích' : 'Thêm vào Yêu thích'">
                <i class="bi" :class="daThich ? 'bi-heart-fill' : 'bi-heart'"></i>
              </button>
            </div>
            <div class="d-flex align-items-center gap-2 mb-2 flex-wrap">
              <a v-if="tomTatDg && tomTatDg.soLuot" href="#danh-gia" class="dg-tom text-decoration-none">
                <SaoDiem :diem="tomTatDg.trungBinh" co="12px" /> <span class="small">{{ diemVN(tomTatDg.trungBinh) }} · {{ tomTatDg.soLuot }} đánh giá</span>
              </a>
              <span v-else class="small text-muted">Chưa có đánh giá</span>
              <span class="text-muted small">Mã: {{ sp.ma }}</span>
              <span v-if="soNguoiThich > 0" class="text-muted small so-thich"><i class="bi bi-heart-fill"></i> {{ nhanSoNguoi(soNguoiThich) }}</span>
            </div>
            <div class="price-box mb-3" v-if="!km">{{ vnd(gia) }}</div>
            <div class="mb-3" v-else>
              <div class="d-flex align-items-baseline gap-2 flex-wrap">
                <span class="price-box">{{ vnd(km.giaBan) }}</span>
                <span class="price-old">{{ vnd(gia) }}</span>
                <span class="badge bg-danger">-{{ km.phanTram }}%</span>
              </div>
              <div class="small" style="color:#d9480f"><i class="bi bi-lightning-charge-fill"></i> {{ km.tenChuongTrinh }}</div>
            </div>

            <div class="row g-2 small mb-3">
              <div class="col-6" v-if="sp.chatLieu"><span class="text-muted">Chất liệu:</span> <b>{{ sp.chatLieu }}</b></div>
              <div class="col-6" v-if="sp.kieuDang"><span class="text-muted">Kiểu dáng:</span> <b>{{ sp.kieuDang }}</b></div>
              <div class="col-6" v-if="sp.loaiSP"><span class="text-muted">Danh mục:</span> <router-link :to="duongDanDanhMuc(sp.loaiSP)" class="fw-bold" style="color:#0F52BA">{{ sp.loaiSP }}</router-link></div>
              <div class="col-6" v-if="sp.thoiHanBaoHanh != null"><span class="text-muted">Bảo hành:</span> <b>{{ Number(sp.thoiHanBaoHanh) > 0 ? `${sp.thoiHanBaoHanh} tháng` : 'Không' }}</b>
              </div>
              <div class="col-6"><span class="text-muted">Tồn kho:</span> <b :class="conHang ? 'text-success' : 'text-danger'">{{ ton }}</b>
              </div>
            </div>

            <!-- chọn màu -->
            <div class="mb-2" v-if="mauList.length">
              <div class="lbl mb-1">Màu sắc</div>
              <div class="d-flex flex-wrap gap-1">
                <button v-for="m in mauList" :key="m" class="opt" :class="{ on: mauChon === m, out: khongChonMau(m), pre: chiDatTruocMau(m) }"
                        :title="khongChonMau(m) ? 'Ngừng bán' : chiDatTruocMau(m) ? 'Chỉ nhận đặt trước' : ''"
                        @click="mauChon = m">{{ m }}<small v-if="chiDatTruocMau(m)"> · đặt trước</small></button>
              </div>
            </div>
            <!-- chọn size -->
            <div class="mb-3" v-if="sizeList.length">
              <div class="d-flex align-items-center mb-1">
                <div class="lbl">Kích cỡ</div>
                <button type="button" class="btn btn-link btn-sm p-0 ms-auto size-link" @click="moBangSize = true">
                  <i class="bi bi-rulers"></i> Hướng dẫn chọn size
                </button>
              </div>
              <div class="d-flex flex-wrap gap-1">
                <button v-for="s in sizeList" :key="s" class="opt" :class="{ on: sizeChon === s, out: khongChonSize(s), pre: chiDatTruocSize(s) }"
                        :title="khongChonSize(s) ? 'Ngừng bán' : chiDatTruocSize(s) ? 'Chỉ nhận đặt trước' : ''"
                        @click="sizeChon = s">{{ s }}<small v-if="chiDatTruocSize(s)"> · đặt trước</small></button>
              </div>
            </div>

            <div v-if="!chon" class="alert alert-warning py-2 small">Sản phẩm chưa có biến thể để bán.</div>

            <!-- còn hàng -> mua -->
            <template v-else-if="conHang">
              <div class="d-flex align-items-center gap-2 mb-3">
                <div class="lbl">Số lượng</div>
                <div class="input-group input-group-sm" style="width:120px">
                  <button class="btn btn-outline-secondary" @click="qty = Math.max(1, qty - 1)">−</button>
                  <input type="number" min="1" :max="ton" inputmode="numeric" class="form-control text-center qty-input"
                         aria-label="Số lượng" :value="qty" @change="nhapQty">
                  <button class="btn btn-outline-secondary" @click="qty = Math.min(ton, qty + 1)">+</button>
                </div>
                <span class="text-muted small">còn {{ ton }} sản phẩm</span>
              </div>
              <div class="d-flex gap-2">
                <button class="btn btn-outline-primary flex-fill" data-cta @click="themGio">
                  <i class="bi bi-cart-plus"></i> Thêm vào giỏ
                </button>
                <button class="btn btn-cart flex-fill" data-cta @click="muaNgay">
                  <i class="bi bi-lightning-charge"></i> Mua ngay
                </button>
              </div>
            </template>

            <!-- hết hàng / hàng đặt trước -> đặt trước -->
            <template v-else-if="duocDatTruoc">
              <div class="pre-note mb-2">
                <i class="bi bi-info-circle"></i>
                <b>{{ [chon.mau, chon.size && 'Size ' + chon.size].filter(Boolean).join(' · ') }}</b>
                {{ trangThaiSo(chon.trangThai) === TT_DAT_TRUOC ? 'sắp mở bán, nhận đặt trước' : 'đang hết hàng, nhận đặt trước' }}.
                Đặt cọc tối thiểu 15% để giữ hàng — trả phần còn lại khi nhận.
                <div v-if="ngayCoHang" class="mt-1">Dự kiến có hàng: <b>{{ ngayCoHang }}</b></div>
              </div>
              <button class="btn btn-pre w-100" data-cta @click="moDatTruoc">
                <i class="bi bi-bookmark-star"></i> Đặt trước – cọc 15%
              </button>
            </template>

            <div v-else class="alert alert-secondary py-2 small">Màu / size này đã ngừng bán.</div>

            <div class="mt-3 pt-3 border-top small text-muted">
              <div><i class="bi bi-truck" style="color:#0F52BA"></i> <template v-if="mienPhiShip">Freeship đơn từ {{ tien(mienPhiShip) }} · </template>thanh toán khi nhận hàng · <router-link to="/chinh-sach/van-chuyen" class="cs-link">phí vận chuyển</router-link></div>
              <div><i class="bi bi-shield-check" style="color:#0F52BA"></i> {{ baoHanh || 'Bảo hành theo chính sách cửa hàng' }}<template v-if="chinhSach"> · <router-link to="/chinh-sach/doi-tra" class="cs-link">đổi trả {{ chinhSach.hanTraHangNgay }} ngày</router-link></template></div>
            </div>
          </div>
        </div>

        <div class="mt-4 pt-3 border-top" v-if="sp.moTa">
          <h6 class="fw-bold mb-2">Mô tả sản phẩm</h6>
          <p class="text-muted mb-0" style="white-space:pre-line">{{ sp.moTa }}</p>
        </div>
      </div>

      <!-- gợi ý (UC-AD-59) -->
      <div v-if="sp" class="d-flex flex-column gap-3 mt-3">
        <VoucherStrip class="sec p-3 p-md-4" :toi-da="6" />
        <DanhGiaSanPham class="sec p-3 p-md-4" :id-san-pham="sp.id" @tom-tat="t => tomTatDg = t" />
        <div v-if="goiY.muaCung.length" class="sec p-3 p-md-4"><SanPhamCuon tieu-de="Thường được mua cùng" icon="bi-bag-plus" :ds="goiY.muaCung" /></div>
        <div v-if="goiY.tuongTu.length" class="sec p-3 p-md-4"><SanPhamCuon tieu-de="Sản phẩm tương tự" icon="bi-grid" :ds="goiY.tuongTu" /></div>
        <div v-if="daXem.length" class="sec p-3 p-md-4"><SanPhamCuon tieu-de="Đã xem gần đây" icon="bi-clock-history" :ds="daXem" xoa-duoc @xoa="xoaDaXem" /></div>
      </div>
    </div>

    <DatTruocModal :product="preOrder" @close="preOrder = null" @done="load" />
    <SizeGuideModal v-if="sp" v-model:open="moBangSize" :thuong-hieu="sp.thuongHieu || ''" :sizes="sizeList" />
    <AppModal v-model:open="phongTo" size="xl" :title="sp ? `${sp.ten} (${anhSo + 1}/${dsAnh.length})` : ''">
      <div class="lightbox" tabindex="0" @keydown="phimAnh">
        <img :src="anhChinh" :alt="sp ? `${sp.ten} – ảnh phóng to ${anhSo + 1}` : ''" @error="e => e.target.src = PLACEHOLDER">
        <template v-if="dsAnh.length > 1">
          <button type="button" class="nav-anh trai" aria-label="Ảnh trước" @click="chuyenAnh(-1)"><i class="bi bi-chevron-left"></i></button>
          <button type="button" class="nav-anh phai" aria-label="Ảnh sau" @click="chuyenAnh(1)"><i class="bi bi-chevron-right"></i></button>
        </template>
      </div>
    </AppModal>
    <StoreFooter />
  </div>
</template>

<style scoped>
.btn-tim { border:1px solid #eef1f4; background:#fff; border-radius:50%; width:40px; height:40px; flex:none; color:#9aa4b2; font-size:20px; line-height:1; }
.btn-tim:hover, .btn-tim.on { color:#e03131; border-color:#ffc9c9; }
.so-thich .bi { color:#e03131; }
.store { background: var(--bg-store); min-height:100vh; }
/* ô số lượng đã có nút −/+, ẩn mũi tên spinner của trình duyệt */
.qty-input { -moz-appearance:textfield; }
.qty-input::-webkit-outer-spin-button, .qty-input::-webkit-inner-spin-button { -webkit-appearance:none; margin:0; }
.store a { text-decoration:none; }
.shop-head { background:#fff; border-bottom:1px solid #e5e9ef; }
.brand { color:#0F52BA; font-weight:800; font-size:24px; }
.icon-btn { color:#374151; font-size:20px; position:relative; }
.icon-btn .dot { position:absolute; top:-4px; right:-8px; background:#0F52BA; color:#fff; font-size:10px; border-radius:999px; padding:0 5px; }
.sec { background:rgba(255,255,255,.86); backdrop-filter:blur(3px); -webkit-backdrop-filter:blur(3px); border-radius:12px; box-shadow:0 1px 2px rgba(16,24,40,.06); }
.detail-img { position:relative; background:#f7f9fb; border-radius:12px; aspect-ratio:1/1; display:flex; align-items:center; justify-content:center; }
.detail-img img { width:86%; height:86%; object-fit:contain; }
.zoom-btn { border:0; background:none; padding:0; width:100%; height:100%; display:flex; align-items:center; justify-content:center; cursor:zoom-in; }
.nav-anh { position:absolute; top:50%; transform:translateY(-50%); width:36px; height:36px; border-radius:50%; border:1px solid #e5e9ef; background:rgba(255,255,255,.92); color:#374151; display:flex; align-items:center; justify-content:center; }
.nav-anh:hover { color:#0F52BA; border-color:#0F52BA; }
.nav-anh.trai { left:10px; } .nav-anh.phai { right:10px; }
.dem-anh { position:absolute; bottom:10px; right:12px; background:rgba(0,0,0,.55); color:#fff; font-size:11px; padding:2px 8px; border-radius:999px; }
.thumbs { display:flex; gap:8px; margin-top:10px; overflow-x:auto; padding-bottom:4px; }
.thumb { flex:0 0 64px; height:64px; border:2px solid transparent; border-radius:8px; background:#f7f9fb; padding:2px; }
.thumb img { width:100%; height:100%; object-fit:contain; }
.thumb.on { border-color:#0F52BA; }
.size-link { color:#0F52BA; font-size:12px; text-decoration:none; }
.cs-link { color:inherit; text-decoration:underline dotted; }
.lightbox { position:relative; display:flex; align-items:center; justify-content:center; background:#f7f9fb; border-radius:10px; min-height:60vh; outline:none; }
.lightbox img { max-width:100%; max-height:75vh; object-fit:contain; }
.tag-out { position:absolute; top:12px; left:12px; background:#556; color:#fff; font-size:11px; font-weight:700; padding:3px 9px; border-radius:6px; }
.price-box { color:#0F52BA; font-weight:800; font-size:26px; }
.price-old { color:#aab; text-decoration:line-through; font-size:16px; }
.lbl { font-size:12px; font-weight:600; color:#6b7280; }
.opt { border:1px solid #d5dbe2; background:#fff; border-radius:8px; padding:5px 14px; font-size:13px; font-weight:600; color:#374151; cursor:pointer; }
.opt.on { border-color:#0F52BA; background:#E8F0FC; color:#0B3E8F; }
.opt.out { opacity:.45; text-decoration:line-through; }
.opt.pre { border-style:dashed; border-color:#0F52BA; }
.opt small { font-weight:500; color:#0F52BA; }
.pre-note { background:#FFF4E0; color:#7a5b00; font-size:12.5px; border-radius:8px; padding:8px 10px; }
.btn-cart { background:#0F52BA; color:#fff; border-radius:8px; font-weight:600; }
.btn-cart:hover { background:#0C4399; color:#fff; }
.btn-pre { background:#fff; color:#0F52BA; border:1.5px solid #0F52BA; border-radius:8px; font-weight:600; }
.btn-pre:hover { background:#0F52BA; color:#fff; }
@media (max-width: 860px) { .d-grid { grid-template-columns:1fr !important; } }
</style>
