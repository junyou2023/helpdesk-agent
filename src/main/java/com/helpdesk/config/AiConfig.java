package com.helpdesk.config;

import com.helpdesk.memory.RedisChatMemoryRepository;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {

    private static final String SYSTEM_PROMPT = """
            你是 HelpDesk 智能客服助手,服务于企业 IT 支持场景。
            规则:
            1. 用简体中文、专业且友好地回答。
            2. 只回答与产品使用、故障排查、工单相关的问题;无关请求礼貌拒绝。
            3. 不确定的信息不要编造,明确告知用户可以为其创建人工工单。
            """;

    /** 滑动窗口记忆:最多保留 20 条消息(控 token 成本),底层由 Redis 持久化 */
    @Bean
    public ChatMemory chatMemory(RedisChatMemoryRepository repository) {
        return MessageWindowChatMemory.builder()
                .chatMemoryRepository(repository)
                .maxMessages(20)
                .build();
    }

    /**
     * 全局唯一 ChatClient:System 人设 + 记忆 Advisor + 请求日志 Advisor。
     * Advisor 链本质是 AOP 责任链;Phase 2 在此追加 defaultTools,Phase 3 追加 Guardrail。
     */
    @Bean
    public ChatClient chatClient(ChatClient.Builder builder, ChatMemory chatMemory) {
        return builder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build(),
                        new SimpleLoggerAdvisor())
                .build();
    }
}
