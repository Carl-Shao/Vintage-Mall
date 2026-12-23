package cn.vintage.core.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisStringCommands;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.ListOperations;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.io.Serializable;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * RedisUtil 各操作委托给 RedisTemplate 的行为（使用 mock 的模板，不依赖真实 Redis）。
 */
class RedisUtilMockTest {
    private RedisTemplate<String, Serializable> template;
    private ValueOperations<String, Serializable> valueOps;
    private SetOperations<String, Serializable> setOps;
    private ListOperations<String, Serializable> listOps;
    private HashOperations<String, Object, Object> hashOps;
    private RedisUtil redis;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setup() {
        template = mock(RedisTemplate.class);
        valueOps = mock(ValueOperations.class);
        setOps = mock(SetOperations.class);
        listOps = mock(ListOperations.class);
        hashOps = mock(HashOperations.class);
        when(template.opsForValue()).thenReturn(valueOps);
        when(template.opsForSet()).thenReturn(setOps);
        when(template.opsForList()).thenReturn(listOps);
        when(template.opsForHash()).thenReturn(hashOps);
        redis = new RedisUtil(template);
    }

    @Test
    void keyOperations() {
        redis.del();
        verify(template, never()).delete(anyString());

        redis.del("a");
        verify(template).delete("a");

        redis.del("a", "b");
        verify(template).delete(anyCollection());

        assertNull(redis.get(null));
        when(valueOps.get("k")).thenReturn("v");
        assertEquals("v", redis.get("k"));

        assertTrue(redis.set("k", "v", -1));
        verify(valueOps).set("k", "v");
        reset(valueOps);
        when(template.opsForValue()).thenReturn(valueOps);
        assertTrue(redis.set("k", "v", 60));
        verify(valueOps).set(eq("k"), eq("v"), anyLong(), eq(TimeUnit.SECONDS));

        when(valueOps.increment("c", -2L)).thenReturn(8L);
        assertEquals(8L, redis.decr("c", 2));
        assertEquals(0L, redis.decr("c", -1));

        when(template.hasKey("k")).thenReturn(true);
        assertTrue(redis.hasKey("k"));
        when(template.expire("k", 10, TimeUnit.SECONDS)).thenReturn(true);
        assertTrue(redis.expire("k", 10, TimeUnit.SECONDS));
    }

    @Test
    void setListHashAndScriptOperations() {
        when(setOps.members("s")).thenReturn(Set.of("a"));
        assertEquals(Set.of("a"), redis.getSet("s"));
        when(setOps.unionAndStore("s", List.of("o1"), "d")).thenReturn(2L);
        assertEquals(2L, redis.unionAndStoreSet("s", List.of("o1"), "d"));
        when(setOps.unionAndStore(List.of("s1", "s2"), "d")).thenReturn(3L);
        assertEquals(3L, redis.unionAndStoreSet(List.of("s1", "s2"), "d"));
        when(setOps.add("s", "a", "b")).thenReturn(2L);
        assertEquals(2L, redis.addSet("s", "a", "b"));
        when(setOps.isMember("s", "a")).thenReturn(true);
        assertTrue(redis.isMemberSet("s", "a"));

        when(listOps.index("l", 0)).thenReturn("first");
        assertEquals("first", redis.indexList("l", 0));
        when(listOps.range("l", 0, 1)).thenReturn(List.of("a", "b"));
        assertEquals(List.of("a", "b"), redis.rangeList("l", 0, 1));
        when(listOps.remove("l", 1, "a")).thenReturn(1L);
        assertEquals(1L, redis.removeList("l", 1, "a"));
        when(listOps.size("l")).thenReturn(2L);
        assertEquals(2L, redis.sizeList("l"));
        when(listOps.leftPush("l", "a")).thenReturn(1L);
        assertEquals(1L, redis.leftPushList("l", "a"));
        when(listOps.leftPushAll("l", "a", "b")).thenReturn(3L);
        assertEquals(3L, redis.leftPushAllList("l", "a", "b"));
        when(listOps.rightPush("l", "a")).thenReturn(4L);
        assertEquals(4L, redis.rightPushList("l", "a"));
        when(listOps.rightPushAll("l", "a", "b")).thenReturn(6L);
        assertEquals(6L, redis.rightPushAllList("l", "a", "b"));
        when(listOps.leftPop("l")).thenReturn("a");
        assertEquals("a", redis.leftPopList("l"));

        redis.setHash("h", "f", "v");
        verify(hashOps).put("h", "f", "v");
        when(hashOps.get("h", "f")).thenReturn("v");
        assertEquals("v", redis.getHash("h", "f"));

        @SuppressWarnings("unchecked")
        DefaultRedisScript<Long> script = mock(DefaultRedisScript.class);
        when(template.execute(script, List.of("k"), "v")).thenReturn(1L);
        assertEquals(1L, redis.executeScript(script, List.of("k"), "v"));
    }

    @Test
    void bitOperationsDelegateToRedisTemplate() {
        when(valueOps.getBit("b", 3L)).thenReturn(true);
        assertTrue(redis.getBit("b", 3L));
        when(valueOps.setBit("b", 3L, true)).thenReturn(false);
        assertFalse(redis.setBit("b", 3L, true));

        RedisConnection connection = mock(RedisConnection.class);
        when(template.execute(any(RedisCallback.class))).thenAnswer(inv -> {
            RedisCallback<?> cb = inv.getArgument(0);
            return cb.doInRedis(connection);
        });
        when(connection.bitCount(any(byte[].class), eq(0L), eq(1L))).thenReturn(5L);
        assertEquals(5L, redis.bitCount("b", 0, 1));
        when(connection.bitOp(eq(RedisStringCommands.BitOperation.AND), any(byte[].class), any(byte[][].class))).thenReturn(1L);
        assertEquals(1L, redis.bitAnd("d", "k1", "k2"));
        when(connection.bitOp(eq(RedisStringCommands.BitOperation.OR), any(byte[].class), any(byte[][].class))).thenReturn(2L);
        assertEquals(2L, redis.bitOr("d", "k1", "k2"));
        when(connection.execute(eq("BF.RESERVE"), any(byte[][].class))).thenReturn("OK");
        assertEquals("OK", redis.bfReserve("bf", 0.01f, 1000L, true));
        assertEquals("OK", redis.bfReserve("bf", 0.01f, 1000L, false));
    }
}
