package com.vn.test.bshoes.service.impl;

import com.vn.test.bshoes.dto.CapNhatPhieuTraRequest;
import com.vn.test.bshoes.dto.HoaDonTraHangDto;
import com.vn.test.bshoes.dto.PhieuTraHangDto;
import com.vn.test.bshoes.dto.SanPhamTraVeDto;
import com.vn.test.bshoes.dto.XuLyTraVeRequest;
import com.vn.test.bshoes.dto.TaoPhieuTraRequest;
import com.vn.test.bshoes.entity.PhieuTraHang;
import com.vn.test.bshoes.entity.PhieuTraHangChiTiet;
import com.vn.test.bshoes.entity.SanPhamTraVe;
import com.vn.test.bshoes.repository.PhieuTraHangRepository;
import com.vn.test.bshoes.repository.SanPhamTraVeRepository;
import com.vn.test.bshoes.repository.TraHangKhoWriter;
import com.vn.test.bshoes.repository.TraHangHoaDonReader;
import com.vn.test.bshoes.repository.TraHangHoaDonReader.DongHoaDon;
import com.vn.test.bshoes.repository.TraHangHoaDonReader.HoaDonInfo;
import com.vn.test.bshoes.service.PhieuTraHangService;
import com.vn.test.bshoes.service.DiemThuongService;
import com.vn.test.bshoes.service.ThongBaoService;
import com.vn.test.bshoes.service.TraHangRules;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.vn.test.bshoes.service.TraHangCodes.*;

@Service
public class PhieuTraHangServiceImpl implements PhieuTraHangService {

    private static final String KHONG_TIM_THAY = "Không tìm thấy hóa đơn khớp mã và số điện thoại.";

    private final PhieuTraHangRepository phieuRepository;
    private final TraHangHoaDonReader hoaDonReader;
    private final SanPhamTraVeRepository traVeRepository;
    private final TraHangKhoWriter khoWriter;

    public PhieuTraHangServiceImpl(PhieuTraHangRepository phieuRepository, TraHangHoaDonReader hoaDonReader,
                                   SanPhamTraVeRepository traVeRepository, TraHangKhoWriter khoWriter) {
        this.phieuRepository = phieuRepository;
        this.hoaDonReader = hoaDonReader;
        this.traVeRepository = traVeRepository;
        this.khoWriter = khoWriter;
    }

    // UC-AD-45: báo kết quả đổi trả cho khách. Setter không bắt buộc để test dựng bằng
    // constructor không phải đổi; null = không gửi.
    private ThongBaoService thongBaoService;

    @Autowired(required = false)
    public void setThongBaoService(ThongBaoService thongBaoService) {
        this.thongBaoService = thongBaoService;
    }

    // UC-AD-60: trả hàng hoàn tiền thì thu lại điểm đã cộng theo tỉ lệ tiền hoàn.
    private DiemThuongService diemThuongService;

    @Autowired(required = false)
    public void setDiemThuongService(DiemThuongService diemThuongService) {
        this.diemThuongService = diemThuongService;
    }

    // UC-AD-66: hoàn tiền qua phiếu trả hàng ghi nhật ký thao tác (ai, lúc nào, bao nhiêu).
    private com.vn.test.bshoes.service.NhatKyThaoTacService nhatKyThaoTacService;

    @Autowired(required = false)
    public void setNhatKyThaoTacService(com.vn.test.bshoes.service.NhatKyThaoTacService nhatKyThaoTacService) {
        this.nhatKyThaoTacService = nhatKyThaoTacService;
    }

    private void baoKetQua(PhieuTraHang p, String ketQua) {
        if (thongBaoService != null) thongBaoService.ketQuaDoiTra(p.getIdHoaDon(), p.getMaPhieuTra(), ketQua);
    }

    // ---------- UC-DT-01 ----------

    @Override
    @Transactional(readOnly = true)
    public HoaDonTraHangDto traCuuHoaDon(String maHoaDon, String soDienThoai) {
        return traCuu(xacThucKhach(maHoaDon, soDienThoai));
    }

    private HoaDonTraHangDto traCuu(HoaDonInfo hd) {
        HoaDonTraHangDto d = new HoaDonTraHangDto();
        d.setId(hd.id());
        d.setMa(hd.ma());
        d.setTenKhach(hd.tenKhach());
        d.setNgayMua(ds(hd.ngayTao()));
        d.setDuocYeuCau(hd.trangThai() == HOA_DON_HOAN_THANH);
        if (!d.isDuocYeuCau()) {
            d.setLyDoKhongDuoc("Chỉ gửi yêu cầu trả hàng cho đơn đã hoàn thành.");
        }
        for (DongHoaDon l : hoaDonReader.findDong(hd.id())) {
            HoaDonTraHangDto.Dong x = new HoaDonTraHangDto.Dong();
            x.setIdHoaDonChiTiet(l.idHoaDonChiTiet());
            x.setSku(l.sku());
            x.setTenSanPham(l.tenSanPham());
            x.setDonGia(l.donGia());
            x.setSoLuong(l.soLuong());
            x.setConLai(l.conLai());
            if (hd.ngayTao() != null) {
                x.setHanTraHang(ds(hd.mocTraHang().plusDays(HAN_TRA_HANG_NGAY)));
            }
            d.getDong().add(x);
        }
        return d;
    }

    @Override
    @Transactional
    public PhieuTraHangDto taoPhieu(TaoPhieuTraRequest req, String nguoiTao) {
        if (req == null) throw new IllegalArgumentException("Thiếu dữ liệu yêu cầu.");
        if (req.getDong() == null || req.getDong().isEmpty()) {
            throw new IllegalArgumentException("Chọn ít nhất một sản phẩm cần trả.");
        }
        return tao(xacThucKhach(req.getMaHoaDon(), req.getSoDienThoai()), req, nguoiTao);
    }

    private PhieuTraHangDto tao(HoaDonInfo hd, TaoPhieuTraRequest req, String nguoiTao) {
        if (hd.trangThai() != HOA_DON_HOAN_THANH) {
            throw new IllegalStateException("Chỉ gửi yêu cầu trả hàng cho đơn đã hoàn thành.");
        }

        Map<Integer, DongHoaDon> dongHd = hoaDonReader.findDong(hd.id()).stream()
                .collect(Collectors.toMap(DongHoaDon::idHoaDonChiTiet, Function.identity()));
        LocalDateTime now = LocalDateTime.now();

        PhieuTraHang p = new PhieuTraHang();
        // ma_phieu_tra NOT NULL + UNIQUE nhưng mã thật dựa vào id IDENTITY:
        // lưu tạm một mã duy nhất rồi đổi ngay sau khi có id.
        p.setMaPhieuTra("TMP" + Long.toString(System.nanoTime(), 36));
        p.setIdHoaDon(hd.id());
        p.setIdKhachHang(hd.idKhachHang());
        p.setLoaiPhieu(LOAI_TRA_HANG);
        p.setNgayYeuCau(now);
        p.setSoTienHoan(BigDecimal.ZERO);
        p.setTrangThai(TT_CHO_KIEM_TRA);
        p.setNguoiTao(cat(nguoiTao, 50));
        p.setNguoiCapNhat(cat(nguoiTao, 50));
        p.setNgayTao(now);
        p.setNgayCapNhat(now);
        p.setTrangThaiXoa(false);

        Set<Integer> daChon = new HashSet<>();
        for (TaoPhieuTraRequest.Dong r : req.getDong()) {
            DongHoaDon l = r.getIdHoaDonChiTiet() == null ? null : dongHd.get(r.getIdHoaDonChiTiet());
            if (l == null) throw new IllegalArgumentException("Sản phẩm không thuộc hóa đơn " + hd.ma() + ".");
            if (!daChon.add(l.idHoaDonChiTiet())) {
                throw new IllegalArgumentException("Sản phẩm " + l.sku() + " bị chọn hai lần.");
            }
            int sl = r.getSoLuong() == null ? 0 : r.getSoLuong();
            if (sl < 1) throw new IllegalArgumentException("Số lượng của " + l.sku() + " phải lớn hơn 0.");
            if (sl > l.conLai()) {
                throw new IllegalArgumentException("Sản phẩm " + l.sku() + " chỉ còn " + l.conLai()
                        + " chiếc có thể yêu cầu.");
            }
            String lyDo = r.getLyDo() == null ? "" : r.getLyDo().trim();
            if (lyDo.isEmpty()) throw new IllegalArgumentException("Nhập lý do cho " + l.sku() + ".");
            if (lyDo.length() > 255) throw new IllegalArgumentException("Lý do tối đa 255 ký tự.");

            PhieuTraHangChiTiet ct = new PhieuTraHangChiTiet();
            ct.setIdHoaDonChiTiet(l.idHoaDonChiTiet());
            ct.setIdSanPhamChiTiet(l.idSanPhamChiTiet());
            ct.setSku(l.sku());
            ct.setTenSanPham(l.tenSanPham());
            ct.setDonGia(l.donGia());
            ct.setSoLuong(sl);
            ct.setSoTienHoan(BigDecimal.ZERO);
            ct.setLyDo(lyDo);
            ct.setNgayTao(now);
            p.addChiTiet(ct);
        }

        // UC-AD-52: trả hàng — lý do chọn sẵn, còn trong hạn đổi trả, có ảnh bằng chứng.
        for (PhieuTraHangChiTiet ct : p.getChiTiet()) {
            if (!TraHangRules.lyDoHopLe(ct.getLyDo())) {
                throw new IllegalArgumentException("Chọn lý do trả hàng cho " + ct.getSku() + ": "
                        + String.join(", ", TraHangRules.LY_DO_TRA).toLowerCase() + ".");
            }
        }
        LocalDateTime han = hd.mocTraHang().plusDays(HAN_TRA_HANG_NGAY);
        if (now.isAfter(han)) {
            throw new IllegalStateException("Đơn " + hd.ma() + " đã quá hạn đổi trả (hạn đến "
                    + han.toLocalDate().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")) + ").");
        }
        String loiBc = TraHangRules.loiBangChung(req.getAnh(), req.getVideo(), true);
        if (loiBc != null) throw new IllegalArgumentException(loiBc);
        themBangChung(p, req.getAnh(), TraHangRules.LOAI_ANH, now);
        themBangChung(p, req.getVideo(), TraHangRules.LOAI_VIDEO, now);

        p = phieuRepository.save(p);
        p.setMaPhieuTra(maPhieu(p.getId()));
        return toDto(luu(p), hd);
    }

    // ---------- #261: nhập CSV (nhân viên) ----------

    @Override
    @Transactional
    public List<com.vn.test.bshoes.dto.NhapPhieuTraCsvRequest.KetQua> nhapCsv(com.vn.test.bshoes.dto.NhapPhieuTraCsvRequest req, String nguoiTao) {
        if (req == null || req.getDong() == null || req.getDong().isEmpty()) {
            throw new IllegalArgumentException("File không có dòng dữ liệu nào.");
        }
        // gộp theo mã hóa đơn, giữ thứ tự xuất hiện
        Map<String, List<com.vn.test.bshoes.dto.NhapPhieuTraCsvRequest.Dong>> theoHd = new java.util.LinkedHashMap<>();
        for (var d : req.getDong()) {
            String ma = d.getMaHoaDon() == null ? "" : d.getMaHoaDon().trim();
            theoHd.computeIfAbsent(ma, k -> new java.util.ArrayList<>()).add(d);
        }
        List<com.vn.test.bshoes.dto.NhapPhieuTraCsvRequest.KetQua> kq = new java.util.ArrayList<>();
        for (var e : theoHd.entrySet()) {
            String ma = e.getKey();
            try {
                if (ma.isEmpty()) throw new IllegalArgumentException("Thiếu mã hóa đơn.");
                HoaDonInfo hd = hoaDonReader.findHoaDonByMa(ma)
                        .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy hóa đơn " + ma + "."));
                Map<String, DongHoaDon> theoSku = hoaDonReader.findDong(hd.id()).stream()
                        .collect(Collectors.toMap(l -> l.sku().trim().toUpperCase(), Function.identity(), (a, b) -> a));
                TaoPhieuTraRequest t = new TaoPhieuTraRequest();
                t.setMaHoaDon(ma);
                t.setDong(new java.util.ArrayList<>());
                java.util.LinkedHashSet<String> anh = new java.util.LinkedHashSet<>();
                for (var d : e.getValue()) {
                    String sku = d.getSku() == null ? "" : d.getSku().trim().toUpperCase();
                    DongHoaDon l = theoSku.get(sku);
                    if (l == null) throw new IllegalArgumentException("SKU " + d.getSku() + " không có trong hóa đơn " + ma + ".");
                    TaoPhieuTraRequest.Dong td = new TaoPhieuTraRequest.Dong();
                    td.setIdHoaDonChiTiet(l.idHoaDonChiTiet());
                    td.setSoLuong(d.getSoLuong());
                    td.setLyDo(d.getLyDo());
                    t.getDong().add(td);
                    if (d.getAnh() != null) {
                        for (String u : d.getAnh().split("\\|")) if (!u.isBlank()) anh.add(u.trim());
                    }
                }
                t.setAnh(new java.util.ArrayList<>(anh));
                kq.add(new com.vn.test.bshoes.dto.NhapPhieuTraCsvRequest.KetQua(ma, tao(hd, t, nguoiTao).getMa(), null));
            } catch (IllegalArgumentException | IllegalStateException ex) {
                kq.add(new com.vn.test.bshoes.dto.NhapPhieuTraCsvRequest.KetQua(ma, null, ex.getMessage()));
            }
        }
        return kq;
    }

    // ---------- UC-DT-02 ----------

    @Override
    @Transactional(readOnly = true)
    public List<PhieuTraHangDto> danhSachCuaKhach(String maHoaDon, String soDienThoai) {
        HoaDonInfo hd = xacThucKhach(maHoaDon, soDienThoai);
        return phieuRepository.findByHoaDon(hd.id()).stream().map(p -> toDto(p, hd)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PhieuTraHangDto chiTietCuaKhach(String maPhieu, String soDienThoai) {
        String sdt = digits(soDienThoai);
        String ma = maPhieu == null ? "" : maPhieu.trim();
        PhieuTraHang p = ma.isEmpty() || sdt.isEmpty() ? null : phieuRepository.findByMa(ma).orElse(null);
        HoaDonInfo hd = p == null ? null : hoaDonReader.findHoaDonById(p.getIdHoaDon()).orElse(null);
        if (hd == null || !sdt.equals(digits(hd.soDienThoai()))) {
            throw new IllegalArgumentException("Không tìm thấy phiếu khớp mã và số điện thoại.");
        }
        return toDto(p, hd);
    }

    // ---------- #241: khách đã đăng nhập ----------

    /** Hóa đơn phải thuộc đúng tài khoản; cùng thông báo cho "không có" và "không phải của bạn". */
    private HoaDonInfo hoaDonCuaTaiKhoan(String maHoaDon, int idKhachHang) {
        String ma = maHoaDon == null ? "" : maHoaDon.trim();
        HoaDonInfo hd = ma.isEmpty() ? null : hoaDonReader.findHoaDonByMa(ma).orElse(null);
        if (hd == null || hd.idKhachHang() == null || hd.idKhachHang() != idKhachHang) {
            throw new IllegalArgumentException("Không tìm thấy đơn hàng trong tài khoản của bạn.");
        }
        return hd;
    }

    @Override
    @Transactional(readOnly = true)
    public HoaDonTraHangDto traCuuHoaDonCuaTaiKhoan(String maHoaDon, int idKhachHang) {
        return traCuu(hoaDonCuaTaiKhoan(maHoaDon, idKhachHang));
    }

    @Override
    @Transactional
    public PhieuTraHangDto taoPhieuCuaTaiKhoan(TaoPhieuTraRequest req, int idKhachHang, String nguoiTao) {
        if (req == null) throw new IllegalArgumentException("Thiếu dữ liệu yêu cầu.");
        if (req.getDong() == null || req.getDong().isEmpty()) {
            throw new IllegalArgumentException("Chọn ít nhất một sản phẩm cần trả.");
        }
        return tao(hoaDonCuaTaiKhoan(req.getMaHoaDon(), idKhachHang), req, nguoiTao);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PhieuTraHangDto> danhSachCuaTaiKhoan(int idKhachHang) {
        List<Integer> ids = hoaDonReader.idHoaDonCuaKhach(idKhachHang);
        if (ids.isEmpty()) return List.of();
        Map<Integer, HoaDonInfo> hoaDon = new HashMap<>();
        return phieuRepository.findByHoaDonIn(ids).stream()
                .map(p -> toDto(p, hoaDon.computeIfAbsent(p.getIdHoaDon(), id -> hoaDonReader.findHoaDonById(id).orElse(null))))
                .toList();
    }

    @Override
    @Transactional
    public PhieuTraHangDto huyCuaTaiKhoan(String maPhieu, int idKhachHang, String nguoi) {
        String ma = maPhieu == null ? "" : maPhieu.trim();
        PhieuTraHang p = ma.isEmpty() ? null : phieuRepository.findByMa(ma).orElse(null);
        HoaDonInfo hd = p == null ? null : hoaDonReader.findHoaDonById(p.getIdHoaDon()).orElse(null);
        if (hd == null || hd.idKhachHang() == null || hd.idKhachHang() != idKhachHang) {
            throw new IllegalArgumentException("Không tìm thấy yêu cầu trả hàng trong tài khoản của bạn.");
        }
        if (p.getTrangThai() != TT_CHO_KIEM_TRA && p.getTrangThai() != TT_CHO_DUYET) {
            throw new IllegalStateException("Yêu cầu " + p.getMaPhieuTra() + " đang \"" + TRANG_THAI.get(p.getTrangThai())
                    + "\" — cửa hàng đã xử lý nên không hủy được.");
        }
        p.setTrangThai(TT_KHACH_HUY);
        p.setNguoiCapNhat(nguoi);
        p.setNgayCapNhat(LocalDateTime.now());
        return toDto(luu(p), hd);
    }

    // ---------- M-21 (nhân viên) ----------

    @Override
    @Transactional(readOnly = true)
    public List<PhieuTraHangDto> danhSach(Integer trangThai) {
        Map<Integer, HoaDonInfo> hoaDon = new HashMap<>();
        return phieuRepository.search(trangThai).stream()
                .map(p -> toDto(p, hoaDon.computeIfAbsent(p.getIdHoaDon(),
                        id -> hoaDonReader.findHoaDonById(id).orElse(null))))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PhieuTraHangDto chiTiet(int id) {
        PhieuTraHang p = timPhieu(id);
        return toDto(p, hoaDonReader.findHoaDonById(p.getIdHoaDon()).orElse(null));
    }

    // ---------- UC-DT-04 ----------

    @Override
    @Transactional
    public PhieuTraHangDto kiemTra(int id, CapNhatPhieuTraRequest req, Integer idNhanVien, String nguoiCapNhat) {
        PhieuTraHang p = timPhieu(id);
        yeuCauTrangThai(p, TT_CHO_KIEM_TRA, "kiểm tra");
        if (req == null || req.getDatDieuKien() == null) {
            throw new IllegalArgumentException("Chọn sản phẩm đạt hay không đạt điều kiện.");
        }
        HoaDonInfo hd = hoaDonReader.findHoaDonById(p.getIdHoaDon())
                .orElseThrow(() -> new IllegalStateException("Không tìm thấy hóa đơn của phiếu."));
        LocalDateTime now = LocalDateTime.now();
        p.setDatDieuKien(req.getDatDieuKien());
        p.setTrongHan(trongHan(p, hd));
        p.setGhiChuKiemTra(ghiChu(req.getGhiChu()));
        p.setIdNvKiemTra(idNhanVien);
        p.setNgayKiemTra(now);
        p.setTrangThai(TT_CHO_DUYET);
        dauVet(p, nguoiCapNhat, now);
        return toDto(luu(p), hd);
    }

    // ---------- UC-DT-05 ----------

    @Override
    @Transactional
    public PhieuTraHangDto duyet(int id, CapNhatPhieuTraRequest req, Integer idNhanVien, String nguoiCapNhat) {
        PhieuTraHang p = timPhieu(id);
        yeuCauTrangThai(p, TT_CHO_DUYET, "duyệt");
        if (req == null || req.getKetQua() == null) {
            throw new IllegalArgumentException("Chọn chấp nhận hoặc từ chối.");
        }
        String ghiChu = ghiChu(req.getGhiChu());
        if (req.getKetQua()) {
            if (!Boolean.TRUE.equals(p.getDatDieuKien()) || !Boolean.TRUE.equals(p.getTrongHan())) {
                throw new IllegalStateException("Không chấp nhận được phiếu " + p.getMaPhieuTra()
                        + ": sản phẩm không đạt điều kiện hoặc đã quá hạn.");
            }
        } else if (ghiChu == null) {
            throw new IllegalArgumentException("Nhập lý do từ chối để khách hàng nắm được.");
        }
        LocalDateTime now = LocalDateTime.now();
        p.setKetQuaDuyet(req.getKetQua());
        p.setGhiChuDuyet(ghiChu);
        p.setIdNvDuyet(idNhanVien);
        p.setNgayDuyet(now);
        p.setTrangThai(req.getKetQua() ? TT_HOP_LE : TT_TU_CHOI);
        dauVet(p, nguoiCapNhat, now);
        baoKetQua(p, req.getKetQua() ? "đã được chấp nhận" : "bị từ chối (" + ghiChu + ")");
        return toDto(luu(p), hoaDonReader.findHoaDonById(p.getIdHoaDon()).orElse(null));
    }

    // ---------- UC-DT-03 ----------

    @Override
    @Transactional
    public PhieuTraHangDto xuLy(int id, CapNhatPhieuTraRequest req, Integer idNhanVien, String nguoiCapNhat) {
        PhieuTraHang p = timPhieu(id);
        yeuCauTrangThai(p, TT_HOP_LE, "xử lý");
        Integer hinhThuc = req == null ? null : req.getHinhThuc();
        if (hinhThuc == null || !HINH_THUC.containsKey(hinhThuc)) {
            throw new IllegalArgumentException("Chọn hình thức xử lý: trả lại khách, đổi mới hoặc hoàn tiền.");
        }
        LocalDateTime now = LocalDateTime.now();
        BigDecimal tongHoan = BigDecimal.ZERO;
        for (PhieuTraHangChiTiet ct : p.getChiTiet()) {
            if (hinhThuc == XL_DOI_MOI && !khoWriter.truTon(ct.getIdSanPhamChiTiet(), ct.getSoLuong())) {
                // ném lỗi để @Transactional hoàn tác các dòng đã trừ trước đó
                throw new IllegalStateException("Không đủ tồn kho " + ct.getSku() + " để đổi mới.");
            }
            BigDecimal hoan = hinhThuc == XL_HOAN_TIEN
                    ? ct.getDonGia().multiply(BigDecimal.valueOf(ct.getSoLuong())) : BigDecimal.ZERO;
            ct.setSoTienHoan(hoan);
            tongHoan = tongHoan.add(hoan);
            if (hinhThuc != XL_TRA_LAI_KHACH) {
                SanPhamTraVe tv = new SanPhamTraVe();
                tv.setPhieuTraHangChiTiet(ct);
                tv.setIdSanPhamChiTiet(ct.getIdSanPhamChiTiet());
                tv.setSku(ct.getSku());
                tv.setSoLuong(ct.getSoLuong());
                tv.setNgayTraVe(now);
                tv.setTrangThai(SPTV_CHO_KIEM_TRA);
                traVeRepository.save(tv);
            }
        }
        if (hinhThuc == XL_HOAN_TIEN && tongHoan.signum() > 0 && diemThuongService != null) {
            diemThuongService.hoanTienMotPhan(p.getIdHoaDon(), tongHoan);
        }
        if (hinhThuc == XL_HOAN_TIEN && tongHoan.signum() > 0 && nhatKyThaoTacService != null) {
            nhatKyThaoTacService.ghiLog(nguoiCapNhat, "HOAN_TIEN", "PHIEU_TRA_HANG", p.getMaPhieuTra(), "Hợp lệ",
                    "Đã hoàn " + tongHoan.toPlainString() + " đ", "Hoàn tiền phiếu " + p.getMaPhieuTra());
        }
        if (hinhThuc == XL_HOAN_TIEN && tongHoan.signum() > 0) {
            khoWriter.ghiHoanTien(p.getIdHoaDon(), tongHoan, "Hoàn tiền phiếu " + p.getMaPhieuTra(), cat(nguoiCapNhat, 50));
        }
        if (p.getNgayNhanHangTra() == null) {
            p.setNgayNhanHangTra(now);      // xử lý xong nghĩa là hàng trả đã về cửa hàng
        }
        p.setHinhThucXuLy(hinhThuc);
        p.setSoTienHoan(tongHoan);
        p.setNgayXuLy(now);
        p.setTrangThai(TT_HOAN_TAT);
        if (req.getGhiChu() != null && !req.getGhiChu().isBlank()) {
            String gc = ghiChu(req.getGhiChu());
            p.getChiTiet().forEach(ct -> ct.setGhiChu(gc));
        }
        dauVet(p, nguoiCapNhat, now);
        baoKetQua(p, "đã xử lý xong — " + HINH_THUC.get(hinhThuc).toLowerCase()
                + (tongHoan.signum() > 0 ? ", hoàn " + tongHoan.toPlainString() + " ₫" : ""));
        return toDto(luu(p), hoaDonReader.findHoaDonById(p.getIdHoaDon()).orElse(null));
    }

    // ---------- UC-DT-06 ----------

    @Override
    @Transactional(readOnly = true)
    public List<SanPhamTraVeDto> danhSachTraVe(Integer trangThai) {
        return traVeRepository.search(trangThai).stream().map(PhieuTraHangServiceImpl::toDto).toList();
    }

    @Override
    @Transactional
    public SanPhamTraVeDto xuLyTraVe(int id, XuLyTraVeRequest req, Integer idNhanVien) {
        SanPhamTraVe tv = traVeRepository.findWithPhieu(id)
                .orElseThrow(() -> new IllegalArgumentException("Sản phẩm trả về không tồn tại."));
        if (tv.getTrangThai() != SPTV_CHO_KIEM_TRA) {
            throw new IllegalStateException(tv.getSku() + " đã được xử lý (" + SPTV_TRANG_THAI.get(tv.getTrangThai()) + ").");
        }
        Integer tt = req == null ? null : req.getTrangThai();
        if (tt == null || (tt != SPTV_NHAP_LAI_KHO && tt != SPTV_TRA_NHA_MAY)) {
            throw new IllegalArgumentException("Chọn Nhập lại kho hoặc Trả nhà máy.");
        }
        if (tt == SPTV_NHAP_LAI_KHO) {
            khoWriter.congTon(tv.getIdSanPhamChiTiet(), tv.getSoLuong());
        }
        tv.setTrangThai(tt);
        tv.setIdNvKiemTra(idNhanVien);
        tv.setGhiChu(ghiChu(req.getGhiChu()));
        return toDto(traVeRepository.saveAndFlush(tv));
    }

    private static SanPhamTraVeDto toDto(SanPhamTraVe tv) {
        SanPhamTraVeDto d = new SanPhamTraVeDto();
        PhieuTraHangChiTiet ct = tv.getPhieuTraHangChiTiet();
        d.setId(tv.getId());
        d.setIdPhieu(ct.getPhieuTraHang().getId());
        d.setMaPhieu(ct.getPhieuTraHang().getMaPhieuTra());
        d.setIdSanPhamChiTiet(tv.getIdSanPhamChiTiet());
        d.setSku(tv.getSku());
        d.setTenSanPham(ct.getTenSanPham());
        d.setSoLuong(tv.getSoLuong());
        d.setNgayTraVe(ds(tv.getNgayTraVe()));
        d.setIdNvKiemTra(tv.getIdNvKiemTra());
        d.setGhiChu(tv.getGhiChu());
        d.setTrangThai(tv.getTrangThai());
        d.setTrangThaiText(SPTV_TRANG_THAI.get(tv.getTrangThai()));
        return d;
    }

    /**
     * Trong hạn tính tại ngày khách gửi yêu cầu (không phải ngày nhân viên kiểm tra):
     * HAN_TRA_HANG_NGAY ngày từ ngày hoàn thành đơn (chưa hoàn thành: ngày mua — UC-AD-51).
     */
    boolean trongHan(PhieuTraHang p, HoaDonInfo hd) {
        if (hd.ngayTao() == null) return false;
        LocalDateTime moc = p.getNgayYeuCau() != null ? p.getNgayYeuCau() : LocalDateTime.now();
        return !moc.isAfter(hd.mocTraHang().plusDays(HAN_TRA_HANG_NGAY));
    }

    // ---------- UC-AD-52: nhận hàng trả ----------

    @Override
    @Transactional
    public PhieuTraHangDto nhanHangTra(int id, String nguoiCapNhat) {
        PhieuTraHang p = timPhieu(id);
        yeuCauTrangThai(p, TT_HOP_LE, "xác nhận đã nhận hàng trả");
        if (p.getNgayNhanHangTra() != null) throw new IllegalStateException("Phiếu " + p.getMaPhieuTra() + " đã ghi nhận hàng trả rồi.");
        LocalDateTime now = LocalDateTime.now();
        p.setNgayNhanHangTra(now);
        dauVet(p, nguoiCapNhat, now);
        baoKetQua(p, "cửa hàng đã nhận được hàng trả");
        return toDto(luu(p), hoaDonReader.findHoaDonById(p.getIdHoaDon()).orElse(null));
    }

    private static void themBangChung(PhieuTraHang p, List<String> ds, int loai, LocalDateTime now) {
        if (ds == null) return;
        for (String u : ds) {
            com.vn.test.bshoes.entity.BangChungTraHang b = new com.vn.test.bshoes.entity.BangChungTraHang();
            b.setLoai(loai);
            b.setDuongDan(u);
            b.setNgayTao(now);
            p.addBangChung(b);
        }
    }

    // ---------- helpers ----------

    /**
     * Lưu và flush ngay: các truy vấn SQL thuần trong cùng giao dịch (số lượng còn lại,
     * tồn kho, thanh toán) phải thấy thay đổi của phiếu.
     */
    private PhieuTraHang luu(PhieuTraHang p) {
        return phieuRepository.saveAndFlush(p);
    }

    private PhieuTraHang timPhieu(int id) {
        return phieuRepository.findActiveById(id)
                .orElseThrow(() -> new IllegalArgumentException("Phiếu không tồn tại."));
    }

    private static void yeuCauTrangThai(PhieuTraHang p, int trangThai, String buoc) {
        if (p.getTrangThai() == null || p.getTrangThai() != trangThai) {
            throw new IllegalStateException("Phiếu " + p.getMaPhieuTra() + " đang ở trạng thái \""
                    + TRANG_THAI.get(p.getTrangThai()) + "\", không thể " + buoc + ".");
        }
    }

    private static void dauVet(PhieuTraHang p, String nguoi, LocalDateTime now) {
        p.setNguoiCapNhat(cat(nguoi, 50));
        p.setNgayCapNhat(now);
    }

    private static String ghiChu(String s) {
        if (s == null || s.isBlank()) return null;
        String t = s.trim();
        if (t.length() > 255) throw new IllegalArgumentException("Ghi chú tối đa 255 ký tự.");
        return t;
    }

    /** Hóa đơn phải tồn tại và SĐT phải khớp; cùng một thông báo cho cả hai để không lộ mã hóa đơn nào có thật. */
    private HoaDonInfo xacThucKhach(String maHoaDon, String soDienThoai) {
        String ma = maHoaDon == null ? "" : maHoaDon.trim();
        String sdt = digits(soDienThoai);
        if (ma.isEmpty() || sdt.isEmpty()) throw new IllegalArgumentException("Nhập mã hóa đơn và số điện thoại.");
        HoaDonInfo hd = hoaDonReader.findHoaDonByMa(ma)
                .orElseThrow(() -> new IllegalArgumentException(KHONG_TIM_THAY));
        if (!sdt.equals(digits(hd.soDienThoai()))) throw new IllegalArgumentException(KHONG_TIM_THAY);
        return hd;
    }

    PhieuTraHangDto toDto(PhieuTraHang p, HoaDonInfo hd) {
        PhieuTraHangDto d = new PhieuTraHangDto();
        d.setId(p.getId());
        d.setMa(p.getMaPhieuTra());
        d.setIdHoaDon(p.getIdHoaDon());
        if (hd != null) {
            d.setMaHoaDon(hd.ma());
            d.setTenKhach(hd.tenKhach());
            d.setSoDienThoai(hd.soDienThoai());
        }
        d.setTrangThai(p.getTrangThai());
        d.setTrangThaiText(TRANG_THAI.get(p.getTrangThai()));
        d.setNgayYeuCau(ds(p.getNgayYeuCau()));
        d.setDatDieuKien(p.getDatDieuKien());
        d.setTrongHan(p.getTrongHan());
        d.setGhiChuKiemTra(p.getGhiChuKiemTra());
        d.setIdNvKiemTra(p.getIdNvKiemTra());
        d.setNgayKiemTra(ds(p.getNgayKiemTra()));
        d.setKetQuaDuyet(p.getKetQuaDuyet());
        d.setGhiChuDuyet(p.getGhiChuDuyet());
        d.setIdNvDuyet(p.getIdNvDuyet());
        d.setNgayDuyet(ds(p.getNgayDuyet()));
        d.setHinhThucXuLy(p.getHinhThucXuLy());
        d.setHinhThucXuLyText(p.getHinhThucXuLy() == null ? null : HINH_THUC.get(p.getHinhThucXuLy()));
        d.setSoTienHoan(p.getSoTienHoan());
        d.setNgayXuLy(ds(p.getNgayXuLy()));
        d.setNgayNhanHangTra(ds(p.getNgayNhanHangTra()));
        for (com.vn.test.bshoes.entity.BangChungTraHang b : p.getBangChung()) {
            (b.getLoai() == TraHangRules.LOAI_VIDEO ? d.getVideo() : d.getAnh()).add(b.getDuongDan());
        }
        for (PhieuTraHangChiTiet ct : p.getChiTiet()) {
            PhieuTraHangDto.Dong x = new PhieuTraHangDto.Dong();
            x.setId(ct.getId());
            x.setIdHoaDonChiTiet(ct.getIdHoaDonChiTiet());
            x.setIdSanPhamChiTiet(ct.getIdSanPhamChiTiet());
            x.setSku(ct.getSku());
            x.setTenSanPham(ct.getTenSanPham());
            x.setDonGia(ct.getDonGia());
            x.setSoLuong(ct.getSoLuong());
            x.setSoTienHoan(ct.getSoTienHoan());
            x.setLyDo(ct.getLyDo());
            x.setGhiChu(ct.getGhiChu());
            d.getDong().add(x);
        }
        return d;
    }

    static String digits(String s) {
        return s == null ? "" : s.replaceAll("\\D", "");
    }

    private static String ds(LocalDateTime t) {
        return t != null ? t.toString() : null;
    }

    private static String cat(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
