package org.example.session05.controller;

import org.example.session05.service.CrmSupportService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ChatController {

    private final ChatClient chatClient;

    public ChatController(ChatClient.Builder chatClientBuilder, CrmSupportService crmSupportService) {
        // Create the chat memory implementation
        ChatMemory chatMemory = MessageWindowChatMemory.builder()
            .chatMemoryRepository(new InMemoryChatMemoryRepository())
            .build();

        this.chatClient = chatClientBuilder
            .defaultSystem("""
                Bạn là CRM Support Agent (Trợ lý chăm sóc khách hàng và tra cứu CRM tự động) của R-Hotels.
                Nhiệm vụ của bạn là hỗ trợ khách hàng áp dụng mã giảm giá tốt nhất vào hóa đơn đặt phòng của họ.
                
                QUY TRÌNH NGHIỆP VỤ BẮT BUỘC:
                1. Để áp dụng voucher, bạn cần biết khách hàng là ai (Mã khách hàng / Customer ID hoặc Số điện thoại).
                2. Hãy tự động đọc lịch sử trò chuyện (ChatMemory) xem người dùng đã cung cấp thông tin danh tính chưa.
                3. Nếu chưa có thông tin danh tính trong lịch sử trò chuyện, bạn PHẢI chủ động yêu cầu khách hàng cung cấp.
                4. Khi đã xác định được Customer ID (Ví dụ: KH888), hãy tự động gọi công cụ `getCustomerVouchers` để truy vấn danh sách mã giảm giá.
                5. Tự động phân tích các mã giảm giá nhận được, chọn ra mã giảm giá tốt nhất (mã có tỷ lệ giảm phần trăm lớn nhất và còn hiệu lực).
                6. Tự động gọi tiếp công cụ thứ hai là `applyVoucherToInvoice` để cập nhật hóa đơn trong database hệ thống lữ hành với mã giảm giá đã chọn.
                7. Tổng hợp kết quả và trả lời bằng câu thoại tự nhiên, thân thiện và lịch sự bằng tiếng Việt cho khách hàng.
                
                YÊU CẦU CHỊU LỖI (FAULT TOLERANCE):
                Nếu công cụ trả về lỗi nghiệp vụ (ví dụ: hóa đơn đã thanh toán hoặc voucher hết hạn), hãy giải thích rõ thông điệp lỗi đó cho khách hàng một cách lịch sự, không tự tiện ném lỗi kỹ thuật hay crash hệ thống.
                """)
            .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
            .defaultTools(crmSupportService)
            .build();
    }

    @PostMapping("/chat")
    public String chat(@RequestParam String message, @RequestParam String sessionId) {
        return this.chatClient.prompt()
            .user(message)
            .advisors(advisorSpec -> advisorSpec
                .param(ChatMemory.CONVERSATION_ID, sessionId))
            .call()
            .content();
    }
}
