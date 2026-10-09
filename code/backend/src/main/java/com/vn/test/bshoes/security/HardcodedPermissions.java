package com.vn.test.bshoes.security;

import java.util.List;

public class HardcodedPermissions {
    public static String getPermissionsCsv(String maVaiTro) {
        if ("ADMIN".equals(maVaiTro)) return "*";
        if ("MANAGER".equals(maVaiTro)) return "san-pham,hoa-don,nhan-vien,khach-hang,voucher,tra-hang,thu-chi,ca-lam,cai-dat,dashboard";
        if ("STAFF".equals(maVaiTro)) return "ban-hang,hoa-don,tra-hang";
        return "";
    }
    
    public static List<String> getPermissionsList(String maVaiTro) {
        if ("ADMIN".equals(maVaiTro)) return List.of("*");
        if ("MANAGER".equals(maVaiTro)) return List.of("san-pham","hoa-don","nhan-vien","khach-hang","voucher","tra-hang","thu-chi","ca-lam","cai-dat","dashboard");
        if ("STAFF".equals(maVaiTro)) return List.of("ban-hang","hoa-don","tra-hang");
        return List.of();
    }
}
