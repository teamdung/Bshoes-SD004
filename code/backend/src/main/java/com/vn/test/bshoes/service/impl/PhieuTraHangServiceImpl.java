package com.vn.test.bshoes.service.impl;

import com.vn.test.bshoes.dto.HoaDonTraHangDto;
import com.vn.test.bshoes.dto.PhieuTraHangDto;
import com.vn.test.bshoes.dto.TaoPhieuTraRequest;
import com.vn.test.bshoes.entity.PhieuTraHang;
import com.vn.test.bshoes.entity.PhieuTraHangChiTiet;
import com.vn.test.bshoes.repository.PhieuTraHangRepository;
import com.vn.test.bshoes.repository.TraHangHoaDonReader;
import com.vn.test.bshoes.repository.TraHangHoaDonReader.DongHoaDon;
import com.vn.test.bshoes.repository.TraHangHoaDonReader.HoaDonInfo;
import com.vn.test.bshoes.service.PhieuTraHangService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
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

    public PhieuTraHangServiceImpl(PhieuTraHangRepository phieuRepository, TraHangHoaDonReader hoaDonReader) {
        this.phieuRepository = phieuRepository;
        this.hoaDonReader = hoaDonReader;
    }

    // ---------- UC-DT-01 ----------

    @Override
    @Transactional(readOnly = true)
    public HoaDonTraHangDto traCuuHoaDon(String maHoaDon, String soDienThoai) {
        HoaDonInfo hd = xacThucKhach(maHoaDon, soDienThoai);
        HoaDonTraHangDto d = new HoaDonTraHangDto();
        d.setId(hd.id());
        d.setMa(hd.ma());
        d.setTenKhach(hd.tenKhach());
        d.setNgayMua(ds(hd.ngayTao()));
        d.setDuocYeuCau(hd.trangThai() == HOA_DON_HOAN_THANH);
        if (!d.isDuocYeuCau()) {
            d.setLyDoKhongDuoc("Chỉ gửi yêu cầu đổi trả / bảo hành cho đơn đã hoàn thành.");
        }
        for (DongHoaDon l : hoaDonReader.findDong(hd.id())) {
            HoaDonTraHangDto.Dong x = new HoaDonTraHangDto.Dong();
            x.setIdHoaDonChiTiet(l.idHoaDonChiTiet());
            x.setSku(l.sku());
            x.setTenSanPham(l.tenSanPham());
            x.setDonGia(l.donGia());
            x.setSoLuong(l.soLuong());
            x.setConLai(l.conLai());
            x.setThoiHanBaoHanhThang(l.thoiHanBaoHanhThang());
            if (hd.ngayTao() != null) {
                x.setHanBaoHanh(ds(hd.ngayTao().plusMonths(l.thoiHanBaoHanhThang())));
                x.setHanTraHang(ds(hd.ngayTao().plusDays(HAN_TRA_HANG_NGAY)));
            }
            d.getDong().add(x);
        }
        return d;
    }

    @Override
    @Transactional
    public PhieuTraHangDto taoPhieu(TaoPhieuTraRequest req, String nguoiTao) {
        if (req == null) throw new IllegalArgumentException("Thiếu dữ liệu yêu cầu.");
        Integer loai = req.getLoaiPhieu();
        if (loai == null || !LOAI_PHIEU.containsKey(loai)) {
            throw new IllegalArgumentException("Loại yêu cầu phải là Trả hàng hoặc Bảo hành.");
        }
        if (req.getDong() == null || req.getDong().isEmpty()) {
            throw new IllegalArgumentException("Chọn ít nhất một sản phẩm cần trả / bảo hành.");
        }
        HoaDonInfo hd = xacThucKhach(req.getMaHoaDon(), req.getSoDienThoai());
        if (hd.trangThai() != HOA_DON_HOAN_THANH) {
            throw new IllegalStateException("Chỉ gửi yêu cầu đổi trả / bảo hành cho đơn đã hoàn thành.");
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
        p.setLoaiPhieu(loai);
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

        p = phieuRepository.save(p);
        p.setMaPhieuTra(maPhieu(loai, p.getId()));
        // flush ngay: các truy vấn SQL thuần (số lượng còn lại) trong cùng giao dịch phải thấy phiếu này
        return toDto(phieuRepository.saveAndFlush(p), hd);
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

    // ---------- helpers ----------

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
        d.setLoaiPhieu(p.getLoaiPhieu());
        d.setLoaiPhieuText(LOAI_PHIEU.get(p.getLoaiPhieu()));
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
