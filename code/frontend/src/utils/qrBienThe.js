// #173: mã QR của biến thể (nội dung = mã biến thể / SKU — quầy bán quét được bằng ô Quét QR).
// Dùng bộ ghi QR có sẵn trong @zxing/browser (không thêm thư viện).
import { BrowserQRCodeSvgWriter } from '@zxing/browser'

/** Chuỗi SVG của mã QR. */
export function qrSvg(noiDung, kichThuoc = 240) {
  const svg = new BrowserQRCodeSvgWriter().write(String(noiDung || ''), kichThuoc, kichThuoc)
  svg.setAttribute('xmlns', 'http://www.w3.org/2000/svg')
  return new XMLSerializer().serializeToString(svg)
}

/** Tên file PNG an toàn từ mã biến thể. */
export function tenFileQr(ma) {
  return `QR-${String(ma || 'bien-the').replace(/[^\w.-]+/g, '_')}.png`
}

/** Vẽ QR (kèm mã in bên dưới) ra PNG rồi tải về. */
export function taiPngQr(ma, kichThuoc = 360) {
  return new Promise((resolve, reject) => {
    const img = new Image()
    img.onload = () => {
      const c = document.createElement('canvas')
      c.width = kichThuoc; c.height = kichThuoc + 40
      const g = c.getContext('2d')
      g.fillStyle = '#fff'; g.fillRect(0, 0, c.width, c.height)
      g.drawImage(img, 0, 0, kichThuoc, kichThuoc)
      g.fillStyle = '#111'; g.font = 'bold 18px Arial, sans-serif'; g.textAlign = 'center'
      g.fillText(String(ma), kichThuoc / 2, kichThuoc + 26)
      const a = document.createElement('a')
      a.href = c.toDataURL('image/png'); a.download = tenFileQr(ma); a.click()
      resolve()
    }
    img.onerror = reject
    img.src = 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(qrSvg(ma, kichThuoc))
  })
}
