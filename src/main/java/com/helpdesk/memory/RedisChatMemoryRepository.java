package com.helpdesk.memory;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 基于 Redis LIST 的多轮记忆持久化:
 * key = helpdesk:chat:memory:{conversationId},每个元素是一条消息的 JSON。
 * 官方 InMemory 实现重启即丢,故自研 Redis 版;7 天 TTL 防内存泄漏。
 */
@Repository
public class RedisChatMemoryRepository implements ChatMemoryRepository {

    private static final String KEY_PREFIX = "helpdesk:chat:memory:";
    private static final String IDS_KEY = "helpdesk:chat:memory:ids";
    private static final Duration TTL = Duration.ofDays(7);

    private final StringRedisTemplate redis;
    private final ObjectMapper mapper = new ObjectMapper();

    public RedisChatMemoryRepository(StringRedisTemplate redis) {
        this.redis = redis;
    }

    /** 仅存 type + text 的轻量 DTO,避免直接序列化框架对象导致版本升级不兼容 */
    record StoredMessage(String type, String text) {
    }

    @Override
    public List<String> findConversationIds() {
        Set<String> ids = redis.opsForSet().members(IDS_KEY);
        return ids == null ? List.of() : new ArrayList<>(ids);
    }

    @Override
    public List<Message> findByConversationId(String conversationId) {
        List<String> raw = redis.opsForList().range(KEY_PREFIX + conversationId, 0, -1);
        if (raw == null || raw.isEmpty()) {
            return List.of();
        }
        return raw.stream()
                .map(this::deserialize)
                .filter(Objects::nonNull)
                .toList();
    }

    @Override
    public void saveAll(String conversationId, List<Message> messages) {
        String key = KEY_PREFIX + conversationId;
        // 接口契约是"整体替换":先删后写,与滑动窗口裁剪后的消息列表保持一致
        redis.delete(key);
        if (messages != null && !messages.isEmpty()) {
            List<String> serialized = messages.stream()
                    .map(this::serialize)
                    .filter(Objects::nonNull)
                    .toList();
            if (!serialized.isEmpty()) {
                redis.opsForList().rightPushAll(key, serialized);
            }
        }
        redis.expire(key, TTL);
        redis.opsForSet().add(IDS_KEY, conversationId);
    }

    @Override
    public void deleteByConversationId(String conversationId) {
        redis.delete(KEY_PREFIX + conversationId);
        redis.opsForSet().remove(IDS_KEY, conversationId);
    }

    private String serialize(Message message) {
        try {
            StoredMessage dto = new StoredMessage(
                    message.getMessageType().getValue(),
                    message.getText());
            return mapper.writeValueAsString(dto);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private Message deserialize(String json) {
        try {
            StoredMessage dto = mapper.readValue(json, StoredMessage.class);
            return switch (dto.type()) {
                case "user" -> new UserMessage(dto.text());
                case "assistant" -> new AssistantMessage(dto.text());
                case "system" -> new SystemMessage(dto.text());
                default -> null;   // tool 消息不参与记忆回放
            };
        } catch (JsonProcessingException e) {
            return null;
        }
    }
}
