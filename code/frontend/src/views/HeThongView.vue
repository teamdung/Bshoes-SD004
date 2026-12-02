<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import AppShell from '../components/layout/AppShell.vue'
import PageHeader from '../components/ui/PageHeader.vue'
import PhanTrang from '../components/ui/PhanTrang.vue'
import { usePhanTrang } from '../composables/usePhanTrang'
import AppButton from '../components/ui/AppButton.vue'
import ConfirmDialog from '../components/ui/ConfirmDialog.vue'
import BangPhiShip from '../components/BangPhiShip.vue'
import CauHinhHoTro from '../components/CauHinhHoTro.vue'
import CauHinhThuGiay from '../components/CauHinhThuGiay.vue'
import { getLogs, downloadLogs, clearLogs } from '../utils/logger'
import { useAuth } from '../composables/useAuth'
import nhatKyApi from '../api/nhatKyThaoTac'

const router = useRouter()
const { user, logout: doLogoutAuth } = useAuth()
// Show who is actually signed in, not a hardcoded 'admin'.
const nguoiDung = computed(() => user.value?.ten || user.value?.ma || '—')
const vaiTro = computed(() => user.value?.vaiTro || '—')

const confirmOpen = ref(false)

function logout() {
  confirmOpen.value = true
}

async function doLogout() {
  confirmOpen.value = false
  // Actually end the session — before this it only navigated away, leaving the
  // user (and their token) in localStorage, so going back in re-entered the app.
  await doLogoutAuth()
  router.push('/login')
}

/* ===== Nhật ký thao tác nhân viên (UC-AD-66) ===== */
const auditLogs = ref([])
const auditLoading = ref(false)
const auditTotal = ref(0)
const auditPage = ref(0)
const auditTotalPages = ref(1)
const auditHanhDongList = ref([])
const filterHanhDong = ref('')
const filterTuKhoa = ref('')

async function loadHanhDongList() {
  try {
    auditHanhDongList.value = await nhatKyApi.danhSachHanhDong()
  } catch {
    auditHanhDongList.value = [
      { ma: 'SUA_GIA', ten: 'Sửa giá' },
      { ma: 'NHAP_KHO', ten: 'Nhập kho' },
      { ma: 'HUY_DON', ten: 'Hủy đơn' },
      { ma: 'XAC_NHAN_THANH_TOAN', ten: 'Xác nhận thanh toán' },
      { ma: 'HOAN_TIEN', ten: 'Hoàn tiền' },
      { ma: 'DOI_QUYEN', ten: 'Đổi quyền' },
      { ma: 'KHOA_TAI_KHOAN', ten: 'Khóa tài khoản' }
    ]
  }
}

async function loadAuditLogs(page = 0) {
  auditLoading.value = true
  auditPage.value = page
  try {
    const res = await nhatKyApi.timKiem({
      page,
      size: 15,
      hanhDong: filterHanhDong.value || undefined,
      tuKhoa: filterTuKhoa.value?.trim() || undefined
    })
    auditLogs.value = res?.content || []
    auditTotal.value = res?.totalElements || 0
    auditTotalPages.value = res?.totalPages || 1
  } catch {
    auditLogs.value = []
    auditTotal.value = 0
  } finally {
    auditLoading.value = false
  }
}

function formatAuditTime(iso) {
  if (!iso) return '—'
  try {
    return new Date(iso).toLocaleString('vi-VN', { hour12: false })
  } catch {
    return iso
  }
}

function auditActionBadge(action) {
  switch (action) {
    case 'SUA_GIA': return 'badge-audit badge-audit--warning'
    case 'NHAP_KHO': return 'badge-audit badge-audit--info'
    case 'HUY_DON':
    case 'KHOA_TAI_KHOAN': return 'badge-audit badge-audit--danger'
    case 'XAC_NHAN_THANH_TOAN':
    case 'HOAN_TIEN': return 'badge-audit badge-audit--success'
    case 'DOI_QUYEN': return 'badge-audit badge-audit--primary'
    default: return 'badge-audit badge-audit--secondary'
  }
}

/* ===== Nhật ký sự kiện (client log) ===== */
const logs = ref([])

function refreshLogs() {
  logs.value = getLogs()
}

onMounted(() => {
  refreshLogs()
  loadHanhDongList()
  loadAuditLogs()
})

const logCount = computed(() => logs.value.length)
const recentLogs = computed(() => logs.value.slice(-50).reverse())
const { trang: logTrang, dong: logDong, batDau: logBd } = usePhanTrang(recentLogs)

function formatTime(iso) {
  try {
    return new Date(iso).toLocaleTimeString('vi-VN', { hour12: false })
  } catch {
    return iso
  }
}

function levelClass(level) {
  if (level === 'error') return 'log-badge log-badge--danger'
  if (level === 'warn') return 'log-badge log-badge--warning'
  return 'log-badge log-badge--info'
}

function onDownload() {
  downloadLogs()
}

const clearConfirmOpen = ref(false)
function askClear() {
  clearConfirmOpen.value = true
}
function doClear() {
  clearLogs()
  clearConfirmOpen.value = false
  refreshLogs()
}
</script>

<template>
  <AppShell>
    <PageHeader title="Hệ thống" />

    <div style="max-width: 520px">
      <div class="card">
        <div class="card-body">
          <p class="mb-1"><b>Người dùng:</b> {{ nguoiDung }}</p>
          <p class="mb-1"><b>Vai trò:</b> {{ vaiTro }}</p>
          <p class="mb-3"><b>Phiên bản:</b> BShoes 1.0 (demo)</p>
          <AppButton variant="danger" @click="logout">Đăng xuất</AppButton>
        </div>
      </div>
    </div>

    <!-- UC-AD-39: bảng phí vận chuyển -->
    <BangPhiShip />

    <!-- UC-AD-61: kênh hỗ trợ khách (nút hỗ trợ nổi ở cửa hàng) -->
    <CauHinhHoTro />
    <CauHinhThuGiay />

    <!-- UC-AD-66: Nhật ký thao tác nhân viên (Audit Log) -->
    <div class="card mt-4">
      <div class="card-body">
        <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-3">
          <div>
            <h6 class="fw-bold mb-1">Nhật ký thao tác nhân viên (Audit Log)</h6>
            <p class="small text-muted mb-0">
              Ghi nhận các thao tác quan trọng: sửa giá, nhập kho, hủy đơn, xác nhận thanh toán, hoàn tiền, đổi quyền.
            </p>
          </div>
          <AppButton size="sm" variant="outline-primary" icon="arrow-clockwise" :disabled="auditLoading" @click="loadAuditLogs(0)">
            Làm mới
          </AppButton>
        </div>

        <!-- Bộ lọc -->
        <div class="row g-2 mb-3">
          <div class="col-md-4 col-sm-6">
            <select class="form-select form-select-sm" v-model="filterHanhDong" @change="loadAuditLogs(0)">
              <option value="">-- Tất cả hành động --</option>
              <option v-for="hd in auditHanhDongList" :key="hd.ma" :value="hd.ma">{{ hd.ten }}</option>
            </select>
          </div>
          <div class="col-md-5 col-sm-6">
            <input type="text" class="form-control form-control-sm" placeholder="Tìm theo mã đối tượng, người thao tác, mô tả..."
                   v-model="filterTuKhoa" data-enter-rieng @keyup.enter="loadAuditLogs(0)" />
          </div>
          <div class="col-md-3 col-sm-12 d-flex gap-2">
            <AppButton size="sm" variant="primary" @click="loadAuditLogs(0)">Tìm kiếm</AppButton>
            <AppButton v-if="filterHanhDong || filterTuKhoa" size="sm" variant="outline-secondary" @click="filterHanhDong = ''; filterTuKhoa = ''; loadAuditLogs(0)">
              Xóa lọc
            </AppButton>
          </div>
        </div>

        <!-- Bảng nhật ký -->
        <div class="table-responsive audit-table-wrap">
          <table class="table table-sm align-middle table-hover mb-0 audit-table">
            <thead>
              <tr>
                <th class="text-center" style="width: 50px">STT</th>
                <th style="width: 150px">Thời gian</th>
                <th style="width: 140px">Người thao tác</th>
                <th style="width: 140px">Hành động</th>
                <th style="width: 150px">Đối tượng</th>
                <th style="width: 220px">Thay đổi (cũ → mới)</th>
                <th>Mô tả</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="auditLoading">
                <td colspan="7" class="text-center text-muted py-4">Đang tải nhật ký...</td>
              </tr>
              <tr v-else-if="!auditLogs.length">
                <td colspan="7" class="text-center text-muted py-4">Chưa có nhật ký thao tác nào</td>
              </tr>
              <tr v-for="(log, i) in auditLogs" :key="log.id">
                <td class="text-center">{{ auditPage * 15 + i + 1 }}</td>
                <td class="text-muted small">{{ formatAuditTime(log.thoiGian) }}</td>
                <td class="fw-semibold small">{{ log.nguoiThaoTac }}</td>
                <td>
                  <span :class="auditActionBadge(log.hanhDong)">
                    {{ log.hanhDongHienThi || log.hanhDong }}
                  </span>
                </td>
                <td class="small">
                  <code>{{ log.doiTuong }}</code>
                  <span v-if="log.doiTuongId" class="text-muted ms-1 fw-semibold">#{{ log.doiTuongId }}</span>
                </td>
                <td class="small">
                  <div v-if="log.giaTriCu || log.giaTriMoi" class="audit-diff">
                    <span v-if="log.giaTriCu" class="diff-old text-muted text-decoration-line-through me-1">{{ log.giaTriCu }}</span>
                    <span v-if="log.giaTriCu && log.giaTriMoi" class="text-muted me-1">→</span>
                    <span v-if="log.giaTriMoi" class="diff-new fw-semibold text-primary">{{ log.giaTriMoi }}</span>
                  </div>
                  <span v-else class="text-muted">—</span>
                </td>
                <td class="small text-break">{{ log.moTa || '—' }}</td>
              </tr>
            </tbody>
          </table>
        </div>

        <!-- Phân trang -->
        <div v-if="auditTotal > 0" class="d-flex justify-content-between align-items-center mt-3 pt-2 border-top flex-wrap gap-2">
          <small class="text-muted">Tổng cộng <b>{{ auditTotal }}</b> thao tác</small>
          <div class="d-flex align-items-center gap-2">
            <button class="btn btn-sm btn-outline-secondary" :disabled="auditPage <= 0" @click="loadAuditLogs(auditPage - 1)">
              ‹ Trước
            </button>
            <span class="small text-muted">Trang {{ auditPage + 1 }} / {{ auditTotalPages }}</span>
            <button class="btn btn-sm btn-outline-secondary" :disabled="auditPage >= auditTotalPages - 1" @click="loadAuditLogs(auditPage + 1)">
              Sau ›
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- Client Logs -->
    <div class="card mt-4">
      <div class="card-body">
        <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-2">
          <h6 class="fw-bold mb-0">Nhật ký sự kiện trình duyệt (Client Log)</h6>
          <div class="d-flex gap-2">
            <AppButton size="sm" variant="outline-secondary" icon="download" @click="onDownload">Tải file log</AppButton>
            <AppButton size="sm" variant="outline-danger" icon="trash" @click="askClear">Xoá log</AppButton>
          </div>
        </div>

        <p class="small text-muted mb-3">
          Đang lưu <b>{{ logCount }}</b> mục (tối đa 400, tự động xoá mục cũ nhất). Log cũng được tự động gửi lên máy
          chủ để lưu chung vào file log server. Nếu máy chủ không truy cập được, hãy bấm "Tải file log" và gửi file
          đó kèm mô tả lỗi để được hỗ trợ.
        </p>

        <div class="log-table-wrap">
          <table class="table table-sm align-middle mb-0 log-table">
            <thead>
              <tr>
                <th class="text-center" style="width:50px">STT</th>
                <th style="width:90px">Giờ</th>
                <th style="width:80px">Mức</th>
                <th style="width:90px">Nhóm</th>
                <th>Thông điệp</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(l, i) in logDong" :key="i">
                <td class="text-center">{{ logBd + i + 1 }}</td>
                <td class="text-muted">{{ formatTime(l.t) }}</td>
                <td><span :class="levelClass(l.level)">{{ l.level }}</span></td>
                <td class="text-muted">{{ l.category }}</td>
                <td class="log-msg">{{ l.message }}</td>
              </tr>
              <tr v-if="!recentLogs.length">
                <td colspan="5" class="text-center text-muted py-4">Chưa có log nào</td>
              </tr>
            </tbody>
          </table>
        </div>
        <PhanTrang :trang="logTrang" :so-muc="recentLogs.length" :moi-trang="15" don-vi="log" @doi="logTrang = $event" />
      </div>
    </div>

    <ConfirmDialog v-model:open="confirmOpen" title="Đăng xuất" message="Đăng xuất khỏi hệ thống?"
                   confirm-text="Đăng xuất" @confirm="doLogout" />
    <ConfirmDialog
      v-model:open="clearConfirmOpen"
      title="Xoá log"
      message="Xoá toàn bộ nhật ký sự kiện đang lưu trên máy này?"
      @confirm="doClear"
    />
  </AppShell>
</template>

<style scoped>
.audit-table-wrap {
  max-height: 480px;
  overflow: auto;
  border: 1px solid var(--c-border);
  border-radius: 8px;
}
.audit-table thead th {
  position: sticky;
  top: 0;
  background: #fafbfc;
  font-size: 12px;
  text-transform: uppercase;
  letter-spacing: .04em;
  color: var(--c-text-muted);
  white-space: nowrap;
  z-index: 1;
}
.badge-audit {
  display: inline-block;
  padding: .25em .6em;
  border-radius: 6px;
  font-size: .75rem;
  font-weight: 600;
  white-space: nowrap;
}
.badge-audit--warning { background: #fff3cd; color: #856404; }
.badge-audit--info { background: #cff4fc; color: #055160; }
.badge-audit--danger { background: #f8d7da; color: #842029; }
.badge-audit--success { background: #d1e7dd; color: #0f5132; }
.badge-audit--primary { background: #e0cffc; color: #432874; }
.badge-audit--secondary { background: #e2e3e5; color: #41464b; }

.log-table-wrap {
  max-height: 420px;
  overflow: auto;
  border: 1px solid var(--c-border);
  border-radius: 8px;
}
.log-table thead th {
  position: sticky;
  top: 0;
  background: #fafbfc;
  font-size: 12px;
  text-transform: uppercase;
  letter-spacing: .04em;
  color: var(--c-text-muted);
  white-space: nowrap;
  z-index: 1;
}
.log-msg {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: .8rem;
  word-break: break-word;
}
.log-badge {
  display: inline-block;
  padding: .2em .6em;
  border-radius: 999px;
  font-size: .72rem;
  font-weight: 600;
  text-transform: uppercase;
}
.log-badge--danger { background: var(--c-danger-subtle); color: var(--c-danger-text); }
.log-badge--warning { background: var(--c-warning-subtle); color: var(--c-warning-text); }
.log-badge--info { background: var(--c-info-subtle); color: var(--c-info-text); }
</style>
