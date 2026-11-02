import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { seoSanPham } from './seo-plugin.js'

// Where the Spring Boot API lives. Defaults to localhost so a fresh clone just
// works; override on another machine (API on a different host/port) with:
//   VITE_API_TARGET=http://192.168.1.50:8085 npm run dev
const apiTarget = process.env.VITE_API_TARGET || 'http://localhost:8085'
const proxy = { '/api': { target: apiTarget, changeOrigin: true } }

export default defineConfig({
  // seoSanPham: trang /san-pham/<slug> trả kèm thẻ Open Graph cho Zalo / Facebook (UC-AD-63)
  plugins: [vue(), seoSanPham(apiTarget)],
  // host: true — mở cho mạng LAN để điện thoại quét QR thanh toán mô phỏng (UC-AD-69) mở được trang
  server: { port: 5173, host: true, proxy },
  // `npm run preview` serves the production build — it needs the SAME proxy or
  // every /api call (including the log shipping to /api/logs/client) 404s.
  preview: { port: 4173, proxy },
})
