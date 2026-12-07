package com.vn.test.bshoes.service.chat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * #203: trợ lý AI trả lời trên luồng nền khi cuộc chat đang ở trạng thái AI. Mỗi cuộc chat chỉ một lượt trả lời
 * chạy cùng lúc; khách nhắn thêm trong lúc AI đang trả lời thì trả lời tiếp một lượt sau đó (đọc cả tin mới).
 * Trước khi ghi câu trả lời kiểm tra lại trạng thái: nhân viên đã nhận giữa chừng thì bỏ câu trả lời của AI.
 */
@Service
public class ChatAiService {

    private static final Logger log = LoggerFactory.getLogger(ChatAiService.class);
    static final int SO_TIN_LICH_SU = 20;

    private final ChatService chat;
    private final TroLyAi troLy;
    private final Set<Integer> dangChay = ConcurrentHashMap.newKeySet();
    private final Set<Integer> chayLai = ConcurrentHashMap.newKeySet();

    public ChatAiService(ChatService chat, TroLyAi troLy) {
        this.chat = chat;
        this.troLy = troLy;
    }

    public boolean dangTraLoi(int idCuoc) {
        return dangChay.contains(idCuoc);
    }

    @Async
    public void henTraLoi(int idCuoc) {
        xuLy(idCuoc);
    }

    /** Chạy đồng bộ (test gọi thẳng). */
    public void xuLy(int idCuoc) {
        if (!dangChay.add(idCuoc)) {
            chayLai.add(idCuoc);
            return;
        }
        try {
            do {
                chayLai.remove(idCuoc);
                motLuot(idCuoc);
            } while (chayLai.remove(idCuoc));
        } finally {
            dangChay.remove(idCuoc);
        }
        if (chayLai.remove(idCuoc)) xuLy(idCuoc);   // khách vừa nhắn đúng lúc lượt trước kết thúc
    }

    private void motLuot(int idCuoc) {
        if (!ChatService.AI.equals(chat.cuoc(idCuoc).trangThai())) return;
        List<ChatService.TinNhan> lich = chat.tinGanNhat(idCuoc, SO_TIN_LICH_SU);
        ChatService.TinNhan cuoi = lich.stream().filter(t -> !"HE_THONG".equals(t.nguoiGui())).reduce((a, b) -> b).orElse(null);
        if (cuoi == null || !"KHACH".equals(cuoi.nguoiGui())) return;   // không còn tin khách chờ trả lời
        String traLoi;
        try {
            traLoi = troLy.traLoi(lich);
        } catch (RuntimeException e) {
            log.warn("Trợ lý AI lỗi (cuộc chat {}): {}", idCuoc, e.toString());
            traLoi = ClaudeTroLyAi.CAU_LOI;
        }
        if (traLoi == null || traLoi.isBlank()) return;
        if (!ChatService.AI.equals(chat.cuoc(idCuoc).trangThai())) return;   // nhân viên vừa nhận
        if (traLoi.length() > ChatService.DO_DAI_TOI_DA * 2) traLoi = traLoi.substring(0, ChatService.DO_DAI_TOI_DA * 2);
        chat.ghiTin(idCuoc, "AI", null, traLoi);
    }
}
