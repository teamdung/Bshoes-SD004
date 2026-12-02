<script setup>
// #211: luồng tin nhắn kiểu Messenger — tin "của mình" bên phải (bong bóng xanh), bên kia bên trái kèm ảnh đại diện ở
// tin cuối nhóm; tên người gửi ở tin đầu nhóm; mốc thời gian khi cách ≥ 15 phút; thông báo hệ thống ở giữa; ảnh bấm
// để phóng to. phia = 'khach' (khung chat của khách) | 'nv' (màn Chat nhân viên).
import { ref, computed } from 'vue'
import { nhomTin, laCuaMinh, tenNguoiGui, chuCaiDau, mauAvatar, gioPhut } from '../../utils/chat'
import { duongDanSanPham } from '../../utils/slug'
import { vnd } from '../../utils/format'

const props = defineProps({
  tin: { type: Array, required: true },
  phia: { type: String, default: 'khach' },
  aiDangTraLoi: { type: Boolean, default: false },
  tenKhach: { type: String, default: 'Khách' },
  khoaMau: { type: [String, Number], default: '' },
  thuAnh: { type: Boolean, default: false },        // #247: hiện nút "Thử lên ảnh" trên thẻ sản phẩm
  dangThu: { type: [Number, null], default: null }, // id mẫu đang tạo ảnh thử
})
const emit = defineEmits(['anh-tai', 'thu-anh'])   // ảnh tải xong làm khung dài thêm → cha cuộn lại xuống cuối
const nhom = computed(() => nhomTin(props.tin))
const phongTo = ref(null)

function avatar(t) {
  if (t.nguoiGui === 'KHACH') return { chu: chuCaiDau(props.tenKhach), mau: mauAvatar(props.khoaMau || props.tenKhach) }
  if (t.nguoiGui === 'AI') return { icon: 'bi-robot', mau: '#6c757d' }
  return { logo: true }
}
// tên trên nhóm: phía khách thấy tên bên cửa hàng; phía nhân viên thấy cả "Trợ lý AI" / tên nhân viên bên mình
function hienTen(x) {
  if (!x.dauNhom || x.t.nguoiGui === 'HE_THONG') return false
  if (props.phia === 'khach') return x.t.nguoiGui !== 'KHACH'
  return x.t.nguoiGui !== 'KHACH'
}
</script>

<template>
  <div class="clt">
    <template v-for="x in nhom" :key="x.t.id">
      <div v-if="x.moc" class="clt-moc">{{ x.moc }}</div>
      <div v-if="x.t.nguoiGui === 'HE_THONG'" class="clt-ht" data-testid="chat-he-thong">{{ x.t.noiDung }}</div>
      <div v-else class="clt-dong" :class="[laCuaMinh(x.t, phia) ? 'minh' : 'ho', { dau: x.dauNhom, cuoi: x.cuoiNhom }]">
        <div v-if="!laCuaMinh(x.t, phia)" class="clt-av">
          <template v-if="x.cuoiNhom">
            <span v-if="avatar(x.t).logo" class="av logo" title="BShoes"><img src="/favicon.svg" alt=""></span>
            <span v-else class="av" :style="{ background: avatar(x.t).mau }" :title="tenNguoiGui(x.t, phia === 'nv')">
              <i v-if="avatar(x.t).icon" class="bi" :class="avatar(x.t).icon"></i><template v-else>{{ avatar(x.t).chu }}</template>
            </span>
          </template>
        </div>
        <div class="clt-cot">
          <div v-if="hienTen(x)" class="clt-ten">{{ tenNguoiGui(x.t, phia === 'nv') }}</div>
          <img v-if="x.t.anh" :src="x.t.anh" class="clt-anh" alt="Ảnh trong cuộc trò chuyện" loading="lazy"
               :data-testid="'anh-' + x.t.nguoiGui.toLowerCase()" @click="phongTo = x.t.anh" @load="emit('anh-tai')">
          <div v-if="x.t.noiDung" class="clt-bong" :class="[x.t.nguoiGui.toLowerCase()]" :title="gioPhut(x.t.thoiGian)"
               :data-testid="'tin-' + x.t.nguoiGui.toLowerCase()">{{ x.t.noiDung }}</div>
          <!-- #245: thẻ sản phẩm AI gợi ý (Thử giày cùng BShoes) -->
          <div v-if="x.t.sanPham?.length" class="clt-the" data-testid="the-san-pham">
            <div v-for="p in x.t.sanPham" :key="p.id" class="clt-sp">
              <router-link :to="duongDanSanPham({ idSanPham: p.id, maSanPham: p.ma, ten: p.ten })" class="clt-sp-link" :data-testid="'sp-' + p.id">
                <img :src="p.anh || '/favicon.svg'" :alt="p.ten" loading="lazy" @load="emit('anh-tai')">
                <div class="clt-sp-ten">{{ p.ten }}</div>
                <div class="clt-sp-gia">{{ vnd(p.giaTu) }}<s v-if="p.giaGoc">{{ vnd(p.giaGoc) }}</s></div>
                <div class="clt-sp-xem">Xem chi tiết</div>
              </router-link>
              <button v-if="thuAnh" type="button" class="clt-sp-thu" :disabled="dangThu != null" :data-testid="'thu-anh-' + p.id"
                      @click="emit('thu-anh', p)">
                <i class="bi" :class="dangThu === p.id ? 'bi-hourglass-split' : 'bi-stars'"></i>
                {{ dangThu === p.id ? 'Đang tạo…' : 'Thử lên ảnh' }}
              </button>
            </div>
          </div>
        </div>
      </div>
    </template>
    <div v-if="aiDangTraLoi" class="clt-dong ho cuoi" data-testid="ai-dang-tra-loi">
      <div class="clt-av"><span class="av" style="background:#6c757d"><i class="bi bi-robot"></i></span></div>
      <div class="clt-bong ai clt-go"><span></span><span></span><span></span></div>
    </div>
    <div v-if="phongTo" class="clt-phong" role="dialog" aria-label="Xem ảnh" data-testid="anh-phong-to" @click="phongTo = null">
      <img :src="phongTo" alt="Ảnh phóng to">
      <button type="button" class="clt-dong-anh" aria-label="Đóng"><i class="bi bi-x-lg"></i></button>
    </div>
  </div>
</template>

<style scoped>
.clt { display:flex; flex-direction:column; gap:2px; }
.clt-moc { align-self:center; font-size:12px; color:#65676b; margin:12px 0 6px; }
.clt-ht { align-self:center; font-size:12px; color:#65676b; text-align:center; max-width:80%; margin:6px 0; }
.clt-dong { display:flex; align-items:flex-end; gap:8px; max-width:78%; }
.clt-dong.dau { margin-top:6px; }
.clt-dong.minh { align-self:flex-end; flex-direction:row-reverse; }
.clt-dong.ho { align-self:flex-start; }
.clt-av { width:28px; flex-shrink:0; }
.av { width:28px; height:28px; border-radius:50%; color:#fff; font-size:12px; font-weight:600; display:flex; align-items:center;
  justify-content:center; overflow:hidden; }
.av.logo { background:#fff; border:1px solid #e4e6eb; }
.av.logo img { width:20px; height:20px; }
.clt-cot { display:flex; flex-direction:column; min-width:0; }
.clt-dong.minh .clt-cot { align-items:flex-end; }
.clt-dong.ho .clt-cot { align-items:flex-start; }
.clt-ten { font-size:12px; color:#65676b; margin:0 12px 2px; }
.clt-bong { padding:8px 12px; border-radius:18px; font-size:15px; line-height:20px; white-space:pre-wrap; word-break:break-word; }
/* bên mình: xanh BShoes; AI phía nhân viên: xanh nhạt để phân biệt với nhân viên */
.clt-dong.minh .clt-bong { background:#0F52BA; color:#fff; }
.clt-dong.minh .clt-bong.ai { background:#dbe7fb; color:#0b2e6b; }
.clt-dong.ho .clt-bong { background:#f0f2f5; color:#050505; }
/* bo góc nhóm như Messenger */
.clt-dong.minh:not(.cuoi) .clt-bong { border-bottom-right-radius:4px; }
.clt-dong.minh:not(.dau) .clt-bong { border-top-right-radius:4px; }
.clt-dong.ho:not(.cuoi) .clt-bong { border-bottom-left-radius:4px; }
.clt-dong.ho:not(.dau) .clt-bong { border-top-left-radius:4px; }
.clt-anh { min-width:64px; min-height:64px; max-width:240px; max-height:260px; background:#f0f2f5; border-radius:14px; cursor:zoom-in; object-fit:cover; margin:2px 0; border:1px solid #e4e6eb; }
.clt-the { display:flex; gap:8px; overflow-x:auto; max-width:300px; padding:6px 2px 2px; }
.clt-sp { flex:0 0 128px; border:1px solid #e4e6eb; border-radius:12px; background:#fff; overflow:hidden; display:flex; flex-direction:column; }
.clt-sp:hover { border-color:#0F52BA; }
.clt-sp-link { text-decoration:none; color:#050505; flex:1; }
.clt-sp-thu { border:none; border-top:1px solid #eef0f3; background:linear-gradient(135deg,#eef3ff,#f3eeff); color:#4a3bd1; font-size:12px; font-weight:600; padding:6px 4px; }
.clt-sp-thu:hover:not(:disabled) { background:linear-gradient(135deg,#dfe8ff,#e9e0ff); }
.clt-sp-thu:disabled { opacity:.6; }
.clt-sp img { width:100%; height:96px; object-fit:contain; background:#f7f8fa; }
.clt-sp-ten { font-size:13px; font-weight:600; line-height:17px; padding:4px 8px 0; display:-webkit-box; -webkit-line-clamp:2; -webkit-box-orient:vertical; overflow:hidden; }
.clt-sp-gia { font-size:13px; color:#d0021b; font-weight:700; padding:2px 8px; }
.clt-sp-gia s { display:block; color:#8a8d91; font-weight:400; font-size:11px; }
.clt-sp-xem { font-size:12px; color:#0F52BA; padding:0 8px 6px; }
.clt-go { display:flex; gap:4px; padding:12px 14px; }
.clt-go span { width:7px; height:7px; border-radius:50%; background:#8a8d91; animation:clt-nhay 1s infinite; }
.clt-go span:nth-child(2) { animation-delay:.15s; } .clt-go span:nth-child(3) { animation-delay:.3s; }
@keyframes clt-nhay { 0%, 60%, 100% { opacity:.3 } 30% { opacity:1 } }
.clt-phong { position:fixed; inset:0; z-index:2000; background:rgba(0,0,0,.85); display:flex; align-items:center; justify-content:center; cursor:zoom-out; }
.clt-phong img { max-width:92vw; max-height:90vh; border-radius:8px; }
.clt-dong-anh { position:absolute; top:16px; right:16px; width:40px; height:40px; border-radius:50%; border:none; background:rgba(255,255,255,.15);
  color:#fff; font-size:18px; }
</style>
