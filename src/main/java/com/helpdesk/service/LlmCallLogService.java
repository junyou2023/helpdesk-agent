package com.helpdesk.service;

import com.helpdesk.domain.LlmCallLog;
import com.helpdesk.repo.LlmCallLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class LlmCallLogService {

    private static final Logger log = LoggerFactory.getLogger(LlmCallLogService.class);

    private final LlmCallLogRepository repository;

    public LlmCallLogService(LlmCallLogRepository repository) {
        this.repository = repository;
    }

    /**
     * 异步落库:@Async 切到 logExecutor 线程池,绝不在 Reactor IO 线程上做 JDBC。
     * 面试点:@Async 基于 AOP 代理,同类内部调用会失效——所以本方法必须被跨 Bean 调用。
     */
    @Async("logExecutor")
    public void saveAsync(String conversationId, String model, Usage usage, long latencyMs) {
        try {
            LlmCallLog entity = new LlmCallLog();
            entity.setConversationId(conversationId);
            entity.setModel(model);
            if (usage != null) {
                entity.setPromptTokens(usage.getPromptTokens());
                entity.setCompletionTokens(usage.getCompletionTokens());
                entity.setTotalTokens(usage.getTotalTokens());
            }
            entity.setLatencyMs(latencyMs);
            entity.setCreatedAt(LocalDateTime.now());
            repository.save(entity);
        } catch (Exception e) {
            // 审计失败只记日志不影响主链路
            log.warn("LLM 调用日志落库失败, conversationId={}", conversationId, e);
        }
    }
}
