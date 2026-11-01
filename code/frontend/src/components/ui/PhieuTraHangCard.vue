<script setup>
// Thẻ một phiếu trả hàng / bảo hành phía khách: trạng thái, tiến trình, các dòng (UC-DT-02).
import { computed } from 'vue'
import { tienDoKhach, badgeTrangThai } from '../../utils/traHang'
import { vnd } from '../../utils/format'
import { CUA_HANG } from '../../config/cuaHang'

const props = defineProps({
  phieu: { type: Object, required: true },
  khach: { type: Boolean, default: true },   // false = màn quản trị: ẩn lời nhắc gửi hàng cho khách
})
// UC-AD-52: tiến độ theo cách khách hiểu (Chờ duyệt → Đã duyệt → Đã nhận hàng trả → Đã hoàn tiền / Từ chối)
const buoc = computed(() => tienDoKhach(props.phieu))
// Khách chỉ cần biết Chờ duyệt / Đã duyệt / Từ chối / Hoàn tất; "Chờ kiểm tra" là bước nội bộ của cửa hàng.
const NHAN_KHACH = { 0: 'Chờ duyệt', 1: 'Chờ duyệt', 2: 'Đã duyệt', 3: 'Từ chối', 4: 'Hoàn tất' }
function d(s) { return s ? String(s).slice(0, 10) : '' }
</script>

<template>
  <div class="pth">
    <div class="d-flex flex-wrap align-items-center gap-2 mb-2">
      <b style="color:#0B895A">{{ phieu.ma }}</b>
      <span class="text-muted small">{{ phieu.loaiPhieuText }} · HĐ {{ phieu.maHoaDon }} · gửi {{ d(phieu.ngayYeuCau) }}</span>
      <span class="badge-soft ms-auto" :class="badgeTrangThai(phieu.trangThai)">{{ khach ? NHAN_KHACH[phieu.trangThai] || phieu.trangThaiText : phieu.trangThaiText }}</span>
    </div>

    <ol class="steps">
      <li v-for="s in buoc" :key="s.label" :class="s.state">
        <span class="dot"><i v-if="s.state === 'done'" class="bi bi-check"></i><i v-else-if="s.state === 'fail'" class="bi bi-x"></i></span>
        <span>{{ s.label }}<small v-if="s.ngay" class="d-block fw-normal">{{ d(s.ngay) }}</small></span>
      </li>
    </ol>

    <ul class="list-unstyled small mb-2">
      <li v-for="l in phieu.dong" :key="l.id">
        {{ l.tenSanPham }} <span class="text-muted">({{ l.sku }}) × {{ l.soLuong }}</span> — {{ l.lyDo }}
      </li>
    </ul>

    <div v-if="(phieu.anh || []).length || (phieu.video || []).length" class="d-flex flex-wrap gap-2 mb-2">
      <a v-for="u in phieu.anh" :key="u" :href="u" target="_blank" class="bc-anh"><img :src="u" alt="Ảnh bằng chứng"></a>
      <video v-for="u in phieu.video" :key="u" :src="u" controls preload="metadata" class="bc-video"></video>
    </div>
    <div v-if="phieu.trangThai === 3" class="alert alert-danger py-1 px-2 small mb-2 ly-do-tu-choi">
      <b>Yêu cầu bị từ chối:</b> {{ phieu.ghiChuDuyet || 'Liên hệ cửa hàng để biết thêm.' }}
    </div>
    <div v-else-if="khach && phieu.trangThai === 2 && phieu.loaiPhieu === 0 && !phieu.ngayNhanHangTra" class="alert alert-info py-1 px-2 small mb-2">
      Yêu cầu đã được duyệt — vui lòng gửi sản phẩm về cửa hàng ({{ CUA_HANG.diaChi }}) để được hoàn tiền / đổi hàng.
    </div>
    <div class="small text-muted" v-if="phieu.ghiChuKiemTra">Kiểm tra: {{ phieu.ghiChuKiemTra }}</div>
    <div class="small text-muted" v-if="phieu.ghiChuDuyet && phieu.trangThai !== 3">
      Kết quả duyệt: {{ phieu.ghiChuDuyet }}
    </div>
    <div class="small fw-semibold" v-if="phieu.hinhThucXuLyText">
      Xử lý: {{ phieu.hinhThucXuLyText }}<span v-if="Number(phieu.soTienHoan) > 0"> — hoàn {{ vnd(phieu.soTienHoan) }}</span>
    </div>
  </div>
</template>

<style scoped>
.pth { border:1px solid #e5e9ef; border-radius:10px; padding:12px 14px; background:#fff; }
.badge-soft { font-weight:600; font-size:11px; padding:4px 8px; border-radius:999px; white-space:nowrap; }
.b-wait { background:#FFF4E0; color:#9A6700; } .b-done { background:#E6F4EA; color:#157347; }
.b-fail { background:#FDECEA; color:#B42318; } .b-exp { background:#eceff3; color:#556; }
.bc-anh { width:64px; height:64px; border-radius:6px; overflow:hidden; border:1px solid #e5e9ef; }
.bc-anh img { width:100%; height:100%; object-fit:cover; }
.bc-video { width:120px; height:64px; border-radius:6px; background:#000; }
.steps { display:flex; gap:6px; list-style:none; padding:0; margin:0 0 10px; }
.steps li { flex:1; font-size:12px; color:#9aa3af; display:flex; align-items:center; gap:6px; border-top:3px solid #e5e9ef; padding-top:6px; }
.steps .dot { width:18px; height:18px; border-radius:50%; background:#e5e9ef; display:inline-flex; align-items:center; justify-content:center; font-size:13px; color:#fff; }
.steps li.done { color:#157347; border-color:#0B895A; } .steps li.done .dot { background:#0B895A; }
.steps li.current { color:#9A6700; border-color:#F0B429; font-weight:600; } .steps li.current .dot { background:#F0B429; }
.steps li.fail { color:#B42318; border-color:#B42318; font-weight:600; } .steps li.fail .dot { background:#B42318; }
</style>
