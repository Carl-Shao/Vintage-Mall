package cn.vintage.core.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisTemplate;

import java.io.Serializable;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

/**
 * RedisUtil 中不依赖真实 Redis 的纯逻辑部分（randomizeTimeout）。
 * bf/bit 等需要真实 Redis 的用例无法在无 infra 环境运行，不在此覆盖。
 */
class RedisUtilTest {
    private RedisUtil redisUtil;
    private Method randomizeTimeout;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setup() throws Exception {
        redisUtil = new RedisUtil(mock(RedisTemplate.class));
        randomizeTimeout = RedisUtil.class.getDeclaredMethod("randomizeTimeout", long.class);
        randomizeTimeout.setAccessible(true);
    }

    private long invoke(long timeout) {
        try {
            return (long) randomizeTimeout.invoke(redisUtil, timeout);
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void randomizedTimeoutStaysInRange() {
        for (int i = 0; i < 1000; i++) {
            long timeout = invoke(3600L);
            assertTrue(timeout >= 3600L && timeout < 3600L + 3600L / 5,
                    "timeout out of range: " + timeout);
        }
    }

    @Test
    void randomizedTimeoutActuallyVaries() {
        Set<Long> seen = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            seen.add(invoke(3600L));
        }
        assertTrue(seen.size() > 10, "expected varied timeouts, got " + seen.size());
    }
}
