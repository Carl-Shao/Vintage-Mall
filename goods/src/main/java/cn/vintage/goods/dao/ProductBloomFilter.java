package cn.vintage.goods.dao;

import com.google.common.hash.Hashing;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProductBloomFilter {
    private static final String KEY = "goods:product:bloom";
    private static final int BITS = 1 << 24;
    private final StringRedisTemplate redis;

    private long[] offsets(long id) {
        long hash = Hashing.murmur3_128().hashLong(id).asLong();
        int step = (int) (hash >>> 32) | 1;
        long[] offsets = new long[6];
        for (int i = 0; i < offsets.length; i++) {
            offsets[i] = 1L + (((int) hash + i * step) & (BITS - 1));
        }
        return offsets;
    }

    public void add(long id) {
        for (long bit : offsets(id)) redis.opsForValue().setBit(KEY, bit, true);
    }

    public void ready() {
        redis.opsForValue().setBit(KEY, 0, true);
    }

    public boolean mightContain(long id) {
        // 位图丢失或首次预热尚未完成时回源 MySQL。
        for (long bit : offsets(id)) {
            if (!Boolean.TRUE.equals(redis.opsForValue().getBit(KEY, bit))) {
                return !Boolean.TRUE.equals(redis.opsForValue().getBit(KEY, 0));
            }
        }
        return true;
    }
}
