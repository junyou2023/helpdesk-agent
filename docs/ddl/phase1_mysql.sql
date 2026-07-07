CREATE DATABASE IF NOT EXISTS helpdesk DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE helpdesk;

CREATE TABLE IF NOT EXISTS t_llm_call_log (
    id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    conversation_id   VARCHAR(64)  NOT NULL COMMENT '会话ID',
    model             VARCHAR(64)  NOT NULL COMMENT '模型名',
    prompt_tokens     INT          NULL COMMENT '输入token',
    completion_tokens INT          NULL COMMENT '输出token',
    total_tokens      INT          NULL COMMENT '总token',
    latency_ms        BIGINT       NULL COMMENT '端到端耗时(毫秒)',
    created_at        DATETIME     NOT NULL COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_conv_created (conversation_id, created_at)
) ENGINE = InnoDB COMMENT 'LLM调用审计日志';
