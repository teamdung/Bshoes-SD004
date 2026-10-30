package com.vn.test.bshoes.service;

import com.vn.test.bshoes.dto.DiaChiDto;
import com.vn.test.bshoes.entity.DiaChi;
import com.vn.test.bshoes.entity.KhachHang;
import com.vn.test.bshoes.repository.DiaChiRepository;
import com.vn.test.bshoes.repository.KhachHangRepository;
import com.vn.test.bshoes.service.impl.DiaChiServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * UC-TK-04 + UC-AD-14: sổ địa chỉ dùng một "CSDL" giả trong bộ nhớ để kiểm tra luật
 * mặc định và quyền sở hữu thật sự, không chỉ việc gọi repository.
 */
class DiaChiServiceImplTest {

    private final List<DiaChi> db = new ArrayList<>();
    private DiaChiServiceImpl service;
    private int nextId = 1;

    private final KhachHang an = kh(1);
    private final KhachHang binh = kh(2);

    private static KhachHang kh(int id) {
        KhachHang k = new KhachHang();
        k.setId(id);
        k.setMaKhachHang("KH" + id);
        k.setTrangThaiXoa(false);
        return k;
    }

    @BeforeEach
    void setUp() {
        DiaChiRepository repo = mock(DiaChiRepository.class);
        KhachHangRepository khRepo = mock(KhachHangRepository.class);
        // Danh mục hành chính thật (resources/dvhc): Hà Nội = 1, Phường Cầu Giấy = 166, Phường Bến Thành (HCM) = 26743.
        service = new DiaChiServiceImpl(repo, khRepo, new DonViHanhChinhService());

        when(khRepo.findById(1)).thenReturn(Optional.of(an));
        when(khRepo.findById(2)).thenReturn(Optional.of(binh));
        when(khRepo.findById(99)).thenReturn(Optional.empty());
        when(repo.save(any(DiaChi.class))).thenAnswer(inv -> {
            DiaChi d = inv.getArgument(0);
            if (d.getId() == null) { d.setId(nextId++); db.add(d); }
            return d;
        });
        when(repo.findById(anyInt())).thenAnswer(inv -> {
            int id = inv.getArgument(0);
            return db.stream().filter(d -> d.getId() == id).findFirst();
        });
        when(repo.findByKhachHang(anyInt())).thenAnswer(inv -> {
            int idKh = inv.getArgument(0);
            return db.stream()
                    .filter(d -> d.getIdKhachHang().getId() == idKh && !Boolean.TRUE.equals(d.getTrangThaiXoa()))
                    .sorted(Comparator.comparing((DiaChi d) -> !d.getDiaChiMacDinh()).thenComparing(DiaChi::getId))
                    .toList();
        });
    }

    private DiaChiDto addr(String duong, Boolean macDinh) {
        DiaChiDto d = new DiaChiDto();
        d.setDiaChiThem(duong);
        d.setMaTinh(1);
        d.setMaPhuong(166);
        d.setDiaChiMacDinh(macDinh);
        return d;
    }

    private long soMacDinh(int idKhach) {
        return service.findByKhachHang(idKhach).stream().filter(DiaChiDto::getDiaChiMacDinh).count();
    }

    @Test
    @DisplayName("Địa chỉ đầu tiên tự thành mặc định; thêm địa chỉ mặc định mới thì bỏ cờ ở địa chỉ cũ")
    void macDinhDuyNhat() {
        DiaChiDto a = service.createOfKhach(1, addr("12 Trần Thái Tông", null));
        assertThat(a.getDiaChiMacDinh()).isTrue();
        assertThat(a.getNgayTao()).isNotNull();
        assertThat(a.getNguoiTao()).isEqualTo("KH1");

        DiaChiDto b = service.createOfKhach(1, addr("25 Lê Đức Thọ", false));
        assertThat(b.getDiaChiMacDinh()).isFalse();

        DiaChiDto c = service.createOfKhach(1, addr("1 Xuân Thủy", true));
        assertThat(c.getDiaChiMacDinh()).isTrue();
        assertThat(soMacDinh(1)).isEqualTo(1);
        assertThat(service.findByKhachHang(1).get(0).getId()).isEqualTo(c.getId());
    }

    @Test
    @DisplayName("Đặt mặc định: chỉ một địa chỉ mang cờ")
    void datMacDinh() {
        service.createOfKhach(1, addr("A", null));
        DiaChiDto b = service.createOfKhach(1, addr("B", null));

        service.datMacDinh(1, b.getId());

        assertThat(soMacDinh(1)).isEqualTo(1);
        assertThat(service.findById(b.getId()).getDiaChiMacDinh()).isTrue();
    }

    @Test
    @DisplayName("Xóa địa chỉ mặc định: địa chỉ còn lại lên làm mặc định, địa chỉ đã xóa không còn hiện")
    void xoaMacDinh() {
        DiaChiDto a = service.createOfKhach(1, addr("A", null));
        DiaChiDto b = service.createOfKhach(1, addr("B", null));

        service.deleteOfKhach(1, a.getId());

        List<DiaChiDto> con = service.findByKhachHang(1);
        assertThat(con).extracting(DiaChiDto::getId).containsExactly(b.getId());
        assertThat(con.get(0).getDiaChiMacDinh()).isTrue();
        assertThat(service.findById(a.getId())).isNull();
    }

    @Test
    @DisplayName("Khách không sửa / xóa / đặt mặc định được địa chỉ của khách khác")
    void khongDungDiaChiNguoiKhac() {
        DiaChiDto cuaBinh = service.createOfKhach(2, addr("Nhà Bình", null));
        int id = cuaBinh.getId();

        assertThatThrownBy(() -> service.updateOfKhach(1, id, addr("Đổi", null))).hasMessage("Địa chỉ không tồn tại.");
        assertThatThrownBy(() -> service.deleteOfKhach(1, id)).hasMessage("Địa chỉ không tồn tại.");
        assertThatThrownBy(() -> service.datMacDinh(1, id)).hasMessage("Địa chỉ không tồn tại.");

        assertThat(service.findByKhachHang(2)).extracting(DiaChiDto::getDiaChiThem).containsExactly("Nhà Bình");
        assertThat(service.findByKhachHang(1)).isEmpty();
    }

    @Test
    @DisplayName("Body gửi idKhachHang của người khác cũng không đổi được chủ sở hữu")
    void khongDoiChuSoHuuQuaBody() {
        DiaChiDto d = addr("X", null);
        d.setIdKhachHang(2);
        DiaChiDto kq = service.createOfKhach(1, d);
        assertThat(kq.getIdKhachHang()).isEqualTo(1);
    }

    @Test
    @DisplayName("Thiếu số nhà / tỉnh / phường -> lỗi, không lưu")
    void thieuThongTin() {
        DiaChiDto d = addr(" ", null);
        assertThatThrownBy(() -> service.createOfKhach(1, d)).hasMessage("Nhập số nhà, tên đường");
        DiaChiDto e = addr("A", null);
        e.setMaTinh(null);
        assertThatThrownBy(() -> service.createOfKhach(1, e)).hasMessage("Chọn tỉnh / thành phố");
        DiaChiDto f = addr("A", null);
        f.setMaPhuong(null);
        assertThatThrownBy(() -> service.createOfKhach(1, f)).hasMessage("Chọn phường / xã");
        assertThat(db).isEmpty();
    }

    @Test
    @DisplayName("UC-AD-40: mã không có trong danh mục, hoặc phường không thuộc tỉnh -> lỗi")
    void maKhongHopLe() {
        DiaChiDto a = addr("A", null);
        a.setMaTinh(9999);
        assertThatThrownBy(() -> service.createOfKhach(1, a)).hasMessage("Tỉnh / thành phố không có trong danh mục");
        DiaChiDto b = addr("A", null);
        b.setMaPhuong(26743);   // Phường Bến Thành thuộc TP HCM, không thuộc Hà Nội
        assertThatThrownBy(() -> service.createOfKhach(1, b)).hasMessage("Phường / xã không thuộc Thành phố Hà Nội");
        assertThat(db).isEmpty();
    }

    @Test
    @DisplayName("UC-AD-40: tên tỉnh / phường lấy theo mã từ danh mục, không tin tên client gửi")
    void tenTheoDanhMuc() {
        DiaChiDto d = addr("12 Trần Thái Tông", null);
        d.setThanhPho("Tỉnh giả");
        d.setPhuong("Phường giả");
        DiaChiDto kq = service.createOfKhach(1, d);
        assertThat(kq.getThanhPho()).isEqualTo("Thành phố Hà Nội");
        assertThat(kq.getPhuong()).isEqualTo("Phường Cầu Giấy");
        assertThat(kq.getMaTinh()).isEqualTo(1);
        assertThat(kq.getMaPhuong()).isEqualTo(166);
    }

    @Test
    @DisplayName("UC-AD-40: địa chỉ cũ nhập tay (chưa có mã) vẫn đọc được; sửa thì phải chọn tỉnh / phường")
    void diaChiCu() {
        DiaChi cu = new DiaChi();
        cu.setId(nextId++);
        cu.setIdKhachHang(an);
        cu.setDiaChiMacDinh(true);
        cu.setThanhPho("Hà Nội");
        cu.setPhuong("Dịch Vọng");
        cu.setDiaChiThem("5 Xuân Thủy");
        cu.setTrangThaiXoa(false);
        db.add(cu);

        DiaChiDto doc = service.findByKhachHang(1).get(0);
        assertThat(doc.getThanhPho()).isEqualTo("Hà Nội");
        assertThat(doc.getMaTinh()).isNull();

        DiaChiDto chiDoiDuong = new DiaChiDto();
        chiDoiDuong.setDiaChiThem("7 Xuân Thủy");
        assertThatThrownBy(() -> service.updateOfKhach(1, cu.getId(), chiDoiDuong)).hasMessage("Chọn tỉnh / thành phố");

        DiaChiDto chonLai = addr("7 Xuân Thủy", null);
        DiaChiDto kq = service.updateOfKhach(1, cu.getId(), chonLai);
        assertThat(kq.getPhuong()).isEqualTo("Phường Cầu Giấy");
    }

    @Test
    @DisplayName("Nhân viên (M-11) thêm địa chỉ cho khách: ghi người tạo là mã NV")
    void nhanVienThem() {
        DiaChiDto d = addr("A", null);
        d.setIdKhachHang(2);
        DiaChiDto kq = service.create(d, "NV1");
        assertThat(kq.getNguoiTao()).isEqualTo("NV1");
        assertThat(kq.getDiaChiMacDinh()).isTrue();

        DiaChiDto khongCoKhach = addr("A", null);
        khongCoKhach.setIdKhachHang(99);
        assertThatThrownBy(() -> service.create(khongCoKhach, "NV1")).hasMessage("Khách hàng không tồn tại.");
    }
}
