<script setup>
// Thẻ một phiếu trả hàng / bảo hành phía khách: trạng thái, tiến trình, các dòng (UC-DT-02).
import { computed } from 'vue'
import { tienTrinh, badgeTrangThai } from '../../utils/traHang'
import { vnd } from '../../utils/format'

const props = defineProps({ phieu: { type: Object, required: true } })
const buoc = computed(() => tienTrinh(props.phieu.trangThai))
function d(s) { return s ? String(s).slice(0, 10) : '' }
</script>

<template>
  <div class="pth">
    <div class="d-flex flex-wrap align-items-center gap-2 mb-2">
      <b style="color:#0B895A">{{ phieu.ma }}</b>
      <span class="text-muted small">{{ phieu.loaiPhieuText }} · HĐ {{ phieu.maHoaDon }} · gửi {{ d(phieu.ngayYeuCau) }}</span>
      <span class="badge-soft ms-auto" :class="badgeTrangThai(phieu.trangThai)">{{ phieu.trangThaiText }}</span>
    </div>

    <ol class="steps">
      <li v-for="s in buoc" :key="s.label" :class="s.state">
        <span class="dot"><i v-if="s.state === 'done'" class="bi bi-check"></i><i v-else-if="s.state === 'fail'" class="bi bi-x"></i></span>
        {{ s.label }}
      </li>
    </ol>

    <ul class="list-unstyled small mb-2">
      <li v-for="l in phieu.dong" :key="l.id">
        {{ l.tenSanPham }} <span class="text-muted">({{ l.sku }}) × {{ l.soLuong }}</span> — {{ l.lyDo }}
      </li>
    </ul>

    <div class="small text-muted" v-if="phieu.ghiChuKiemTra">Kiểm tra: {{ phieu.ghiChuKiemTra }}</div>
    <div class="small" :class="phieu.trangThai === 3 ? 'text-danger' : 'text-muted'" v-if="phieu.ghiChuDuyet">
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
.steps { display:flex; gap:6px; list-style:none; padding:0; margin:0 0 10px; }
.steps li { flex:1; font-size:12px; color:#9aa3af; display:flex; align-items:center; gap:6px; border-top:3px solid #e5e9ef; padding-top:6px; }
.steps .dot { width:18px; height:18px; border-radius:50%; background:#e5e9ef; display:inline-flex; align-items:center; justify-content:center; font-size:13px; color:#fff; }
.steps li.done { color:#157347; border-color:#0B895A; } .steps li.done .dot { background:#0B895A; }
.steps li.current { color:#9A6700; border-color:#F0B429; font-weight:600; } .steps li.current .dot { background:#F0B429; }
.steps li.fail { color:#B42318; border-color:#B42318; font-weight:600; } .steps li.fail .dot { background:#B42318; }
</style>
