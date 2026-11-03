<script setup>
// Phần đầu cửa hàng: dải chiến dịch trên cùng, thanh tiện ích (tài khoản), header có ô tìm kiếm + gợi ý,
// thanh danh mục (UC-AD-72 / UC-AD-73). Ô tìm kiếm: gợi ý khi gõ + lịch sử (UC-AD-53), server tìm (UC-AD-78).
import { ref, computed, watch } from 'vue'
import { useRouter } from 'vue-router'
import BrandLogo from '../ui/BrandLogo.vue'
import ChuongThongBao from '../ui/ChuongThongBao.vue'
import { useCart } from '../../composables/useCart'
import { useCustomerAuth } from '../../composables/useCustomerAuth'
import { useYeuThich } from '../../composables/useYeuThich'
import { useChinhSach } from '../../composables/useChinhSach'
import { camKetNgan } from '../../utils/chinhSach'
import { oCamKet } from '../../utils/trangChu'
import { cuaHangApi } from '../../api/cuaHang'
import { theTuServer, moiNhat, anhDuPhong } from '../../utils/cuaHang'
import { themLichSu, docLichSu, ghiLichSu, debounce, doanKhop } from '../../utils/timKiem'
import { duongDanSanPham, duongDanDanhMuc } from '../../utils/slug'
import { vnd } from '../../utils/format'
import { CUA_HANG } from '../../config/cuaHang'

const props = defineProps({
  danhMuc: { type: Array, default: () => [] },     // [{ id, name }]
  dangChon: { type: Number, default: 0 },           // id danh mục đang xem, 0 = Tất cả
  flash: { type: Object, default: null },           // chương trình flash sale giảm sâu nhất đang chạy
})
// v-model:tu-khoa = chữ đang gõ; 'tim' = từ khóa khách chốt (Enter / nút tìm / lịch sử)
const tuKhoa = defineModel('tuKhoa', { type: String, default: '' })
// 'loc-thuong-hieu': khách chọn dòng gợi ý thương hiệu → lưới lọc theo hãng đó
const emit = defineEmits(['tim', 'chon-danh-muc', 'den', 'loc-thuong-hieu'])
const router = useRouter()

const IMG = n => `/images/shoes/img_shoe_${n}.png`
const { soLuong: cartCount } = useCart()
const { customer, isAuthed, logout } = useCustomerAuth()
const { ids: yeuThichIds } = useYeuThich()
// Cam kết freeship / đổi trả lấy từ chính sách thật (UC-AD-48), không ghi cứng.
const { chinhSach } = useChinhSach()
const camKet = computed(() => camKetNgan(chinhSach.value))
const camKetO = computed(() => oCamKet(chinhSach.value))
const thangNay = new Date().getMonth() + 1
const hrefDanhMuc = c => router.resolve(duongDanDanhMuc(c?.name)).href

function timKiem(tu) {
  if (typeof tu === 'string') tuKhoa.value = tu
  const kw = tuKhoa.value.trim()
  dongGoiY()
  if (kw) {
    lichSu.value = themLichSu(lichSu.value, kw)
    ghiLichSu(lichSu.value)
  }
  emit('tim', kw)
}

// ---- gợi ý khi gõ + lịch sử tìm kiếm ----
// Server tìm (không dấu, từng từ); debounce để gõ nhanh không gọi API mỗi phím.
const lichSu = ref(docLichSu())
const moGoiY = ref(false)
// Các dòng gợi ý theo thứ tự hiển thị: mẫu, rồi thương hiệu, rồi loại giày (UC-AD-81) — phím lên / xuống đi qua cả ba.
const goiYDs = ref([])
const viTri = ref(-1)          // dòng đang chọn bằng phím lên / xuống
const layGoiY = moiNhat()
const tinhGoiY = debounce(async v => {
  if (String(v ?? '').trim().length < 2) { goiYDs.value = []; return }
  try {
    const kq = await layGoiY()(cuaHangApi.goiY(v.trim()))
    if (kq.cu) return
    goiYDs.value = [
      ...(kq.v?.sanPham || []).map(d => ({ kieu: 'sp', khoa: 'sp' + d.idSanPham, ...theTuServer(d) })),
      ...(kq.v?.thuongHieu || []).map(t => ({ kieu: 'th', khoa: 'th' + t.ten, ten: t.ten, soMau: t.soMau })),
      ...(kq.v?.danhMuc || []).map(t => ({ kieu: 'dm', khoa: 'dm' + t.id, id: t.id, ten: t.ten, soMau: t.soMau })),
    ]
  } catch { goiYDs.value = [] }
  viTri.value = -1
}, 250)
watch(tuKhoa, v => tinhGoiY(v))
const dangGoTu = computed(() => tuKhoa.value.trim().length >= 2)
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
  lichSu.value = themLichSu(lichSu.value, tuKhoa.value)
  ghiLichSu(lichSu.value)
  dongGoiY()
  if (g.kieu === 'th') { tuKhoa.value = ''; emit('loc-thuong-hieu', g.ten) }
  else if (g.kieu === 'dm') { tuKhoa.value = ''; emit('chon-danh-muc', g.id) }
  else router.push(duongDanSanPham(g))
}
const dauNhom = { th: 'Thương hiệu', dm: 'Loại giày' }
// dòng đầu tiên của mỗi nhóm thương hiệu / loại giày có tiêu đề nhóm
const coTieuDe = i => goiYDs.value[i].kieu !== 'sp' && goiYDs.value[i - 1]?.kieu !== goiYDs.value[i].kieu
function xoaLichSu() { lichSu.value = []; ghiLichSu([]) }
</script>

<template>
  <!-- dải chiến dịch trên cùng (UC-AD-72) -->
  <a href="#flash-sale" class="top-ad" @click.prevent="emit('den', { hash: flash ? 'flash-sale' : 'products' })">
    <div class="container d-flex align-items-center justify-content-center gap-2 gap-md-3">
      <BrandLogo :size="26" :chu="false" />
      <span class="ta-chu text-truncate"><b>BEE SALE</b> · {{ flash ? `Giày chính hãng giảm đến ${flash.phanTramToiDa}%` : 'Giày chính hãng giá tốt mỗi ngày' }}<span v-if="camKet" class="d-none d-lg-inline"> · {{ camKet }}</span></span>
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
        <input class="form-control" v-model="tuKhoa" @keydown="phimTimKiem" @focus="moGoiY = true" @input="moGoiY = true" @blur="roiO"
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
          <template v-for="(g, i) in goiYDs" :key="g.khoa">
            <div v-if="coTieuDe(i)" class="suggest-head"><span>{{ dauNhom[g.kieu] }}</span></div>
            <div class="suggest-row" :class="{ on: i === viTri, nhom: g.kieu !== 'sp' }" role="option" :aria-selected="i === viTri"
                 @mousedown.prevent="chonGoiY(g)">
              <img v-if="g.kieu === 'sp'" :src="g.img" :alt="g.ten" loading="lazy" @error="anhDuPhong">
              <i v-else class="bi suggest-icon" :class="g.kieu === 'th' ? 'bi-award' : 'bi-grid'"></i>
              <span class="flex-grow-1 min-w-0">
                <span class="d-block text-truncate"><template v-for="(d, k) in doanKhop(g.ten, tuKhoa)" :key="k"><b v-if="d.khop" class="khop">{{ d.chu }}</b><template v-else>{{ d.chu }}</template></template></span>
                <small v-if="g.kieu === 'sp'" class="text-muted">{{ g.brand }}</small>
              </span>
              <b v-if="g.kieu === 'sp'" class="text-nowrap" style="color:#0F52BA"><small v-if="g.nhieuGia" class="fw-normal text-muted">Từ </small>{{ vnd(g.giaTu) }}</b>
              <small v-else class="text-muted text-nowrap">{{ g.soMau }} mẫu</small>
            </div>
          </template>
          <div v-if="!goiYDs.length" class="suggest-row text-muted">Không có gợi ý cho "{{ tuKhoa.trim() }}"</div>
          <div class="suggest-row suggest-all" @mousedown.prevent="timKiem()"><i class="bi bi-search"></i> Tìm "{{ tuKhoa.trim() }}"</div>
        </template>
      </div>
    </div>
    <div class="cam-ket d-none d-xxl-flex">
      <div v-for="o in camKetO" :key="o.don" class="ck"><span class="ck-so">{{ o.so }}</span><span class="ck-chu"><b>{{ o.don }}</b>{{ o.nhan }}</span></div>
    </div>
    <a href="#ma-giam-gia" class="uu-dai d-none d-lg-inline-flex" @click.prevent="emit('den', { hash: 'ma-giam-gia' })">ƯU ĐÃI<small>tháng {{ String(thangNay).padStart(2, '0') }}</small></a>
    <router-link to="/" class="icon-btn" title="Trang quản trị"><i class="bi bi-speedometer2"></i></router-link>
    <router-link to="/gio-hang" class="icon-btn" title="Giỏ hàng của tôi">
      <i class="bi bi-cart3"></i><span class="dot" v-if="cartCount">{{ cartCount }}</span>
    </router-link>
  </div></header>

  <!-- category nav -->
  <nav class="catnav"><div class="container d-flex">
    <a :href="hrefDanhMuc(null)" :class="{active:dangChon===0}" :aria-current="dangChon===0 ? 'page' : undefined" @click.prevent="emit('chon-danh-muc', 0)">Tất cả</a>
    <a v-for="c in danhMuc" :key="c.id" :href="hrefDanhMuc(c)" :class="{active:c.id===dangChon}"
       :aria-current="c.id===dangChon ? 'page' : undefined" @click.prevent="emit('chon-danh-muc', c.id)">{{ c.name }}</a>
    <div class="nav-phu ms-auto d-none d-lg-flex">
      <router-link to="/doi-tra"><i class="bi bi-arrow-repeat"></i> Đổi trả &amp; bảo hành</router-link>
      <router-link to="/hoi-dap"><i class="bi bi-question-circle"></i> Hỏi đáp</router-link>
    </div>
  </div></nav>
</template>

<style scoped>
a { text-decoration:none; }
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
.suggest-row .khop { color:#0F52BA; font-weight:700; }
.suggest-row.nhom { padding-top:6px; padding-bottom:6px; }
.suggest-icon { width:36px; text-align:center; font-size:18px; color:#0F52BA; }
.min-w-0 { min-width:0; }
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
</style>
