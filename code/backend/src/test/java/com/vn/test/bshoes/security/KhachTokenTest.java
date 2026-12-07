package com.vn.test.bshoes.security;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/** UC-TK-02: token khách tách khỏi token nhân viên. */
class KhachTokenTest {

    private SessionRegistry sessions;
    private ApiAuthFilter filter;

    @BeforeEach
    void setUp() {
        sessions = new SessionRegistry();
        filter = new ApiAuthFilter(sessions);
    }

    private int goi(String method, String path, String token) throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest(method, path);
        if (token != null) req.addHeader(ApiAuthFilter.TOKEN_HEADER, token);
        MockHttpServletResponse res = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        filter.doFilter(req, res, chain);
        return res.getStatus();
    }

    @Test
    void tokenKhachKhongGoiDuocApiQuanTri() throws Exception {
        String t = sessions.createKhach(1, "KH1", "An");
        assertThat(goi("GET", "/api/khach-hang", t)).isEqualTo(401);
        assertThat(goi("GET", "/api/nhan-vien", t)).isEqualTo(401);
        assertThat(goi("GET", "/api/dia-chi/by-khach-hang/2", t)).isEqualTo(401);
        assertThat(goi("GET", "/api/thong-ke/hom-nay", t)).isEqualTo(401);
    }

    @Test
    void tokenKhachKhongPhaiPhienNhanVienVaNguocLai() {
        String khach = sessions.createKhach(1, "KH1", "An");
        String nv = sessions.create(1, "NV1", "Admin", "Quản trị viên", "*");
        assertThat(sessions.get(khach)).isNull();
        assertThat(sessions.getKhach(nv)).isNull();
        assertThat(sessions.getKhach(khach)).isNotNull();
    }

    @Test
    void dangXuatXoaPhienKhach() {
        String t = sessions.createKhach(1, "KH1", "An");
        sessions.removeKhach(t);
        assertThat(sessions.getKhach(t)).isNull();
    }

    @Test
    void tokenNhanVienVanVaoDuocManDuocCap() throws Exception {
        String nv = sessions.create(3, "NV3", "Mai", "Nhân viên", HardcodedPermissions.getPermissionsCsv("STAFF"));
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/tra-hang");
        req.addHeader(ApiAuthFilter.TOKEN_HEADER, nv);
        MockHttpServletResponse res = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        filter.doFilter(req, res, chain);
        verify(chain).doFilter(any(), any());
        assertThat(res.getStatus()).isEqualTo(200);

        MockHttpServletRequest req2 = new MockHttpServletRequest("GET", "/api/nhan-vien");
        req2.addHeader(ApiAuthFilter.TOKEN_HEADER, nv);
        FilterChain chain2 = mock(FilterChain.class);
        MockHttpServletResponse res2 = new MockHttpServletResponse();
        filter.doFilter(req2, res2, chain2);
        verify(chain2, never()).doFilter(any(), any());
        assertThat(res2.getStatus()).isEqualTo(403);
    }
}
