package com.vn.test.bshoes.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** UC-AD-69: mã bảo vệ của QR thanh toán mô phỏng. */
class QrGiaLapTest {

    @Test
    @DisplayName("Mã bảo vệ cố định theo id + khóa, khác id thì khác mã, sai mã bị từ chối")
    void maBaoVe() {
        QrGiaLap a = new QrGiaLap(true, "", "khoa-thu");
        assertThat(a.maBaoVe(7)).hasSize(16).isEqualTo(new QrGiaLap(true, "", "khoa-thu").maBaoVe(7));
        assertThat(a.maBaoVe(7)).isNotEqualTo(a.maBaoVe(8));
        assertThat(a.dungMa(7, a.maBaoVe(7))).isTrue();
        assertThat(a.dungMa(8, a.maBaoVe(7))).isFalse();
        assertThat(a.dungMa(7, null)).isFalse();
        assertThat(a.duongDan(7)).isEqualTo("/thanh-toan-gia-lap/7?k=" + a.maBaoVe(7));
        // khóa khác (vd. máy khác) thì mã khác
        assertThat(new QrGiaLap(true, "", "khoa-khac").maBaoVe(7)).isNotEqualTo(a.maBaoVe(7));
    }

    @Test
    @DisplayName("IP LAN: cấu hình ghi đè được; bật / tắt theo cấu hình")
    void ipVaBat() {
        assertThat(new QrGiaLap(true, "192.168.1.20", "").ipLan()).isEqualTo("192.168.1.20");
        assertThat(new QrGiaLap(false, "", "").bat()).isFalse();
    }
}
