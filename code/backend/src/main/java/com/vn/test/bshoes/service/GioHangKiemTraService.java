package com.vn.test.bshoes.service;

import com.vn.test.bshoes.entity.SanPhamChiTiet;
import com.vn.test.bshoes.entity.TrangThaiBienThe;
import com.vn.test.bshoes.repository.SanPhamChiTietRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Kiểm tra lại giỏ hàng trước khi đặt (UC-AD-43): giỏ nằm ở trình duyệt nên tồn / giá trong giỏ
 * là ảnh chụp lúc thêm. Mỗi dòng trả tồn, giá hiện tại (kể cả giá chương trình giảm giá) và
 * mua được hay không, để giỏ đánh dấu "Hết hàng", tự giảm số lượng vượt tồn, báo giá đổi.
 */
@Service
public class GioHangKiemTraService {

    public static final String HET_HANG = "HET_HANG";
    public static final String NGUNG_BAN = "NGUNG_BAN";
    public static final String DAT_TRUOC = "DAT_TRUOC";
    public static final String VUOT_TON = "VUOT_TON";
    static final int TOI_DA_DONG = 100;

    public record Dong(Integer idSanPhamChiTiet, Integer soLuong) {
    }

    public record KetQua(Integer id, Integer idSanPham, String maSanPham, String ten, String mau, String size,
                         Integer ton, Integer trangThai, BigDecimal gia, BigDecimal giaBan,
                         boolean muaDuoc, String lyDo, boolean datTruocDuoc) {
    }

    private final SanPhamChiTietRepository repo;
    private final GiaBanService giaBan;

    public GioHangKiemTraService(SanPhamChiTietRepository repo, GiaBanService giaBan) {
        this.repo = repo;
        this.giaBan = giaBan;
    }

    @Transactional(readOnly = true)
    public List<KetQua> kiemTra(List<Dong> dong) {
        if (dong == null || dong.isEmpty()) return List.of();
        if (dong.size() > TOI_DA_DONG) throw new IllegalArgumentException("Giỏ hàng tối đa " + TOI_DA_DONG + " dòng");
        List<Integer> ids = dong.stream().map(Dong::idSanPhamChiTiet).filter(Objects::nonNull).distinct().toList();
        Map<Integer, SanPhamChiTiet> theoId = repo.findAllById(ids).stream()
                .collect(Collectors.toMap(SanPhamChiTiet::getId, Function.identity()));
        Map<Integer, GiaBanService.GiaApDung> km = giaBan.giaKhuyenMai(ids);
        List<KetQua> kq = new ArrayList<>();
        for (Dong d : dong) {
            if (d.idSanPhamChiTiet() == null) continue;
            kq.add(danhGia(d, theoId.get(d.idSanPhamChiTiet()), km.get(d.idSanPhamChiTiet())));
        }
        return kq;
    }

    /** Đánh giá một dòng — tách riêng để test không cần CSDL. */
    static KetQua danhGia(Dong d, SanPhamChiTiet v, GiaBanService.GiaApDung km) {
        if (v == null) {
            return new KetQua(d.idSanPhamChiTiet(), null, null, null, null, null, 0, null, null, null, false, NGUNG_BAN, false);
        }
        int ton = v.getSoLuongTon() == null ? 0 : v.getSoLuongTon();
        Integer tt = v.getTrangThai();
        boolean an = Boolean.TRUE.equals(v.getTrangThaiXoa())
                || (v.getIdSanPham() != null && Boolean.TRUE.equals(v.getIdSanPham().getTrangThaiXoa()));
        int sl = d.soLuong() == null ? 1 : d.soLuong();
        String lyDo;
        boolean mua;
        boolean datTruoc = false;
        if (an || tt == null || tt == TrangThaiBienThe.NGUNG_BAN) {
            lyDo = NGUNG_BAN;
            mua = false;
        } else if (tt == TrangThaiBienThe.DAT_TRUOC) {
            lyDo = DAT_TRUOC;
            mua = false;
            datTruoc = true;
        } else if (ton <= 0 || tt == TrangThaiBienThe.HET_HANG) {
            lyDo = HET_HANG;
            mua = false;
            datTruoc = true;
        } else if (sl > ton) {
            lyDo = VUOT_TON;   // vẫn mua được, giỏ tự giảm về số tồn
            mua = true;
        } else {
            lyDo = null;
            mua = true;
        }
        BigDecimal gia = v.getDonGia();
        BigDecimal ban = km != null && km.giaSauGiam() != null && gia != null && km.giaSauGiam().compareTo(gia) < 0
                ? km.giaSauGiam() : gia;
        return new KetQua(v.getId(),
                v.getIdSanPham() != null ? v.getIdSanPham().getId() : null,
                v.getIdSanPham() != null ? v.getIdSanPham().getMaSanPham() : null,
                v.getIdSanPham() != null ? v.getIdSanPham().getTenSanPham() : null,
                v.getIdMauSac() != null ? v.getIdMauSac().getTenMauSac() : null,
                v.getIdKichCo() != null ? v.getIdKichCo().getTenKichCo() : null,
                ton, tt, gia, ban, mua, lyDo, datTruoc);
    }
}
