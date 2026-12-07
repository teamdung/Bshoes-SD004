package com.vn.test.bshoes.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** UC-AD-41: lý do khách hủy đơn. */
class HuyDonRulesTest {

    @Test
    @DisplayName("Lý do chọn sẵn; có ghi thêm thì nối vào sau")
    void hopLe() {
        assertThat(HuyDonRules.chuanHoa("Đặt nhầm size / màu", null)).isEqualTo("Đặt nhầm size / màu");
        assertThat(HuyDonRules.chuanHoa(" Tìm được giá tốt hơn ", "  rẻ hơn 200k ")).isEqualTo("Tìm được giá tốt hơn — rẻ hơn 200k");
        assertThat(HuyDonRules.chuanHoa("Khác", "Đặt trùng đơn")).isEqualTo("Khác: Đặt trùng đơn");
    }

    @Test
    @DisplayName("Lý do ngoài danh sách, \"Khác\" không ghi rõ, quá 200 ký tự đều bị từ chối")
    void tuChoi() {
        assertThatThrownBy(() -> HuyDonRules.chuanHoa(null, null)).hasMessageContaining("Chọn lý do");
        assertThatThrownBy(() -> HuyDonRules.chuanHoa("Tự bịa", null)).hasMessageContaining("Chọn lý do");
        assertThatThrownBy(() -> HuyDonRules.chuanHoa("Khác", "  ")).hasMessageContaining("Ghi rõ");
        assertThatThrownBy(() -> HuyDonRules.chuanHoa("Khác", "x".repeat(201))).hasMessageContaining("200");
    }

    @Test
    @DisplayName("Danh sách có \"Khác\" ở cuối")
    void danhSach() {
        assertThat(HuyDonRules.LY_DO).hasSizeGreaterThanOrEqualTo(4).last().isEqualTo("Khác");
    }
}
