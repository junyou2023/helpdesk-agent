package com.helpdesk.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.concurrent.atomic.AtomicReference;

@Service
public class ChatService {

    private static final String MODEL_NAME = "qwen-plus";

    private final ChatClient chatClient;
    private final LlmCallLogService llmCallLogService;

    public ChatService(ChatClient chatClient, LlmCallLogService llmCallLogService) {
        this.chatClient = chatClient;
        this.llmCallLogService = llmCallLogService;
    }

    /**
     * 流式对话:返回增量 token 流;结束后异步落审计日志。
     * 用 .stream().chatResponse() 而非 .content(),是为了截获最后一帧的 usage 元数据
     * ——支撑面试题「你每月 token 消耗/花费是多少」的量化回答。
     */
    public Flux<String> streamChat(String conversationId, String userMessage) {
        long startMillis = System.currentTimeMillis();
        AtomicReference<Usage> usageRef = new AtomicReference<>();

        return chatClient.prompt()
                .user(userMessage)
                // 会话 ID 传给记忆 Advisor:同一 ID 共享上下文,不同 ID 天然隔离
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .stream()
                .chatResponse()
                .doOnNext(response -> captureUsage(response, usageRef))
                .mapNotNull(this::extractDelta)
                .filter(delta -> !delta.isEmpty())
                .doOnComplete(() -> llmCallLogService.saveAsync(
                        conversationId,
                        MODEL_NAME,
                        usageRef.get(),
                        System.currentTimeMillis() - startMillis));
    }

    /** 流式最后一帧才携带 usage(需 stream-usage=true),遇到非空就记下来 */
    private void captureUsage(ChatResponse response, AtomicReference<Usage> usageRef) {
        if (response.getMetadata() == null) {
            return;
        }
        Usage usage = response.getMetadata().getUsage();
        if (usage != null && usage.getTotalTokens() != null && usage.getTotalTokens() > 0) {
            usageRef.set(usage);
        }
    }

    /** 从流式分片里抽出增量文本;usage 帧没有文本,返回 null 被过滤 */
    private String extractDelta(ChatResponse response) {
        if (response.getResult() == null || response.getResult().getOutput() == null) {
            return null;
        }
        return response.getResult().getOutput().getText();
    }
}
