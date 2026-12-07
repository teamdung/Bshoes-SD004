<script setup>
// Logo BShoes (UC-AD-71): ô tổ ong xanh sapphire + chiếc sneaker có cánh ong và sọc vàng mật ong
// ("BShoes" ~ "Bee Shoes"). Dùng chung cho header cửa hàng, đăng nhập, footer, quản trị.
// Hình gốc giống public/favicon.svg — sửa logo thì sửa cả hai.
let dem = 0

const props = defineProps({
  size: { type: Number, default: 36 },         // cạnh biểu tượng (px)
  chu: { type: Boolean, default: true },        // hiện chữ "BShoes"
  toi: { type: Boolean, default: false },       // đặt trên nền tối: chữ trắng
  khauHieu: { type: String, default: '' },      // dòng nhỏ dưới chữ, vd "Bee Shoes · giày chính hãng"
})
// id gradient / clip riêng cho mỗi logo — nhiều logo trên cùng trang không đè nhau
const id = `bl${++dem}`
</script>

<template>
  <span class="brand-logo" :class="{ toi }">
    <svg :width="props.size" :height="props.size" viewBox="0 0 64 64" role="img" aria-label="BShoes" class="bl-mark">
      <defs>
        <linearGradient :id="`${id}-g`" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stop-color="#2E6FD6" /><stop offset="1" stop-color="#0B3485" />
        </linearGradient>
        <clipPath :id="`${id}-c`">
          <path d="M14.5 38C13.6 33 15.6 29.2 19.4 28.6 21.4 28.3 23.2 29 24.6 30.2 26.2 31.6 28.6 31.8 30.6 30.8L33.2 29.6C34.6 31.6 37 33.2 40.6 34.2 45.2 35.4 50.6 36.8 52.2 40 52.8 41.4 52.5 42.6 51.6 43H15Z" />
        </clipPath>
      </defs>
      <path d="M32 3.5 56.5 17.6v28.8L32 60.5 7.5 46.4V17.6z" :fill="`url(#${id}-g)`" :stroke="`url(#${id}-g)`" stroke-width="5" stroke-linejoin="round" />
      <path d="M21.5 28.4C15.6 27.2 11.4 21.6 13.6 17.4 15.8 13.6 21.2 17.6 23.4 27.4Z" fill="#fff" fill-opacity=".72" />
      <path d="M24.6 28.6C22.6 21.6 24.2 13.2 29.2 12.2 34 11.4 32.4 20.6 26.8 28.8Z" fill="#fff" fill-opacity=".92" />
      <path d="M14.5 38C13.6 33 15.6 29.2 19.4 28.6 21.4 28.3 23.2 29 24.6 30.2 26.2 31.6 28.6 31.8 30.6 30.8L33.2 29.6C34.6 31.6 37 33.2 40.6 34.2 45.2 35.4 50.6 36.8 52.2 40 52.8 41.4 52.5 42.6 51.6 43H15Z" fill="#fff" />
      <g :clip-path="`url(#${id}-c)`">
        <rect x="25" y="22" width="4" height="26" transform="rotate(24 27 35)" fill="#F5B301" />
        <rect x="31.5" y="22" width="4" height="26" transform="rotate(24 33.5 35)" fill="#F5B301" />
      </g>
      <path d="M36.2 32.4l2-2M39.4 33.6l1.9-2.1" stroke="#0B3485" stroke-width="1.4" stroke-linecap="round" />
      <path d="M13 43h39.6c1.1 0 1.6 1.2 1 2.2-.6 1.2-1.8 1.8-3.2 1.8H16c-1.8 0-3.1-1.4-3-3z" fill="#F5B301" />
    </svg>
    <span v-if="chu" class="bl-chu" :style="{ fontSize: Math.round(props.size * 0.62) + 'px' }">
      <span class="bl-ten"><span class="bl-b">B</span><span class="bl-s">Shoes</span></span>
      <span v-if="khauHieu" class="bl-khau" :style="{ fontSize: Math.max(9, Math.round(props.size * 0.24)) + 'px' }">{{ khauHieu }}</span>
    </span>
  </span>
</template>

<style scoped>
.brand-logo { display: inline-flex; align-items: center; gap: .45em; text-decoration: none; line-height: 1; }
.bl-mark { flex: none; filter: drop-shadow(0 2px 4px rgba(11, 52, 133, .25)); }
.bl-chu { display: inline-flex; flex-direction: column; gap: 3px; }
.bl-ten { font-weight: 800; letter-spacing: -.02em; }
.bl-b { color: var(--c-accent, #F5B301); }
.bl-s { color: var(--c-primary, #0F52BA); }
.toi .bl-s { color: #fff; }
.bl-khau { font-weight: 600; letter-spacing: .14em; text-transform: uppercase; color: var(--c-text-muted, #6B7280); white-space: nowrap; }
.toi .bl-khau { color: rgba(255, 255, 255, .75); }
</style>
