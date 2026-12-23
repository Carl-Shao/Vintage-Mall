package cn.vintage.goods;

import cn.vintage.goods.dao.GoodsCache;
import cn.vintage.goods.dao.ProductBloomFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GoodsCacheAndFilterTest {

    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    @SuppressWarnings("unchecked")
    private final ValueOperations<String, String> ops = mock(ValueOperations.class);
    private final ObjectMapper json = new ObjectMapper();

    {
        when(redis.opsForValue()).thenReturn(ops);
    }

    @Test
    void getReturnsCachedValueJson() {
        when(ops.get("k")).thenReturn("\"hello\"");
        var cache = new GoodsCache(redis, json);
        assertEquals("hello", cache.get("k", String.class, () -> "ignored"));
        verify(ops, never()).setIfAbsent(anyString(), anyString(), any(Duration.class));
    }

    @Test
    void missLoadsMarkerAndFillsCache() {
        when(ops.get("k")).thenReturn(null);
        var loader = new AtomicInteger();
        var cache = new GoodsCache(redis, json);
        String value = cache.get("k", String.class, () -> {
            loader.incrementAndGet();
            return "loaded";
        });
        assertEquals("loaded", value);
        assertEquals(1, loader.get());
        verify(ops).setIfAbsent(eq("k"), startsWith("!"), eq(Duration.ofMinutes(15)));
        verify(redis).execute(any(DefaultRedisScript.class), eq(List.of("k")), any(), eq("900"), eq("\"loaded\""));
    }

    @Test
    void markerPresentReusesExistingMarkerWithoutSetIfAbsent() {
        when(ops.get("k")).thenReturn("!marker");
        var cache = new GoodsCache(redis, json);
        assertEquals("x", cache.get("k", String.class, () -> "x"));
        verify(ops, never()).setIfAbsent(anyString(), anyString(), any(Duration.class));
        verify(redis).execute(any(DefaultRedisScript.class), eq(List.of("k")), eq("!marker"), anyString(), eq("\"x\""));
    }

    @Test
    void listUsesCollectionType() {
        when(ops.get("keys")).thenReturn("[\"a\",\"b\"]");
        var cache = new GoodsCache(redis, json);
        assertEquals(List.of("a", "b"), cache.list("keys", String.class, List::of));
    }

    @Test
    void invalidJsonWrappedAsIllegalState() {
        when(ops.get("k")).thenReturn("{bad");
        var cache = new GoodsCache(redis, json);
        assertThrows(IllegalStateException.class, () -> cache.get("k", String.class, () -> "x"));
    }

    @Test
    void invalidateRunsImmediatelyWithoutTransaction() {
        var cache = new GoodsCache(redis, json);
        cache.invalidate("a", "b");
        verify(ops).set(eq("a"), startsWith("!"), eq(Duration.ofMinutes(15)));
        verify(ops).set(eq("b"), startsWith("!"), eq(Duration.ofMinutes(15)));
    }

    @Test
    void invalidateWaitsForCommitWhenSynchronizationActive() {
        var cache = new GoodsCache(redis, json);
        TransactionSynchronizationManager.initSynchronization();
        try {
            cache.invalidate("a");
            verify(ops, never()).set(anyString(), anyString(), any(Duration.class));
            TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
            verify(ops).set(eq("a"), startsWith("!"), eq(Duration.ofMinutes(15)));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void bloomFilterTracksBitsAndWarmupFlag() {
        when(ops.getBit(anyString(), anyLong())).thenReturn(false);
        when(ops.setBit(anyString(), anyLong(), anyBoolean())).thenReturn(false);
        var filter = new ProductBloomFilter(redis);
        assertTrue(filter.mightContain(9L), "未预热时位不存在也回源 MySQL");

        filter.ready();
        verify(ops).setBit("goods:product:bloom", 0L, true);

        filter.add(9L);
        verify(ops, atLeast(6)).setBit(eq("goods:product:bloom"), anyLong(), eq(true));

        when(ops.getBit("goods:product:bloom", 0L)).thenReturn(true);
        assertFalse(filter.mightContain(9L));

        when(ops.getBit(anyString(), anyLong())).thenReturn(true);
        assertTrue(filter.mightContain(9L));
    }
}
