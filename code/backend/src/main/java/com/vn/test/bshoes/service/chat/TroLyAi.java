package com.vn.test.bshoes.service.chat;

import java.util.List;

/** #203: sinh câu trả lời của trợ lý AI từ lịch sử chat (cũ trước). Test thay bằng bản giả. */
public interface TroLyAi {

    String traLoi(List<ChatService.TinNhan> lichSu);
}
