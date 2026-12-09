// #267: xuất / đọc file Excel .xlsx THẬT ngay trong trình duyệt, không cần thư viện — mở trên Excel, WPS, Google Sheets
// đúng hàng cột (CSV bị dồn cột vì Excel tiếng Việt dùng ";" làm dấu phân cách; HTML đổi đuôi .xls thì Excel cảnh báo).
// File ghi kiểu ZIP "store" (không nén) — Excel đọc bình thường. Đọc được cả file nén (deflate) do Excel lưu.
import { parseCsvLine } from './csv'

const enc = new TextEncoder()

// ---------------------------------------------------------------- ZIP (store)
let BANG_CRC = null
export function crc32(b) {
  if (!BANG_CRC) {
    BANG_CRC = new Uint32Array(256)
    for (let n = 0; n < 256; n++) {
      let c = n
      for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1
      BANG_CRC[n] = c >>> 0
    }
  }
  let c = 0xffffffff
  for (let i = 0; i < b.length; i++) c = BANG_CRC[(c ^ b[i]) & 255] ^ (c >>> 8)
  return (c ^ 0xffffffff) >>> 0
}

function ghep(mang) {
  const out = new Uint8Array(mang.reduce((s, a) => s + a.length, 0))
  let o = 0
  for (const a of mang) { out.set(a, o); o += a.length }
  return out
}

function zip(files) {
  const phan = [], tm = []
  let off = 0
  for (const f of files) {
    const ten = enc.encode(f.ten), d = f.data, crc = crc32(d)
    const h = new DataView(new ArrayBuffer(30))
    h.setUint32(0, 0x04034b50, true); h.setUint16(4, 20, true); h.setUint16(6, 0x0800, true)
    h.setUint16(12, 0x21, true); h.setUint32(14, crc, true); h.setUint32(18, d.length, true); h.setUint32(22, d.length, true)
    h.setUint16(26, ten.length, true)
    phan.push(new Uint8Array(h.buffer), ten, d)
    const c = new DataView(new ArrayBuffer(46))
    c.setUint32(0, 0x02014b50, true); c.setUint16(4, 20, true); c.setUint16(6, 20, true); c.setUint16(8, 0x0800, true)
    c.setUint16(14, 0x21, true); c.setUint32(16, crc, true); c.setUint32(20, d.length, true); c.setUint32(24, d.length, true)
    c.setUint16(28, ten.length, true); c.setUint32(42, off, true)
    tm.push(new Uint8Array(c.buffer), ten)
    off += 30 + ten.length + d.length
  }
  const kichTm = tm.reduce((s, a) => s + a.length, 0)
  const e = new DataView(new ArrayBuffer(22))
  e.setUint32(0, 0x06054b50, true); e.setUint16(8, files.length, true); e.setUint16(10, files.length, true)
  e.setUint32(12, kichTm, true); e.setUint32(16, off, true)
  return ghep([...phan, ...tm, new Uint8Array(e.buffer)])
}

// ---------------------------------------------------------------- ô / kiểu
const xml = (s) => String(s).replace(/[\u0000-\u0008\u000b\u000c\u000e-\u001f]/g, '')
  .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;')

export function tenCot(i) {
  let s = ''
  for (let n = i + 1; n > 0; n = Math.floor((n - 1) / 26)) s = String.fromCharCode(65 + ((n - 1) % 26)) + s
  return s
}

// kiểu ô (styles.xml cellXfs): 0 mặc định, 1 tiêu đề cột, 2 chữ, 3 số, 4 tiền, 5 tiêu đề bảng, 6 số thập phân
const K = { DAU: 1, CHU: 2, SO: 3, TIEN: 4, TIEU_DE: 5, THAP_PHAN: 6 }

/**
 * Đổi giá trị chữ (CSV / bảng HTML) sang ô Excel: tiền "3.000.000 ₫" → số định dạng tiền, "1.250" → số, "23" → số;
 * chữ số mở đầu bằng 0 (SĐT, mã) hoặc dài quá 15 chữ số giữ dạng chữ để không mất số 0 / làm tròn.
 */
export function oTuChu(v) {
  if (v === null || v === undefined) return { v: '', k: K.CHU }
  if (typeof v === 'number') return Number.isFinite(v) ? { v, k: Number.isInteger(v) ? K.SO : K.THAP_PHAN } : { v: '', k: K.CHU }
  if (typeof v === 'object' && 'v' in v) return v
  const s = String(v).trim()
  let m = s.match(/^(-?)(\d{1,3}(?:\.\d{3})+|\d{1,15})\s?(?:₫|đ|VNĐ|VND)$/i)
  if (m) return { v: Number(m[1] + m[2].replace(/\./g, '')), k: K.TIEN }
  if (/^-?\d{1,3}(?:\.\d{3})+$/.test(s)) return { v: Number(s.replace(/\./g, '')), k: K.SO }
  if (/^-?(?:0|[1-9]\d{0,14})$/.test(s)) return { v: Number(s), k: K.SO }
  if (/^-?(?:0|[1-9]\d{0,10}),\d+$/.test(s)) return { v: Number(s.replace(',', '.')), k: K.THAP_PHAN }
  return { v: String(v), k: K.CHU }
}

function oXml(o, ref, kieuDong) {
  const k = kieuDong ?? o.k
  if (typeof o.v === 'number' && kieuDong === undefined) return `<c r="${ref}" s="${k}"><v>${o.v}</v></c>`
  if (o.v === '' && kieuDong === undefined) return `<c r="${ref}" s="${k}"/>`
  return `<c r="${ref}" s="${k}" t="inlineStr"><is><t xml:space="preserve">${xml(o.v)}</t></is></c>`
}

/**
 * Một sheet: `dong` = [{ o: [giá trị…], kieu: 'dau' | 'tieu-de' | undefined }]. Dòng 'dau' đầu tiên được cố định khi cuộn
 * và bật bộ lọc (khi sheet chỉ có 1 bảng). Độ rộng cột theo nội dung dài nhất (8–60 ký tự).
 */
function sheetXml(sh) {
  const rong = []
  const dauIdx = sh.dong.findIndex(d => d.kieu === 'dau')
  const soBang = sh.dong.filter(d => d.kieu === 'dau').length
  const rows = sh.dong.map((d, r) => {
    const cells = d.o.map((v, c) => {
      const o = oTuChu(v)
      const dai = typeof o.v === 'number' ? (o.k === K.TIEN ? String(Math.round(o.v)).length * 1.35 + 3 : String(o.v).length + 2)
        : Math.max(...String(o.v).split('\n').map(x => x.length))
      if (d.kieu !== 'tieu-de') rong[c] = Math.max(rong[c] || 0, d.kieu === 'dau' ? dai + 2 : dai)
      const kieu = d.kieu === 'dau' ? K.DAU : d.kieu === 'tieu-de' ? K.TIEU_DE : undefined
      return oXml(o, tenCot(c) + (r + 1), kieu)
    }).join('')
    return `<row r="${r + 1}"${d.kieu === 'dau' ? ' ht="22" customHeight="1"' : ''}>${cells}</row>`
  }).join('')
  const cols = rong.length ? `<cols>${rong.map((w, i) => `<col min="${i + 1}" max="${i + 1}" width="${Math.min(60, Math.max(8, Math.ceil(w) + 1))}" customWidth="1"/>`).join('')}</cols>` : ''
  const coDinh = dauIdx >= 0
    ? `<sheetViews><sheetView workbookViewId="0"><pane ySplit="${dauIdx + 1}" topLeftCell="A${dauIdx + 2}" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>`
    : '<sheetViews><sheetView workbookViewId="0"/></sheetViews>'
  const soCot = Math.max(1, ...sh.dong.map(d => d.o.length))
  const loc = dauIdx >= 0 && soBang === 1 && sh.dong.length > dauIdx + 1
    ? `<autoFilter ref="A${dauIdx + 1}:${tenCot(soCot - 1)}${sh.dong.length}"/>` : ''
  const gop = sh.dong.map((d, r) => (d.kieu === 'tieu-de' && soCot > 1 ? `<mergeCell ref="A${r + 1}:${tenCot(soCot - 1)}${r + 1}"/>` : '')).filter(Boolean)
  return '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
    + '<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">'
    + coDinh + '<sheetFormatPr defaultRowHeight="18"/>' + cols + `<sheetData>${rows}</sheetData>` + loc
    + (gop.length ? `<mergeCells count="${gop.length}">${gop.join('')}</mergeCells>` : '') + '</worksheet>'
}

const STYLES = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
  + '<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">'
  + '<numFmts count="2"><numFmt numFmtId="164" formatCode="#,##0"/><numFmt numFmtId="165" formatCode="#,##0&quot; ₫&quot;"/></numFmts>'
  + '<fonts count="3"><font><sz val="11"/><name val="Arial"/></font><font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Arial"/></font>'
  + '<font><b/><sz val="13"/><color rgb="FF0D47A1"/><name val="Arial"/></font></fonts>'
  + '<fills count="3"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill>'
  + '<fill><patternFill patternType="solid"><fgColor rgb="FF0D47A1"/><bgColor indexed="64"/></patternFill></fill></fills>'
  + '<borders count="2"><border><left/><right/><top/><bottom/><diagonal/></border>'
  + '<border><left style="thin"><color rgb="FFBFC5CE"/></left><right style="thin"><color rgb="FFBFC5CE"/></right>'
  + '<top style="thin"><color rgb="FFBFC5CE"/></top><bottom style="thin"><color rgb="FFBFC5CE"/></bottom><diagonal/></border></borders>'
  + '<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>'
  + '<cellXfs count="7"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>'
  + '<xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>'
  + '<xf numFmtId="49" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment vertical="top" wrapText="1"/></xf>'
  + '<xf numFmtId="164" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment vertical="top"/></xf>'
  + '<xf numFmtId="165" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment vertical="top"/></xf>'
  + '<xf numFmtId="0" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1"/>'
  + '<xf numFmtId="4" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment vertical="top"/></xf>'
  + '</cellXfs><cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles></styleSheet>'

/** Tên sheet hợp lệ (≤ 31 ký tự, bỏ : \ / ? * [ ]), không trùng. */
function tenSheet(ten, daDung) {
  let s = String(ten || 'Sheet').replace(/[:\\/?*[\]]/g, ' ').trim().slice(0, 31) || 'Sheet'
  let i = 2
  const goc = s
  while (daDung.has(s.toLowerCase())) s = `${goc.slice(0, 28)} ${i++}`
  daDung.add(s.toLowerCase())
  return s
}

/** Tạo nội dung file .xlsx (Uint8Array) từ các sheet [{ ten, dong: [{ o, kieu }] }]. */
export function taoXlsx(sheets) {
  const daDung = new Set()
  const ds = sheets.map(s => ({ ...s, ten: tenSheet(s.ten, daDung) }))
  const f = (ten, s) => ({ ten, data: enc.encode(s) })
  return zip([
    f('[Content_Types].xml', '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
      + '<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">'
      + '<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>'
      + '<Default Extension="xml" ContentType="application/xml"/>'
      + '<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>'
      + '<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>'
      + ds.map((_, i) => `<Override PartName="/xl/worksheets/sheet${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>`).join('')
      + '</Types>'),
    f('_rels/.rels', '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
      + '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">'
      + '<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>'),
    f('xl/workbook.xml', '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
      + '<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>'
      + ds.map((s, i) => `<sheet name="${xml(s.ten)}" sheetId="${i + 1}" r:id="rId${i + 1}"/>`).join('')
      + '</sheets>'
      + (ds.some(s => s.dong.some(d => d.kieu === 'dau'))
        ? '<definedNames>' + ds.map((s, i) => {
          const dau = s.dong.findIndex(d => d.kieu === 'dau')
          const soBang = s.dong.filter(d => d.kieu === 'dau').length
          if (dau < 0 || soBang !== 1 || s.dong.length <= dau + 1) return ''
          const soCot = Math.max(1, ...s.dong.map(d => d.o.length))
          return `<definedName name="_xlnm._FilterDatabase" localSheetId="${i}" hidden="1">'${xml(s.ten).replace(/'/g, "''")}'!$A$${dau + 1}:$${tenCot(soCot - 1)}$${s.dong.length}</definedName>`
        }).join('') + '</definedNames>'
        : '')
      + '</workbook>'),
    f('xl/_rels/workbook.xml.rels', '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
      + '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">'
      + ds.map((_, i) => `<Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${i + 1}.xml"/>`).join('')
      + `<Relationship Id="rId${ds.length + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/></Relationships>`),
    f('xl/styles.xml', STYLES),
    ...ds.map((s, i) => f(`xl/worksheets/sheet${i + 1}.xml`, sheetXml(s))),
  ])
}

// ---------------------------------------------------------------- dựng sheet từ CSV / HTML
/** Bỏ BOM, tách CSV thành mảng các dòng (mỗi dòng là mảng ô); dòng trống giữ làm dòng cách. */
export function dongTuCsv(text) {
  return String(text ?? '').replace(/^﻿/, '').split(/\r?\n/).map(l => (l.trim() === '' ? [] : parseCsvLine(l)))
}

/**
 * CSV của các hàm csv… → 1 sheet. Dòng đầu là tiêu đề cột. CSV có nhiều phần (cách nhau dòng trống, mỗi phần mở bằng
 * 1 dòng 1 ô là tên phần) thì tên phần in đậm và dòng kế là tiêu đề cột.
 */
export function sheetTuCsv(text, ten = 'Dữ liệu') {
  const raw = dongTuCsv(text)
  while (raw.length && !raw[raw.length - 1].length) raw.pop()
  const coPhan = raw.some(d => !d.length)
  const dong = []
  let truocTrong = true
  raw.forEach((o, i) => {
    if (!o.length) { dong.push({ o: [] }); truocTrong = true; return }
    if (!coPhan) { dong.push({ o, kieu: i === 0 ? 'dau' : undefined }); return }
    if (truocTrong && o.length === 1 && raw[i + 1]?.length > 1) { dong.push({ o, kieu: 'tieu-de' }); truocTrong = false; return }
    const sauTieuDe = dong.length && dong[dong.length - 1].kieu === 'tieu-de'
    dong.push({ o, kieu: truocTrong || sauTieuDe ? 'dau' : undefined })
    truocTrong = false
  })
  return { ten, dong }
}

/** Bảng HTML (các <h1-6> + <table>) → 1 sheet: tiêu đề in đậm, hàng <th> là tiêu đề cột. Dùng DOMParser của trình duyệt. */
export function sheetTuHtml(html, ten = 'Dữ liệu') {
  const doc = new DOMParser().parseFromString(String(html), 'text/html')
  const dong = []
  doc.body.querySelectorAll('h1,h2,h3,h4,h5,h6,table').forEach(el => {
    if (el.tagName !== 'TABLE') {
      if (dong.length) dong.push({ o: [] })
      dong.push({ o: [el.textContent.trim()], kieu: 'tieu-de' })
      return
    }
    if (dong.length && dong[dong.length - 1].kieu !== 'tieu-de') dong.push({ o: [] })
    el.querySelectorAll('tr').forEach(tr => {
      const cells = [...tr.children].filter(c => c.tagName === 'TD' || c.tagName === 'TH')
      dong.push({ o: cells.map(c => c.textContent.trim()), kieu: cells.length && cells.every(c => c.tagName === 'TH') ? 'dau' : undefined })
    })
  })
  return { ten, dong }
}

// ---------------------------------------------------------------- tải xuống
export const MIME_XLSX = 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'

/** Tải file .xlsx. `noiDung` = chuỗi CSV, hoặc 1 sheet / mảng sheet. Trả false nếu môi trường không có DOM (test). */
export function taiExcel(tenFile, noiDung, tenSh) {
  const ten = /\.xlsx$/i.test(tenFile) ? tenFile : tenFile.replace(/\.(csv|xls)$/i, '') + '.xlsx'
  const sheets = typeof noiDung === 'string' ? [sheetTuCsv(noiDung, tenSh)] : Array.isArray(noiDung) ? noiDung : [noiDung]
  try {
    const url = URL.createObjectURL(new Blob([taoXlsx(sheets)], { type: MIME_XLSX }))
    const a = document.createElement('a')
    a.href = url; a.download = ten
    document.body.appendChild(a); a.click(); document.body.removeChild(a)
    setTimeout(() => URL.revokeObjectURL(url), 1000)
    return true
  } catch {
    return false
  }
}

// ---------------------------------------------------------------- đọc .xlsx (nhập file)
async function giaiNen(data) {
  const ds = new DecompressionStream('deflate-raw')
  const buf = await new Response(new Blob([data]).stream().pipeThrough(ds)).arrayBuffer()
  return new Uint8Array(buf)
}

async function moZip(u8) {
  const dv = new DataView(u8.buffer, u8.byteOffset, u8.byteLength)
  let e = u8.length - 22
  while (e >= 0 && dv.getUint32(e, true) !== 0x06054b50) e--
  if (e < 0) throw new Error('Không phải file Excel (.xlsx)')
  const n = dv.getUint16(e + 10, true)
  let p = dv.getUint32(e + 16, true)
  const tep = {}
  const dec = new TextDecoder()
  for (let i = 0; i < n; i++) {
    const kieu = dv.getUint16(p + 10, true), nen = dv.getUint32(p + 20, true)
    const lt = dv.getUint16(p + 28, true), lx = dv.getUint16(p + 30, true), lc = dv.getUint16(p + 32, true)
    const off = dv.getUint32(p + 42, true)
    const ten = dec.decode(u8.subarray(p + 46, p + 46 + lt))
    const bd = off + 30 + dv.getUint16(off + 26, true) + dv.getUint16(off + 28, true)
    const raw = u8.subarray(bd, bd + nen)
    tep[ten] = () => (kieu === 0 ? Promise.resolve(raw) : giaiNen(raw))
    p += 46 + lt + lx + lc
  }
  return tep
}

const viTriCot = (ref) => [...ref.replace(/\d+$/, '')].reduce((s, ch) => s * 26 + ch.charCodeAt(0) - 64, 0) - 1

/** Đọc sheet đầu tiên của file .xlsx → mảng dòng (mảng chuỗi). */
export async function docXlsx(buffer) {
  const tep = await moZip(new Uint8Array(buffer))
  const dec = new TextDecoder()
  const doc = async (ten) => (tep[ten] ? new DOMParser().parseFromString(dec.decode(await tep[ten]()), 'application/xml') : null)
  const ss = await doc('xl/sharedStrings.xml')
  const chung = ss ? [...ss.getElementsByTagName('si')].map(si => [...si.getElementsByTagName('t')].map(t => t.textContent).join('')) : []
  const wb = await doc('xl/workbook.xml')
  const rels = await doc('xl/_rels/workbook.xml.rels')
  let duong = 'xl/worksheets/sheet1.xml'
  const s1 = wb?.getElementsByTagName('sheet')[0]
  const rid = s1?.getAttribute('r:id') || s1?.getAttributeNS('http://schemas.openxmlformats.org/officeDocument/2006/relationships', 'id')
  const rel = rid && rels ? [...rels.getElementsByTagName('Relationship')].find(r => r.getAttribute('Id') === rid) : null
  if (rel) { const t = rel.getAttribute('Target'); duong = t.startsWith('/') ? t.slice(1) : 'xl/' + t.replace(/^\.\//, '') }
  const sh = await doc(duong)
  if (!sh) throw new Error('File Excel không có dữ liệu')
  return [...sh.getElementsByTagName('row')].map(row => {
    const o = []
    for (const c of row.getElementsByTagName('c')) {
      const t = c.getAttribute('t'), v = c.getElementsByTagName('v')[0]?.textContent ?? ''
      const gt = t === 's' ? (chung[Number(v)] ?? '') : t === 'inlineStr' ? [...c.getElementsByTagName('t')].map(x => x.textContent).join('') : v
      o[viTriCot(c.getAttribute('r') || tenCot(o.length))] = gt
    }
    return Array.from(o, x => x ?? '')
  })
}

/**
 * Đọc file người dùng chọn (.xlsx hoặc .csv) → mảng object theo dòng tiêu đề (giống parseCsv), bỏ dòng trống.
 */
export async function docBangTuFile(file) {
  if (/\.xlsx$/i.test(file.name)) {
    const dong = (await docXlsx(await file.arrayBuffer())).filter(d => d.some(x => String(x).trim() !== ''))
    if (!dong.length) return []
    const dau = dong[0].map(h => String(h).trim())
    return dong.slice(1).map(d => Object.fromEntries(dau.map((h, i) => [h, d[i] ?? ''])))
  }
  const { parseCsv } = await import('./csv')
  return parseCsv(await file.text())
}
