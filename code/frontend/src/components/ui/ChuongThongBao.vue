<script setup>
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useCustomerAuth } from '../../composables/useCustomerAuth'
import { thongBaoApi } from '../../api/thongBao'
import { thoiGianHienThi, iconThongBao } from '../../utils/thongBao'

const router = useRouter()
const { isAuthed, getToken } = useCustomerAuth()

const moDropdown = ref(false)
const dangTai = ref(false)
const danhSach = ref([])
const soChuaDoc = ref(0)
const rootRef = ref(null)

const badgeText = computed(() => {
  if (soChuaDoc.value <= 0) return ''
  return soChuaDoc.value > 99 ? '99+' : String(soChuaDoc.value)
})

async function capNhatSoChuaDoc() {
  const token = getToken()
  if (!token) {
    soChuaDoc.value = 0
    return
  }
  try {
    const res = await thongBaoApi.demChuaDoc(token)
    soChuaDoc.value = Number(res?.soChuaDoc) || 0
  } catch {
    // 401 hoặc lỗi mạng thì bỏ qua
  }
}

async function taiDanhSach() {
  const token = getToken()
  if (!token) return
  dangTai.value = true
  try {
    const res = await thongBaoApi.danhSach(token)
    danhSach.value = Array.isArray(res) ? res : []
    capNhatSoChuaDoc()
  } catch {
    danhSach.value = []
  } finally {
    dangTai.value = false
  }
}

function toggleDropdown() {
  moDropdown.value = !moDropdown.value
  if (moDropdown.value && isAuthed.value) {
    taiDanhSach()
  }
}

async function docMot(tb) {
  const token = getToken()
  if (!tb.daDoc && token) {
    tb.daDoc = true
    if (soChuaDoc.value > 0) soChuaDoc.value--
    try {
      await thongBaoApi.docMot(token, tb.id)
    } catch {
      // lỗi mạng
    }
  }
  moDropdown.value = false
  if (tb.idHoaDon) {
    router.push({ path: '/tai-khoan', query: { tab: 'don-hang' } })
  }
}

async function docHet() {
  const token = getToken()
  if (!token) return
  try {
    await thongBaoApi.docHet(token)
    danhSach.value.forEach(t => { t.daDoc = true })
    soChuaDoc.value = 0
  } catch {
    // lỗi mạng
  }
}

function handleClickOutside(e) {
  if (rootRef.value && !rootRef.value.contains(e.target)) {
    moDropdown.value = false
  }
}

onMounted(() => {
  document.addEventListener('click', handleClickOutside)
  if (isAuthed.value) capNhatSoChuaDoc()
})

onUnmounted(() => {
  document.removeEventListener('click', handleClickOutside)
})

watch(isAuthed, (val) => {
  if (val) capNhatSoChuaDoc()
  else {
    danhSach.value = []
    soChuaDoc.value = 0
  }
})
</script>

<template>
  <div class="chuong-thong-bao position-relative d-inline-block" ref="rootRef">
    <button
      type="button"
      class="btn-chuong d-inline-flex align-items-center gap-1 border-0 bg-transparent p-0"
      @click.stop="toggleDropdown"
      title="Thông báo đơn hàng"
    >
      <span class="bell-icon-wrap position-relative">
        <i :class="soChuaDoc > 0 ? 'bi bi-bell-fill text-warning' : 'bi bi-bell'"></i>
        <span v-if="badgeText" class="badge-dot position-absolute top-0 start-100 translate-middle badge rounded-pill bg-danger">
          {{ badgeText }}
        </span>
      </span>
      <span class="d-none d-sm-inline chuong-label">Thông báo</span>
    </button>

    <!-- Dropdown menu -->
    <div v-if="moDropdown" class="thong-bao-popover shadow border rounded bg-white">
      <div class="popover-header d-flex align-items-center justify-content-between p-2 px-3 border-bottom bg-light">
        <span class="fw-bold small text-dark"><i class="bi bi-bell me-1"></i> Thông báo mới nhận</span>
        <button
          v-if="isAuthed && soChuaDoc > 0"
          type="button"
          class="btn btn-link btn-sm p-0 text-decoration-none small text-success"
          @click.stop="docHet"
        >
          Đọc tất cả
        </button>
      </div>

      <div class="popover-body p-0">
        <!-- Khi chưa đăng nhập -->
        <div v-if="!isAuthed" class="p-4 text-center">
          <i class="bi bi-person-lock text-muted fs-2 d-block mb-2"></i>
          <p class="small text-muted mb-2">Vui lòng đăng nhập để xem thông báo cập nhật đơn hàng của bạn.</p>
          <router-link
            to="/dang-nhap"
            class="btn btn-sm btn-success px-3"
            @click="moDropdown = false"
          >
            Đăng nhập ngay
          </router-link>
        </div>

        <!-- Khi đang tải -->
        <div v-else-if="dangTai" class="p-4 text-center text-muted small">
          <div class="spinner-border spinner-border-sm text-success me-1" role="status"></div>
          Đang tải thông báo...
        </div>

        <!-- Khi không có thông báo -->
        <div v-else-if="!danhSach.length" class="p-4 text-center text-muted small">
          <i class="bi bi-inbox fs-3 d-block mb-1 text-secondary opacity-50"></i>
          Bạn chưa có thông báo nào.
        </div>

        <!-- Danh sách thông báo -->
        <div v-else class="thong-bao-list">
          <div
            v-for="tb in danhSach"
            :key="tb.id"
            class="thong-bao-item d-flex gap-2 p-2 px-3 border-bottom cursor-pointer"
            :class="{ 'da-doc': tb.daDoc, 'chua-doc': !tb.daDoc }"
            @click="docMot(tb)"
          >
            <div class="item-icon pt-1">
              <i :class="iconThongBao(tb.tieuDe)" class="fs-5"></i>
            </div>
            <div class="item-content flex-grow-1">
              <div class="d-flex justify-content-between align-items-start gap-1">
                <span class="item-title small fw-semibold" :class="{ 'text-dark': !tb.daDoc, 'text-muted': tb.daDoc }">
                  {{ tb.tieuDe }}
                </span>
                <span v-if="!tb.daDoc" class="unread-dot bg-primary rounded-circle mt-1" title="Chưa đọc"></span>
              </div>
              <div class="item-desc small text-muted text-break mt-1">{{ tb.noiDung }}</div>
              <div class="item-time text-muted mt-1">{{ thoiGianHienThi(tb.ngayTao) }}</div>
            </div>
          </div>
        </div>
      </div>

      <div v-if="isAuthed" class="popover-footer text-center p-2 border-top bg-light">
        <router-link
          :to="{ path: '/tai-khoan', query: { tab: 'don-hang' } }"
          class="small text-decoration-none text-success fw-semibold"
          @click="moDropdown = false"
        >
          Xem tất cả đơn hàng <i class="bi bi-chevron-right small"></i>
        </router-link>
      </div>
    </div>
  </div>
</template>

<style scoped>
.btn-chuong {
  color: inherit;
  font-size: inherit;
  cursor: pointer;
  transition: opacity 0.2s;
}
.btn-chuong:hover {
  opacity: 0.85;
}
.chuong-label {
  font-size: 0.85rem;
}
.badge-dot {
  font-size: 0.65rem;
  padding: 0.2em 0.45em;
  line-height: 1;
}
.thong-bao-popover {
  position: absolute;
  top: calc(100% + 8px);
  right: 0;
  width: 340px;
  max-width: 90vw;
  z-index: 1050;
  background: #fff;
  border-radius: 8px;
  overflow: hidden;
}
.thong-bao-list {
  max-height: 380px;
  overflow-y: auto;
}
.thong-bao-item {
  transition: background-color 0.15s ease;
  cursor: pointer;
}
.thong-bao-item:hover {
  background-color: #f8f9fa;
}
.thong-bao-item.chua-doc {
  background-color: #f0fdf4;
}
.unread-dot {
  width: 8px;
  height: 8px;
  min-width: 8px;
  display: inline-block;
}
.item-desc {
  font-size: 0.8rem;
  line-height: 1.35;
}
.item-time {
  font-size: 0.72rem;
}
</style>
