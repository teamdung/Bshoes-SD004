package com.vn.test.bshoes.service.impl;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.Session;
import org.springframework.stereotype.Component;

import java.sql.CallableStatement;
import java.sql.Types;

/**
 * Báo cho trigger TR_spct_bien_dong_ton biết lần đổi tồn sắp tới là gì (UC-AD-58), qua
 * SESSION_CONTEXT của kết nối SQL Server.
 *
 * Cách dùng: gọi {@link #dat} TRƯỚC khi sửa entity — mọi câu query JPQL ở giữa đều làm
 * Hibernate tự flush, sửa trước thì UPDATE tồn có thể xuống CSDL khi chưa có ngữ cảnh và bị
 * ghi nhầm là bán / hoàn. Xong thì {@link #xoa()} (flush rồi xóa); lỗi giữa chừng thì
 * {@link #huy()} (chỉ xóa). Phải nằm trong @Transactional để cùng kết nối với các UPDATE,
 * và luôn được xóa vì kết nối trả về pool rồi dùng lại cho yêu cầu khác.
 *
 * Gọi thẳng JDBC (Session.doWork) chứ không qua native query: native query cũng làm
 * Hibernate flush trước khi chạy.
 */
@Component
public class NguCanhTonKho {

    private static final String[] KHOA = {"bshoes_loai", "bshoes_tham_chieu", "bshoes_nguoi"};

    @PersistenceContext
    private EntityManager em;

    /** loai: NHAP | DIEU_CHINH. thamChieu: mã phiếu / mã biến thể. nguoi: tên nhân viên. */
    public void dat(String loai, String thamChieu, String nguoi) {
        ghi(new String[]{loai, catNgan(thamChieu, 50), catNgan(nguoi, 100)});
    }

    /** Đẩy các UPDATE đang chờ xuống CSDL (trigger còn thấy ngữ cảnh) rồi xóa ngữ cảnh. */
    public void xoa() {
        em.flush();
        huy();
    }

    /** Xóa ngữ cảnh, không flush — dùng khi đang xử lý lỗi. */
    public void huy() {
        ghi(new String[]{null, null, null});
    }

    private void ghi(String[] giaTri) {
        em.unwrap(Session.class).doWork(conn -> {
            try (CallableStatement cs = conn.prepareCall("{call sys.sp_set_session_context(?, ?)}")) {
                for (int i = 0; i < KHOA.length; i++) {
                    cs.setNString(1, KHOA[i]);
                    if (giaTri[i] == null) cs.setNull(2, Types.NVARCHAR);
                    else cs.setNString(2, giaTri[i]);
                    cs.execute();
                }
            }
        });
    }

    private static String catNgan(String s, int max) {
        if (s == null) return null;
        String t = s.trim();
        return t.length() > max ? t.substring(0, max) : t;
    }
}
