// Thu nhỏ ảnh trên trình duyệt trước khi tải lên (đánh giá UC-AD-44, bằng chứng trả hàng UC-AD-52):
// cạnh dài ≤ 1280px, JPEG chất lượng 0,82 — ảnh điện thoại vài MB còn vài trăm KB, dưới giới hạn 1MB.
import { kichThuocThuNho } from './danhGia'

export function thuNhoAnh(file) {
  return new Promise((resolve, reject) => {
    const url = URL.createObjectURL(file)
    const img = new Image()
    img.onload = () => {
      const { rong, cao } = kichThuocThuNho(img.naturalWidth, img.naturalHeight)
      const c = document.createElement('canvas')
      c.width = rong; c.height = cao
      c.getContext('2d').drawImage(img, 0, 0, rong, cao)
      URL.revokeObjectURL(url)
      c.toBlob(b => (b ? resolve(new File([b], 'anh.jpg', { type: 'image/jpeg' })) : reject(new Error('Không thu nhỏ được ảnh.'))), 'image/jpeg', 0.82)
    }
    img.onerror = () => { URL.revokeObjectURL(url); reject(new Error('Ảnh hỏng hoặc không đọc được.')) }
    img.src = url
  })
}

/** Thời lượng video (giây) đọc từ metadata; không đọc được thì NaN. */
export function thoiLuongVideo(file) {
  return new Promise(resolve => {
    const url = URL.createObjectURL(file)
    const v = document.createElement('video')
    v.preload = 'metadata'
    v.onloadedmetadata = () => { URL.revokeObjectURL(url); resolve(v.duration) }
    v.onerror = () => { URL.revokeObjectURL(url); resolve(NaN) }
    v.src = url
  })
}
