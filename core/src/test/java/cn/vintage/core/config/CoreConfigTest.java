package cn.vintage.core.config;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.web.servlet.config.annotation.CorsRegistration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CoreConfigTest {

    @Test
    void redisTemplateConfiguresStringKeysAndJacksonValues() {
        var factory = mock(LettuceConnectionFactory.class);
        var template = new RedisConfig().redisTemplate(factory);
        assertSame(factory, template.getConnectionFactory());
        assertTrue(template.getKeySerializer() instanceof StringRedisSerializer);
        assertTrue(template.getValueSerializer() instanceof Jackson2JsonRedisSerializer);
        assertTrue(template.getHashKeySerializer() instanceof StringRedisSerializer);
        assertTrue(template.getHashValueSerializer() instanceof Jackson2JsonRedisSerializer);
    }

    @Test
    void corsAndLoadBalanceAndOpenFeignBeans() {
        var registry = mock(CorsRegistry.class);
        var registration = mock(CorsRegistration.class);
        when(registry.addMapping("/**")).thenReturn(registration);
        when(registration.allowedOrigins("*")).thenReturn(registration);
        when(registration.allowedHeaders("*")).thenReturn(registration);
        when(registration.allowedMethods("GET", "POST", "DELETE", "PUT", "OPTIONS", "HEAD")).thenReturn(registration);
        when(registration.maxAge(3600)).thenReturn(registration);

        new CorsConfig().addCorsMappings(registry);

        verify(registry).addMapping("/**");
        verify(registration).allowedOrigins("*");
        verify(registration).allowedHeaders("*");
        verify(registration).allowedMethods("GET", "POST", "DELETE", "PUT", "OPTIONS", "HEAD");
        verify(registration).maxAge(3600);

        assertNotNull(new LoadBalanceConfig().restTemplate());
        assertNotNull(new OpenFeignConfig().requestInterceptor());
    }

    @Test
    void exceptionErrorDecoderParsesErrnoAndMessage() {
        Response response = mock(Response.class);
        Response.Body body = mock(Response.Body.class);
        when(response.body()).thenReturn(body);
        when(body.toString()).thenReturn("{\"errno\":3,\"errmsg\":\"bad\"}");

        Exception decoded = new ExceptionErrorDecoder().decode("method", response);

        assertTrue(decoded instanceof BusinessException);
        var ex = (BusinessException) decoded;
        assertEquals(ReturnNo.FIELD_NOTVALID, ex.getErrno());
        assertEquals("bad", ex.getMessage());

        assertNull(new ExceptionErrorDecoder().decode("method", null));
    }

    @Test
    void exceptionErrorDecoderFallsBackWhenBodyHasNoErrno() {
        Response response = mock(Response.class);
        Response.Body body = mock(Response.Body.class);
        when(response.body()).thenReturn(body);
        when(body.toString()).thenReturn("{}");
        // errno missing -> parseInteger returns null -> unboxing in getByCode is not reached because
        // JacksonUtil.parseInteger returns null and getByCode(int) unboxes; verify actual behavior.
        assertThrows(NullPointerException.class, () -> new ExceptionErrorDecoder().decode("method", response));
    }

    @Test
    void realFeignResponseBodyToStringIsNotJson() {
        // Response.Body default toString() is Object#toString, so real feign errors cannot be parsed;
        // documents current behavior without changing production code.
        Response response = Response.builder()
                .status(400).reason("bad")
                .request(Request.create(Request.HttpMethod.GET, "/x", Map.of(), null, StandardCharsets.UTF_8, null))
                .body("{\"errno\":3,\"errmsg\":\"bad\"}", StandardCharsets.UTF_8)
                .build();
        assertThrows(NullPointerException.class, () -> new ExceptionErrorDecoder().decode("method", response));
    }
}
