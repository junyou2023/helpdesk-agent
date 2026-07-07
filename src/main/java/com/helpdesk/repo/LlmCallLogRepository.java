package com.helpdesk.repo;

import com.helpdesk.domain.LlmCallLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface LlmCallLogRepository extends JpaRepository<LlmCallLog, Long> {

    /** 按会话 + 时间查审计记录:命中联合索引 idx_conv_created(最左前缀) */
    List<LlmCallLog> findByConversationIdAndCreatedAtAfter(String conversationId, LocalDateTime after);
}
