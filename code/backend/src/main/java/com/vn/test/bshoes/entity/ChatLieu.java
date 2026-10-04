package com.vn.test.bshoes.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.Nationalized;

import java.util.LinkedHashSet;
import java.util.Set;

@Getter
@Setter
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "chat_lieu", schema = "dbo")
public class ChatLieu {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_chat_lieu", nullable = false)
    private Integer id;

    @Column(name = "ma_chat_lieu", length = 20)
    private String maChatLieu;

    @Nationalized
    @Column(name = "ten_chat_lieu", length = 100)
    private String tenChatLieu;

    @Column(name = "trang_thai")
    private Boolean trangThai;

    @ColumnDefault("0")
    @Column(name = "trang_thai_xoa")
    private Boolean trangThaiXoa;

    @OneToMany(mappedBy = "idChatLieu")
    private Set<com.vn.test.bshoes.entity.SanPham> sanPhams = new LinkedHashSet<>();

}