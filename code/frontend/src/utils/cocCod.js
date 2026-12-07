// #190: đơn COD có số phải trả TRÊN ngưỡng (mặc định 8.000.000đ) phải cọc trước tỉ lệ % (mặc định 20%),
// làm tròn LÊN tới 1.000đ — khớp CocCodRules ở backend. Ngưỡng / tỉ lệ lấy từ /gio-hang/chinh-sach.

/** Tiền cọc của đơn COD có số phải trả `phaiTra`; 0 = không cần cọc. cs = { cocCodNguong, cocCodTyLe }. */
export function tienCocCod(phaiTra, cs) {
  const nguong = Number(cs?.cocCodNguong), tyLe = Number(cs?.cocCodTyLe)
  const p = Number(phaiTra) || 0
  if (!(nguong > 0) || !(tyLe > 0) || p <= nguong) return 0
  return Math.min(p, Math.ceil(Math.round(p * tyLe) / 100 / 1000) * 1000)
}
