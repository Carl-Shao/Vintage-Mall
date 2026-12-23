package cn.vintage.core.util;

import io.lettuce.core.RedisAsyncCommandsImpl;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.output.CommandOutput;
import io.lettuce.core.protocol.AsyncCommand;
import io.lettuce.core.protocol.RedisCommand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;

import java.io.Serializable;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * RedisUtil 中 via 原生 Lettuce 连接执行的 Bloom Filter 命令。
 * 通过 mock Lettuce 连接与动态命令分发，不依赖真实 RedisBloom。
 */
class RedisUtilBloomFilterTest {

    private RedisTemplate<String, Serializable> template;
    private RedisUtil redis;

    @SuppressWarnings({"unchecked", "rawtypes"})
    @BeforeEach
    void setup() {
        template = mock(RedisTemplate.class);
        RedisConnection connection = mock(RedisConnection.class);
        RedisAsyncCommandsImpl async = mock(RedisAsyncCommandsImpl.class);
        StatefulRedisConnection stateful = mock(StatefulRedisConnection.class);
        var sync = mock(io.lettuce.core.api.sync.RedisCommands.class);
        var reactive = mock(io.lettuce.core.RedisReactiveCommandsImpl.class);

        when(connection.getNativeConnection()).thenAnswer(inv -> async);
        when(async.getConnection()).thenAnswer(inv -> stateful);
        when(stateful.sync()).thenReturn(sync);
        when(sync.command()).thenReturn(List.of());
        when(stateful.reactive()).thenReturn(reactive);
        when(stateful.getTimeout()).thenReturn(Duration.ofSeconds(1));
        doAnswer(inv -> {
            AsyncCommand command = inv.getArgument(0);
            CommandOutput output = command.getOutput();
            output.set(1L);
            command.complete();
            return command;
        }).when(stateful).dispatch(any(RedisCommand.class));

        when(template.execute(any(RedisCallback.class))).thenAnswer(inv -> {
            RedisCallback<?> cb = inv.getArgument(0);
            return cb.doInRedis(connection);
        });
        redis = new RedisUtil(template);
    }

    @Test
    void bfAddDispatchesNativeCommand() {
        assertEquals(Boolean.TRUE, redis.bfAdd("bf:product", "9"));
        verify(template).execute(any(RedisCallback.class));
    }

    @Test
    void bfExistDispatchesNativeCommandForStringAndSerializable() {
        assertEquals(Boolean.TRUE, redis.bfExist("bf:product", "9"));
        assertEquals(Boolean.TRUE, redis.bfExist("bf:product", (Serializable) "9"));
    }

    @Test
    void bfExistWithLongCurrentlyFailsCastingShortToString() {
        // 生产代码把 Long 转成 Short 后递归到 Serializable 重载，最后强转 String 失败；
        // 记录当前行为，待生产代码修复后改为断言正常返回。
        assertThrows(ClassCastException.class, () -> redis.bfExist("bf:product", 9L));
    }
}
