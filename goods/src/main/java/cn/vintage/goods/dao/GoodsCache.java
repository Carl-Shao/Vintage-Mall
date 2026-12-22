package cn.vintage.goods.dao;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

@Component
@RequiredArgsConstructor
public class GoodsCache {
    private static final Duration TTL = Duration.ofMinutes(15);
    // 已提交的更新会替换标记；较早开始的查询不能再将旧结果填回缓存。
    private static final DefaultRedisScript<Long> FILL = new DefaultRedisScript<>(
            "if redis.call('GET', KEYS[1]) == ARGV[1] then "
                    + "return redis.call('SETEX', KEYS[1], ARGV[2], ARGV[3]) and 1 end; return 0", Long.class);
    private final StringRedisTemplate redis;
    private final ObjectMapper json;

    public <T> T get(String key, Class<T> type, Supplier<T> load) {
        return read(key, json.constructType(type), load);
    }

    public <T> List<T> list(String key, Class<T> type, Supplier<List<T>> load) {
        return read(key, json.getTypeFactory().constructCollectionType(List.class, type), load);
    }

    private <T> T read(String key, JavaType type, Supplier<T> load) {
        String cached = redis.opsForValue().get(key);
        try {
            if (cached != null && !cached.startsWith("!")) return json.readValue(cached, type);
            String marker = cached;
            if (marker == null) {
                marker = "!" + UUID.randomUUID();
                redis.opsForValue().setIfAbsent(key, marker, TTL);
            }
            T value = load.get();
            redis.execute(FILL, List.of(key), marker, String.valueOf(TTL.toSeconds()), json.writeValueAsString(value));
            return value;
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("无法读写商品缓存 " + key, ex);
        }
    }

    public void invalidate(String... keys) {
        afterCommit(() -> {
            for (String key : keys) redis.opsForValue().set(key, "!" + UUID.randomUUID(), TTL);
        });
    }

    public static void afterCommit(Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            action.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() { action.run(); }
        });
    }
}
