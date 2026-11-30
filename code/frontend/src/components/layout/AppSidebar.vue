<script setup>
import { computed, ref, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useDoiSoat } from '../../composables/useDoiSoat'
import { useLayout } from '../../composables/useLayout'
import { useAuth } from '../../composables/useAuth'
import { SCREENS } from '../../config/screens'
import { LOAI_THUOC_TINH } from '../../utils/thuocTinh'
import { chatApi } from '../../api/chat'
import { onMounted, onBeforeUnmount } from 'vue'

const { sidebarCollapsed } = useLayout()
const { allowed, logout } = useAuth()
const router = useRouter()

// only the screens this role is permitted to see (vai_tro.quyen)
// #227: Quản lý + Admin (có màn Thống kê) dùng menu sắp lại: Thống kê · Bán hàng (Bán tại quầy + Đặt trước) · Hóa đơn ·
// Sản phẩm · Thuộc tính · Tài khoản · Lịch làm việc · Khuyến mãi · Trả hàng · Chat. Vai trò Nhân viên giữ menu cũ.
const menuQuanLy = computed(() => allowed.value.includes('dashboard'))
const THU_TU_QL = ['/', '/hoa-don', '/lich-su', '/san-pham', '/nhan-vien', '/khach-hang', '/lich-lam-viec', '/phieu-giam-gia', '/tra-hang', '/chat']
const navItems = computed(() => {
  const ds = SCREENS.filter(s => allowed.value.includes(s.key) && !s.anKhoiMenu)
    .map(s => ({ to: s.to, icon: s.icon, label: s.label, exact: s.to === '/' }))
  if (!menuQuanLy.value) return ds
  const kq = ds.filter(i => i.to !== '/hoa-don' && i.to !== '/dat-truoc')
  if (BH_CON.value.length) kq.push({ to: '/hoa-don', icon: 'bi-cart', label: 'Bán hàng', nhomBanHang: true })
  kq.push({ to: '/lich-lam-viec', icon: 'bi-calendar-week', label: 'Lịch làm việc', nhomLv: true })
  const hang = (i) => { const k = THU_TU_QL.indexOf(i.to); return k < 0 ? THU_TU_QL.length : k }
  return kq.sort((a, b) => hang(a) - hang(b))
})
// #227: nhóm "Bán hàng" (Quản lý + Admin)
const BH_CON = computed(() => [
  allowed.value.includes('hoa-don') && { to: '/hoa-don', label: 'Bán tại quầy', icon: 'bi-cart' },
  allowed.value.includes('dat-truoc') && { to: '/dat-truoc', label: 'Đặt trước', icon: 'bi-bookmark-star' },
].filter(Boolean))
async function doLogout() { await logout(); router.push('/login') }

// #228: nhóm có mục con — bấm chữ / biểu tượng → vào mục con đầu tiên; bấm mũi tên → chỉ mở / đóng danh sách.
const laMui = (e) => !!e?.target?.closest?.('.nav-mui')
function bamNhom(e, mo, dauTien) {
  if (!sidebarCollapsed.value && laMui(e)) { mo.value = !mo.value; return }
  if (dauTien) { mo.value = true; router.push(dauTien) }
}

// #161: số đơn COD cần đối soát hiện cạnh "Hóa Đơn" (#188); tải lại mỗi lần đổi màn
const { ds: doiSoat, taiLai } = useDoiSoat()
const route = useRoute()
watch(() => route.path, () => { if (allowed.value.includes('lich-su')) taiLai() }, { immediate: true })

// #203: số cuộc chat cần nhân viên / có tin khách chưa đọc, cạnh mục "Chat" (hỏi lại mỗi 20 giây)
const demChat = ref(0)
let henChat = null
async function taiDemChat() {
  if (!allowed.value.includes('chat')) return
  try { demChat.value = (await chatApi.dem()).canXuLy || 0 } catch { /* bỏ qua */ }
}
onMounted(() => { taiDemChat(); henChat = setInterval(taiDemChat, 20000) })
onBeforeUnmount(() => clearInterval(henChat))
watch(() => route.path, taiDemChat)

// #168: nhóm "Thuộc tính" (Danh mục + thuộc tính sản phẩm) ngay sau Sản Phẩm, cùng quyền 'san-pham'.
// Đang ở một trang con thì tự xổ ra; thu gọn sidebar thì bấm nhóm → trang con đầu tiên.
const coThuocTinh = computed(() => allowed.value.includes('san-pham'))
const trongThuocTinh = computed(() => route.path.startsWith('/thuoc-tinh'))
const moThuocTinh = ref(false)
watch(trongThuocTinh, (v) => { if (v) moThuocTinh.value = true }, { immediate: true })
function bamThuocTinh(e) { bamNhom(e, moThuocTinh, '/thuoc-tinh/' + LOAI_THUOC_TINH[0].slug) }

// #170: "Sản Phẩm" cũng là nhóm: Danh sách sản phẩm (/san-pham) + Danh sách biến thể (/san-pham?tab=chitiet).
// Nhập kho / Đánh giá (?tab=nhapkho / danhgia) không có trên menu — khi đó chỉ tô nhóm, không tô mục con.
const SP_CON = [
  { tab: 'sanpham', label: 'Danh sách sản phẩm', icon: 'bi-list-ul', to: '/san-pham' },
  { tab: 'chitiet', label: 'Danh sách biến thể', icon: 'bi-grid', to: { path: '/san-pham', query: { tab: 'chitiet' } } },
]
const trongSanPham = computed(() => route.path === '/san-pham')
const tabSanPham = computed(() => route.query.tab || 'sanpham')
const moSanPham = ref(false)
watch(trongSanPham, (v) => { if (v) moSanPham.value = true }, { immediate: true })
function bamSanPham(e) { bamNhom(e, moSanPham, '/san-pham') }

// #182: nhóm "Tài khoản" thay cho 2 mục Nhân Viên + Khách Hàng: Nhân viên, Khách hàng, Phân quyền (theo quyền từng màn).
const TK_CON = computed(() => [
  allowed.value.includes('nhan-vien') && { to: '/nhan-vien', label: 'Nhân viên', icon: 'bi-person-badge', khop: p => p.startsWith('/nhan-vien') },
  allowed.value.includes('khach-hang') && { to: '/khach-hang', label: 'Khách hàng', icon: 'bi-people', khop: p => p.startsWith('/khach-hang') },
  allowed.value.includes('nhan-vien') && { to: '/phan-quyen', label: 'Phân quyền', icon: 'bi-shield-lock', khop: p => p.startsWith('/phan-quyen') },
].filter(Boolean))
// nhóm đặt ở vị trí mục đầu tiên trong 2 màn mà vai trò được thấy; mục còn lại không vẽ riêng
const dauNhomTk = computed(() => (allowed.value.includes('nhan-vien') ? '/nhan-vien' : '/khach-hang'))
const trongTaiKhoan = computed(() => TK_CON.value.some(c => c.khop(route.path)))
const moTaiKhoan = ref(false)
watch(trongTaiKhoan, (v) => { if (v) moTaiKhoan.value = true }, { immediate: true })
// #186: nhóm "Khuyến mãi": Phiếu giảm giá + Chương trình giảm giá (cùng quyền phieu-giam-gia)
const KM_CON = [
  { to: '/phieu-giam-gia', label: 'Phiếu giảm giá', icon: 'bi-ticket-perforated', khop: p => p.startsWith('/phieu-giam-gia') },
  { to: '/chuong-trinh-giam-gia', label: 'Chương trình giảm giá', icon: 'bi-lightning-charge', khop: p => p.startsWith('/chuong-trinh-giam-gia') },
  { to: '/diem-thuong', label: 'Điểm thưởng', icon: 'bi-award', khop: p => p.startsWith('/diem-thuong') },   // #221
]
const trongKm = computed(() => KM_CON.some(c => c.khop(route.path)))
const moKm = ref(false)
watch(trongKm, (v) => { if (v) moKm.value = true }, { immediate: true })
function bamKm(e) { bamNhom(e, moKm, KM_CON[0].to) }
// #226: nhóm "Lịch làm việc" — mọi nhân viên: Lịch của tôi + Doanh thu ca làm; quản lý thêm Ca làm việc + Lịch nhân viên
const LV_CON = computed(() => [
  allowed.value.includes('lich-lam-viec') && { to: '/lich-lam-viec/ca', label: 'Ca làm việc', icon: 'bi-clock' },
  allowed.value.includes('lich-lam-viec') && { to: '/lich-lam-viec/lich-nhan-vien', label: 'Lịch nhân viên', icon: 'bi-calendar-check' },
  { to: '/lich-lam-viec/cua-toi', label: 'Lịch của tôi', icon: 'bi-person-badge' },
  { to: '/lich-lam-viec/doanh-thu', label: 'Doanh thu ca làm', icon: 'bi-cash-coin' },
].filter(Boolean))
const trongBh = computed(() => BH_CON.value.some(c => route.path.startsWith(c.to)))
const moBh = ref(false)
watch(trongBh, (v) => { if (v) moBh.value = true }, { immediate: true })
function bamBh(e) { bamNhom(e, moBh, BH_CON.value[0]?.to) }
const trongLv = computed(() => route.path.startsWith('/lich-lam-viec'))
const moLv = ref(false)
watch(trongLv, (v) => { if (v) moLv.value = true }, { immediate: true })
function bamLv(e) { bamNhom(e, moLv, LV_CON.value[0]?.to) }
function bamTaiKhoan(e) { bamNhom(e, moTaiKhoan, TK_CON.value[0]?.to) }
</script>

<template>
  <aside class="app-sidebar d-flex flex-column" :class="{ collapsed: sidebarCollapsed }">
    <nav class="side-nav d-flex flex-column">
      <template v-for="item in navItems" :key="item.to">
      <template v-if="item.to === '/san-pham'">
        <a href="#" class="nav-link-item" :class="{ 'nhom-dang-o': trongSanPham }" data-testid="nhom-san-pham"
           :aria-expanded="moSanPham" :title="sidebarCollapsed ? item.label : undefined" @click.prevent="bamSanPham($event)">
          <i :class="['bi', item.icon]"></i>
          <span class="nav-label">{{ item.label }}</span>
          <i class="bi nav-mui nav-label" title="Mở / đóng danh sách" :class="moSanPham ? 'bi-chevron-up' : 'bi-chevron-down'"></i>
        </a>
        <div v-if="moSanPham && !sidebarCollapsed" class="nav-con">
          <router-link v-for="c in SP_CON" :key="c.tab" :to="c.to" class="nav-con-item"
                       :class="{ active: trongSanPham && tabSanPham === c.tab }" active-class="" exact-active-class="">
            <i :class="['bi', c.icon]"></i><span>{{ c.label }}</span>
          </router-link>
        </div>
      </template>
      <template v-else-if="item.nhomBanHang">
        <a href="#" class="nav-link-item" :class="{ 'nhom-dang-o': trongBh }" data-testid="nhom-ban-hang"
           :aria-expanded="moBh" :title="sidebarCollapsed ? item.label : undefined" @click.prevent="bamBh($event)">
          <i :class="['bi', item.icon]"></i>
          <span class="nav-label">{{ item.label }}</span>
          <i class="bi nav-mui nav-label" title="Mở / đóng danh sách" :class="moBh ? 'bi-chevron-up' : 'bi-chevron-down'"></i>
        </a>
        <div v-if="moBh && !sidebarCollapsed" class="nav-con">
          <router-link v-for="c in BH_CON" :key="c.to" :to="c.to" class="nav-con-item" active-class="active">
            <i :class="['bi', c.icon]"></i><span>{{ c.label }}</span>
          </router-link>
        </div>
      </template>
      <template v-else-if="item.nhomLv">
        <a href="#" class="nav-link-item" :class="{ 'nhom-dang-o': trongLv }" data-testid="nhom-lich-lam-viec"
           :aria-expanded="moLv" :title="sidebarCollapsed ? 'Lịch làm việc' : undefined" @click.prevent="bamLv($event)">
          <i class="bi bi-calendar-week"></i>
          <span class="nav-label">Lịch làm việc</span>
          <i class="bi nav-mui nav-label" title="Mở / đóng danh sách" :class="moLv ? 'bi-chevron-up' : 'bi-chevron-down'"></i>
        </a>
        <div v-if="moLv && !sidebarCollapsed" class="nav-con">
          <router-link v-for="c in LV_CON" :key="c.to" :to="c.to" class="nav-con-item" active-class="active">
            <i :class="['bi', c.icon]"></i><span>{{ c.label }}</span>
          </router-link>
        </div>
      </template>
      <template v-else-if="item.to === '/nhan-vien' || item.to === '/khach-hang'">
        <template v-if="item.to === dauNhomTk">
          <a href="#" class="nav-link-item" :class="{ 'nhom-dang-o': trongTaiKhoan }" data-testid="nhom-tai-khoan"
             :aria-expanded="moTaiKhoan" :title="sidebarCollapsed ? 'Tài khoản' : undefined" @click.prevent="bamTaiKhoan($event)">
            <i class="bi bi-person-gear"></i>
            <span class="nav-label">Tài khoản</span>
            <i class="bi nav-mui nav-label" title="Mở / đóng danh sách" :class="moTaiKhoan ? 'bi-chevron-up' : 'bi-chevron-down'"></i>
          </a>
          <div v-if="moTaiKhoan && !sidebarCollapsed" class="nav-con">
            <router-link v-for="c in TK_CON" :key="c.to" :to="c.to" class="nav-con-item"
                         :class="{ active: c.khop(route.path) }" active-class="" exact-active-class="">
              <i :class="['bi', c.icon]"></i><span>{{ c.label }}</span>
            </router-link>
          </div>
        </template>
      </template>
      <template v-else-if="item.to === '/phieu-giam-gia'">
        <a href="#" class="nav-link-item" :class="{ 'nhom-dang-o': trongKm }" data-testid="nhom-khuyen-mai"
           :aria-expanded="moKm" :title="sidebarCollapsed ? item.label : undefined" @click.prevent="bamKm($event)">
          <i :class="['bi', item.icon]"></i>
          <span class="nav-label">{{ item.label }}</span>
          <i class="bi nav-mui nav-label" title="Mở / đóng danh sách" :class="moKm ? 'bi-chevron-up' : 'bi-chevron-down'"></i>
        </a>
        <div v-if="moKm && !sidebarCollapsed" class="nav-con">
          <router-link v-for="c in KM_CON" :key="c.to" :to="c.to" class="nav-con-item"
                       :class="{ active: c.khop(route.path) }" active-class="" exact-active-class="">
            <i :class="['bi', c.icon]"></i><span>{{ c.label }}</span>
          </router-link>
        </div>
      </template>
      <router-link
        v-else
        :to="item.to"
        class="nav-link-item"
        :class="{ 'exact-link': item.exact }"
        active-class="active"
        :exact-active-class="item.exact ? 'active' : undefined"
        :title="sidebarCollapsed ? item.label : undefined"
      >
        <i :class="['bi', item.icon]"></i>
        <span class="nav-label">{{ item.label }}</span>
        <span v-if="item.to === '/lich-su' && doiSoat.length" class="nav-dem" data-testid="dem-doi-soat"
              :title="`${doiSoat.length} đơn cần đối soát`">{{ doiSoat.length }}</span>
        <span v-if="item.to === '/chat' && demChat" class="nav-dem" data-testid="dem-chat"
              :title="`${demChat} cuộc chat cần xử lý`">{{ demChat }}</span>
      </router-link>
      <template v-if="item.to === '/san-pham' && coThuocTinh">
        <a href="#" class="nav-link-item" :class="{ 'nhom-dang-o': trongThuocTinh }" data-testid="nhom-thuoc-tinh"
           :aria-expanded="moThuocTinh" :title="sidebarCollapsed ? 'Thuộc tính' : undefined" @click.prevent="bamThuocTinh($event)">
          <i class="bi bi-grid-3x3-gap"></i>
          <span class="nav-label">Thuộc tính</span>
          <i class="bi nav-mui nav-label" title="Mở / đóng danh sách" :class="moThuocTinh ? 'bi-chevron-up' : 'bi-chevron-down'"></i>
        </a>
        <div v-if="moThuocTinh && !sidebarCollapsed" class="nav-con">
          <router-link v-for="l in LOAI_THUOC_TINH" :key="l.slug" :to="'/thuoc-tinh/' + l.slug" class="nav-con-item" active-class="active">
            <i :class="['bi', l.icon]"></i><span>{{ l.label }}</span>
          </router-link>
        </div>
      </template>
      </template>
      <!-- vai trò Nhân viên: nhóm Lịch làm việc ở cuối menu (menu cũ giữ nguyên) -->
      <a v-if="!menuQuanLy" href="#" class="nav-link-item" :class="{ 'nhom-dang-o': trongLv }" data-testid="nhom-lich-lam-viec"
         :aria-expanded="moLv" :title="sidebarCollapsed ? 'Lịch làm việc' : undefined" @click.prevent="bamLv($event)">
        <i class="bi bi-calendar-week"></i>
        <span class="nav-label">Lịch làm việc</span>
        <i class="bi nav-mui nav-label" title="Mở / đóng danh sách" :class="moLv ? 'bi-chevron-up' : 'bi-chevron-down'"></i>
      </a>
      <div v-if="!menuQuanLy && moLv && !sidebarCollapsed" class="nav-con">
        <router-link v-for="c in LV_CON" :key="c.to" :to="c.to" class="nav-con-item" active-class="active">
          <i :class="['bi', c.icon]"></i><span>{{ c.label }}</span>
        </router-link>
      </div>
    </nav>

    <a href="#" class="nav-link-item logout-link" @click.prevent="doLogout" :title="sidebarCollapsed ? 'Đăng xuất' : undefined">
      <i class="bi bi-box-arrow-right"></i>
      <span class="nav-label">Đăng xuất</span>
    </a>
  </aside>
</template>

<style scoped>
.app-sidebar {
  width: var(--sidebar-w);
  min-width: var(--sidebar-w);
  background: var(--c-primary);
  padding: var(--sp-3) var(--sp-2);
  height: 100%;
  overflow: hidden;                /* the nav scrolls, not the whole sidebar */
  transition: width var(--transition), min-width var(--transition);
}
.app-sidebar.collapsed {
  width: 64px;
  min-width: 64px;
}

/* nav list scrolls on its own if it ever overflows; logout stays pinned below */
.side-nav {
  flex: 1 1 auto;
  overflow-y: auto;
  min-height: 0;
}

.nav-link-item {
  display: flex;
  align-items: center;
  gap: var(--sp-3);
  padding: 10px var(--sp-4);
  margin-bottom: 4px;
  border-radius: var(--radius);
  color: rgba(255, 255, 255, 0.9);
  text-decoration: none;
  font-weight: 500;
  white-space: nowrap;
  transition: background-color var(--transition), color var(--transition);
}

.nav-link-item i {
  font-size: 1.05rem;
  width: 20px;
  text-align: center;
  flex-shrink: 0;
}

.nav-link-item:hover {
  background: rgba(255, 255, 255, 0.12);
  color: #fff;
}

.nav-link-item.active {
  background: #fff;
  color: var(--c-primary);
  box-shadow: var(--shadow-sm);
}

.logout-link {
  flex-shrink: 0;
  margin-top: var(--sp-2);
}

.nav-link-item.nhom-dang-o { background: rgba(255, 255, 255, 0.16); color: #fff; }
.nav-mui { margin-left: auto; font-size: .8rem !important; width: 26px !important; height: 26px; display: inline-flex !important;
  align-items: center; justify-content: center; border-radius: 6px; cursor: pointer; transition: background-color .15s, transform .15s; }
/* #228: rê chuột vào mũi tên → nền sáng + phóng nhẹ để biết bấm được (bấm = mở / đóng mục con) */
.nav-mui:hover { background: rgba(255, 255, 255, 0.28); transform: scale(1.15); box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.35); }
.nav-con { margin: 0 0 6px 18px; padding-left: 10px; border-left: 1px solid rgba(255, 255, 255, 0.25); }
.nav-con-item { display: flex; align-items: center; gap: 10px; padding: 6px 12px; margin-bottom: 2px; border-radius: var(--radius-sm, 6px);
  color: rgba(255, 255, 255, 0.85); text-decoration: none; font-size: 13px; white-space: nowrap; }
.nav-con-item i { font-size: .9rem; width: 16px; text-align: center; }
.nav-con-item:hover { background: rgba(255, 255, 255, 0.12); color: #fff; }
.nav-con-item.active { background: #fff; color: var(--c-primary); font-weight: 600; }
.nav-dem { margin-left: auto; min-width: 20px; height: 20px; padding: 0 6px; border-radius: 10px; background: #F5B301; color: #1F2933; font-size: 11.5px; font-weight: 800; display: inline-flex; align-items: center; justify-content: center; }
.collapsed .nav-dem { position: absolute; margin: 0; transform: translate(10px, -10px); }
/* collapsed: hide labels, center icons */
.collapsed .nav-label { display: none; }
.collapsed .nav-link-item { justify-content: center; padding: 10px 0; gap: 0; }
</style>
