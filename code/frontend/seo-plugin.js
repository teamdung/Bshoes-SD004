// Plugin Vite (UC-AD-63): trả HTML của /san-pham/<slug|id> kèm sẵn <title>, description,
// Open Graph, canonical. Zalo / Facebook / Google bot không chạy JavaScript nên chỉ thấy thẻ
// có trong HTML server trả về. Chạy cho cả `npm run dev` và `npm run preview`; khi deploy
// sau một máy chủ khác (nginx, Spring) cần làm tương tự ở đó.
import fs from 'node:fs'
import path from 'node:path'
import { chenVaoHtml, metaSanPham } from './src/utils/seo.js'
import { docThamSo } from './src/utils/slug.js'

const TRANG_SAN_PHAM = /^\/san-pham\/([^/.?#]+)\/?(?:\?.*)?$/

function originCua(req) {
  const proto = String(req.headers['x-forwarded-proto'] || 'http').split(',')[0].trim()
  const host = String(req.headers['x-forwarded-host'] || req.headers.host || 'localhost').split(',')[0].trim()
  return `${proto}://${host}`
}

async function layMeta(apiTarget, url, origin) {
  const m = url.match(TRANG_SAN_PHAM)
  if (!m) return null
  const ts = docThamSo(decodeURIComponent(m[1]))
  if (!ts) return null
  const api = ts.id != null ? `${apiTarget}/api/san-pham/${ts.id}` : `${apiTarget}/api/san-pham/ma/${encodeURIComponent(ts.ma)}`
  try {
    const r = await fetch(api, { signal: AbortSignal.timeout(3000) })
    return r.ok ? metaSanPham(await r.json(), origin) : null
  } catch {
    return null   // backend tắt / chậm: trả trang thường, SPA vẫn chạy
  }
}

export function seoSanPham(apiTarget) {
  const xuLy = (docHtml) => async (req, res, next) => {
    const url = req.originalUrl || req.url || ''
    if (req.method !== 'GET' || !TRANG_SAN_PHAM.test(url)) return next()
    const meta = await layMeta(apiTarget, url, originCua(req))
    if (!meta) return next()
    try {
      const html = chenVaoHtml(await docHtml(url), meta)
      res.statusCode = 200
      res.setHeader('Content-Type', 'text/html; charset=utf-8')
      res.end(html)
    } catch (e) {
      next(e)
    }
  }
  return {
    name: 'bshoes-seo-san-pham',
    configureServer(server) {
      server.middlewares.use(xuLy(async url =>
        server.transformIndexHtml(url, fs.readFileSync(path.resolve(server.config.root, 'index.html'), 'utf-8'))))
    },
    configurePreviewServer(server) {
      const dist = path.resolve(server.config.root, server.config.build.outDir, 'index.html')
      server.middlewares.use(xuLy(async () => fs.readFileSync(dist, 'utf-8')))
    },
  }
}
