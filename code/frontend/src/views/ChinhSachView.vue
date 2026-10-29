<script setup>
// Trang chính sách storefront (UC-AD-48): /chinh-sach/:trang. Mọi con số (hạn trả hàng, cọc, phí ship,
// hạn chuyển khoản, tự hoàn thành) đọc từ GET /api/gio-hang/chinh-sach để khớp luật backend.
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { gioHangApi } from '../api/gioHang'
import { CUA_HANG } from '../config/cuaHang'
import { TRANG_CHINH_SACH, soLieuChinhSach, moTaVungShip } from '../utils/chinhSach'
import StoreFooter from '../components/StoreFooter.vue'

const route = useRoute()
const trang = computed(() => TRANG_CHINH_SACH.find(t => t.slug === route.params.trang) || TRANG_CHINH_SACH[0])
const s = ref(soLieuChinhSach())
const coc = computed(() => `${Math.round(s.value.tyLeCoc * 100)}%`)
onMounted(async () => {
  try { s.value = soLieuChinhSach(await gioHangApi.chinhSach()) } catch { /* server offline: dùng mặc định */ }
})
watch(trang, (t) => { document.title = `${t.ten} — BShoes` }, { immediate: true })
</script>

<template>
  <div class="store">
    <header class="shop-head py-3"><div class="container d-flex align-items-center gap-3">
      <router-link to="/home" class="brand text-nowrap"><i class="bi bi-bag-heart-fill"></i> BShoes</router-link>
      <div class="flex-grow-1"></div>
      <router-link to="/home" class="btn btn-sm btn-outline-success"><i class="bi bi-arrow-left"></i> Tiếp tục mua sắm</router-link>
    </div></header>

    <div class="container py-4">
      <div class="cs-grid">
        <nav class="cs-nav" aria-label="Chính sách">
          <router-link v-for="t in TRANG_CHINH_SACH" :key="t.slug" :to="`/chinh-sach/${t.slug}`"
                       :class="{ active: t.slug === trang.slug }" :aria-current="t.slug === trang.slug ? 'page' : null">
            <i class="bi" :class="t.icon"></i> {{ t.ten }}
          </router-link>
        </nav>

        <article class="sec p-4">
          <h4 class="fw-bold mb-3">{{ trang.ten }}</h4>

          <template v-if="trang.slug === 'doi-tra'">
            <p>BShoes nhận <b>trả hàng trong {{ s.hanTraHangNgay }} ngày</b> kể từ ngày đơn hàng hoàn thành (đơn chưa hoàn thành thì tính từ ngày mua).</p>
            <h6>Điều kiện</h6>
            <ul>
              <li>Gửi yêu cầu trong thời hạn trên; hạn tính theo ngày khách gửi yêu cầu.</li>
              <li>Sản phẩm còn đủ tem, hộp, phụ kiện; nhân viên kiểm tra tình trạng trước khi duyệt.</li>
              <li>Trả một phần hoặc cả đơn đều được; mỗi dòng sản phẩm chỉ trả tối đa số lượng đã mua.</li>
            </ul>
            <h6>Cách gửi yêu cầu</h6>
            <ol>
              <li>Vào <router-link to="/doi-tra">Đổi trả</router-link>, nhập mã đơn và số điện thoại đặt hàng.</li>
              <li>Chọn sản phẩm, số lượng và lý do.</li>
              <li>Theo dõi tiến độ: Chờ kiểm tra → Chờ duyệt → Hợp lệ / Từ chối → Hoàn tất.</li>
            </ol>
            <h6>Hình thức xử lý</h6>
            <ul>
              <li><b>Đổi sản phẩm mới</b> cùng mẫu khi cửa hàng còn hàng.</li>
              <li><b>Hoàn tiền</b> theo đơn giá đã mua của sản phẩm trả.</li>
              <li><b>Trả lại khách</b> khi sản phẩm không đủ điều kiện.</li>
            </ul>
            <h6>Hủy đơn trước khi giao</h6>
            <p class="mb-0">Đơn còn <b>Chờ xác nhận</b> khách tự hủy được trong mục Đơn hàng của tôi. Đơn đã thanh toán trước sẽ được hoàn tiền.</p>
          </template>

          <template v-else-if="trang.slug === 'bao-hanh'">
            <p>Thời hạn bảo hành <b>khác nhau theo từng sản phẩm</b>, ghi ở mục "Bảo hành" trên trang chi tiết sản phẩm và tính từ ngày mua. Sản phẩm ghi "Không" thì không áp dụng bảo hành.</p>
            <h6>Phạm vi bảo hành</h6>
            <ul>
              <li>Lỗi do nhà sản xuất: bong keo, sứt chỉ, gãy đế trong điều kiện sử dụng bình thường.</li>
              <li>Không bảo hành hư hỏng do sử dụng sai cách, va đập, ngâm nước, tự sửa chữa.</li>
            </ul>
            <h6>Cách yêu cầu</h6>
            <p class="mb-0">Gửi yêu cầu loại "Bảo hành" tại <router-link to="/doi-tra">Đổi trả</router-link> bằng mã đơn và số điện thoại. Cửa hàng kiểm tra sản phẩm còn trong hạn bảo hành rồi xử lý: sửa và trả lại, hoặc đổi mới.</p>
          </template>

          <template v-else-if="trang.slug === 'van-chuyen'">
            <p>Phí vận chuyển tính theo khu vực giao hàng trên địa chỉ nhận hàng, hiện ngay ở giỏ hàng trước khi đặt.</p>
            <table class="table table-sm align-middle">
              <thead><tr><th>Khu vực</th><th>Phí và thời gian</th></tr></thead>
              <tbody>
                <tr v-for="v in s.phiShip" :key="v.tenVung"><td>{{ v.tenVung }}</td><td>{{ moTaVungShip(v) }}</td></tr>
              </tbody>
            </table>
            <ul class="mb-0">
              <li>Ngày giao dự kiến tính từ ngày đặt, chưa gồm ngày lễ.</li>
              <li>Khi nhận hàng, khách bấm "Đã nhận hàng" trong mục Đơn hàng của tôi. Đơn đang giao quá <b>{{ s.tuHoanThanhNgay }} ngày</b> mà khách không khiếu nại sẽ tự chuyển Hoàn thành.</li>
            </ul>
          </template>

          <template v-else-if="trang.slug === 'thanh-toan'">
            <h6>Mua online</h6>
            <ul>
              <li><b>Thanh toán khi nhận hàng (COD).</b></li>
              <li><b>Chuyển khoản VietQR</b>: quét mã hiện sau khi đặt, nội dung là mã đơn. Cửa hàng xác nhận khi nhận được tiền. Đơn chưa chuyển khoản sau <b>{{ s.hanChuyenKhoanGio }} giờ</b> sẽ tự hủy để trả hàng về kho.</li>
              <li><b>VNPay</b>: thanh toán qua cổng VNPay, đơn tự xác nhận khi thanh toán thành công.</li>
            </ul>
            <h6>Mua tại cửa hàng</h6>
            <p>Tiền mặt, chuyển khoản, thẻ, hoặc kết hợp tiền mặt và chuyển khoản.</p>
            <h6>Đặt trước</h6>
            <p class="mb-0">Sản phẩm chưa có hàng nhận đặt trước với <b>tiền cọc tối thiểu {{ coc }}</b> giá trị phiếu; phần còn lại thanh toán khi nhận hàng.</p>
          </template>

          <template v-else-if="trang.slug === 'bao-mat'">
            <p>BShoes chỉ thu thập thông tin cần để bán hàng và giao hàng: họ tên, số điện thoại, email, địa chỉ nhận hàng và lịch sử mua.</p>
            <ul class="mb-0">
              <li>Thông tin dùng để xác nhận đơn, giao hàng, đổi trả, bảo hành và hỗ trợ khách; không bán cho bên thứ ba.</li>
              <li>Mật khẩu được mã hóa một chiều (BCrypt), nhân viên cũng không xem được.</li>
              <li>Tra cứu đơn của khách vãng lai cần đúng cả mã đơn và số điện thoại.</li>
              <li>Khách sửa thông tin cá nhân, địa chỉ trong mục <router-link to="/tai-khoan">Tài khoản</router-link>; muốn xóa tài khoản liên hệ cửa hàng.</li>
            </ul>
          </template>

          <template v-else-if="trang.slug === 'dieu-khoan'">
            <ul class="mb-0">
              <li>Khi bấm Đặt hàng, khách đồng ý với các chính sách đổi trả, bảo hành, vận chuyển, thanh toán trên trang này.</li>
              <li>Giá, tồn kho được kiểm tra lại lúc đặt; giá trên đơn là giá tại thời điểm đặt thành công.</li>
              <li>Mỗi đơn dùng tối đa một mã giảm giá; mã phải còn hạn, còn lượt và đạt giá trị đơn tối thiểu.</li>
              <li>Thêm vào giỏ không giữ hàng; sản phẩm chỉ được trừ kho khi đặt hàng thành công.</li>
              <li>Cửa hàng có quyền từ chối đơn có thông tin nhận hàng không liên lạc được.</li>
            </ul>
          </template>

          <template v-else>
            <ul class="list-unstyled mb-0 lien-he">
              <li><i class="bi bi-shop"></i> <b>{{ CUA_HANG.ten }}</b> — {{ CUA_HANG.moTa }}</li>
              <li><i class="bi bi-geo-alt"></i> {{ CUA_HANG.diaChi }}</li>
              <li><i class="bi bi-telephone"></i> Hotline: <a :href="`tel:${CUA_HANG.hotline.replace(/\s/g, '')}`">{{ CUA_HANG.hotline }}</a></li>
              <li><i class="bi bi-envelope"></i> Email: <a :href="`mailto:${CUA_HANG.email}`">{{ CUA_HANG.email }}</a></li>
              <li><i class="bi bi-clock"></i> Giờ làm việc: {{ CUA_HANG.gioLamViec }}</li>
            </ul>
          </template>
        </article>
      </div>
    </div>
    <StoreFooter />
  </div>
</template>

<style scoped>
.store { background: #f4f6f8; min-height: 100vh; }
.store a { text-decoration: none; }
.shop-head { background: #fff; border-bottom: 1px solid #e5e9ef; }
.brand { color: #0B895A; font-weight: 800; font-size: 24px; }
.sec { background: #fff; border-radius: 12px; box-shadow: 0 1px 2px rgba(16,24,40,.06); }
.sec h6 { font-weight: 700; margin-top: 16px; }
.sec a { color: #0B895A; }
.cs-grid { display: grid; grid-template-columns: 240px minmax(0, 1fr); gap: 16px; align-items: start; }
.cs-nav { display: flex; flex-direction: column; background: #fff; border-radius: 12px; padding: 8px; box-shadow: 0 1px 2px rgba(16,24,40,.06); }
.cs-nav a { padding: 8px 12px; border-radius: 8px; color: #374151; font-size: 14px; }
.cs-nav a:hover { background: #f3faf7; }
.cs-nav a.active { background: #E7F4EF; color: #0A6E48; font-weight: 600; }
.lien-he li { padding: 4px 0; }
@media (max-width: 768px) {
  .cs-grid { grid-template-columns: 1fr; }
  .cs-nav { flex-direction: row; overflow-x: auto; }
  .cs-nav a { white-space: nowrap; }
}
</style>
