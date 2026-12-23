package cn.vintage.core.aop;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.ReturnObject;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;

import static cn.vintage.core.model.Constants.BEGIN_TIME;
import static cn.vintage.core.model.Constants.END_TIME;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DaoAspectAndControllerAspectTest {

    @AfterEach
    void clear() {
        RequestContextHolder.resetRequestAttributes();
    }

    // ---------- DaoAspect ----------

    private ProceedingJoinPoint jp(String method, Throwable toThrow) throws Throwable {
        var jp = mock(ProceedingJoinPoint.class);
        var sig = mock(MethodSignature.class);
        when(sig.getName()).thenReturn(method);
        when(jp.getSignature()).thenReturn(sig);
        when(jp.getTarget()).thenReturn("target");
        if (toThrow != null) when(jp.proceed()).thenThrow(toThrow);
        else when(jp.proceed()).thenReturn("result");
        return jp;
    }

    @Test
    void daoAspectPassesThroughBusinessException() throws Throwable {
        var ex = new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST);
        var thrown = assertThrows(BusinessException.class, () -> new DaoAspect().doAround(jp("find", ex)));
        assertSame(ex, thrown);
    }

    @Test
    void daoAspectWrapsOtherExceptionsAsInternalError() throws Throwable {
        var thrown = assertThrows(BusinessException.class,
                () -> new DaoAspect().doAround(jp("find", new IllegalStateException("db down"))));
        assertEquals(ReturnNo.INTERNAL_SERVER_ERR, thrown.getErrno());
        assertEquals("db down", thrown.getMessage());
    }

    @Test
    void daoAspectReturnsValueOnSuccess() throws Throwable {
        assertEquals("result", new DaoAspect().doAround(jp("find", null)));
    }

    // ---------- ControllerAspect ----------

    private ControllerAspect aspect() {
        var aspect = new ControllerAspect();
        ReflectionTestUtils.setField(aspect, "max_page_size", 100);
        ReflectionTestUtils.setField(aspect, "default_page_size", 10);
        return aspect;
    }

    private ProceedingJoinPoint controllerJp(String[] names, Object[] args, Object result, Throwable toThrow) throws Throwable {
        var jp = mock(ProceedingJoinPoint.class);
        var sig = mock(MethodSignature.class);
        when(sig.getName()).thenReturn("endpoint");
        when(sig.getParameterNames()).thenReturn(names);
        when(jp.getSignature()).thenReturn(sig);
        when(jp.getArgs()).thenReturn(args);
        if (toThrow != null) when(jp.proceed(any())).thenThrow(toThrow);
        else when(jp.proceed(any())).thenReturn(result);
        return jp;
    }

    private MockHttpServletResponse request(String query) {
        var request = new MockHttpServletRequest();
        if (query != null) request.setQueryString(query);
        var params = query == null ? new java.util.HashMap<String, String>() : parse(query);
        params.forEach(request::addParameter);
        var response = new MockHttpServletResponse();
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request, response));
        return response;
    }

    private java.util.Map<String, String> parse(String query) {
        var map = new java.util.HashMap<String, String>();
        for (String pair : query.split("&")) {
            var kv = pair.split("=", 2);
            map.put(kv[0], kv[1]);
        }
        return map;
    }

    @Test
    void controllerAspectAppliesPagingAndTimeDefaults() throws Throwable {
        var response = request("page=2&pageSize=50");
        Object[] args = new Object[]{2, 50, null, null};
        var jp = controllerJp(new String[]{"page", "pageSize", "beginTime", "endTime"}, args,
                new ReturnObject(ReturnNo.CREATED, "data"), null);

        Object ret = aspect().doAround(jp);

        assertSame(ReturnNo.CREATED, ((ReturnObject) ret).getCode());
        assertEquals(201, response.getStatus());
        assertTrue(response.getContentType().startsWith("application/json"));

        var captured = org.mockito.ArgumentCaptor.forClass(Object[].class);
        verify(jp).proceed(captured.capture());
        Object[] passed = captured.getValue();
        assertEquals(2, passed[0]);
        assertEquals(50, passed[1]);
        assertEquals(BEGIN_TIME, passed[2]);
        assertEquals(END_TIME, passed[3]);
    }

    @Test
    void controllerAspectClampsInvalidPagingValues() throws Throwable {
        request("page=-3&pageSize=1000");
        Object[] args = new Object[]{-3, 1000};
        var jp = controllerJp(new String[]{"page", "pageSize"}, args, new ReturnObject(), null);

        aspect().doAround(jp);

        var captured = org.mockito.ArgumentCaptor.forClass(Object[].class);
        verify(jp).proceed(captured.capture());
        assertEquals(1, captured.getValue()[0]);
        assertEquals(10, captured.getValue()[1]);

        request("page=0&pageSize=0");
        Object[] args2 = new Object[]{5, 5};
        var jp2 = controllerJp(new String[]{"page", "pageSize"}, args2, new ReturnObject(), null);
        aspect().doAround(jp2);
        var captured2 = org.mockito.ArgumentCaptor.forClass(Object[].class);
        verify(jp2).proceed(captured2.capture());
        assertEquals(1, captured2.getValue()[0]);
        assertEquals(10, captured2.getValue()[1]);
    }

    @Test
    void controllerAspectKeepsExplicitTimeArgsAndIgnoresUnrelatedParams() throws Throwable {
        request(null);
        LocalDateTime begin = LocalDateTime.of(2026, 1, 1, 0, 0);
        Object[] args = new Object[]{begin, "other"};
        var jp = controllerJp(new String[]{"beginTime", "foo"}, args, new ReturnObject(), null);

        aspect().doAround(jp);

        var captured = org.mockito.ArgumentCaptor.forClass(Object[].class);
        verify(jp).proceed(captured.capture());
        assertEquals(begin, captured.getValue()[0]);
        assertEquals("other", captured.getValue()[1]);
    }

    @Test
    void controllerAspectConvertsBusinessExceptionIntoReturnObject() throws Throwable {
        var response = request(null);
        var jp = controllerJp(new String[]{}, new Object[]{},
                null, new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, "missing"));

        Object ret = aspect().doAround(jp);

        var obj = (ReturnObject) ret;
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST, obj.getCode());
        assertEquals("missing", obj.getErrMsg());
        assertEquals(404, response.getStatus());
    }

    @Test
    void controllerAspectSetsStatusForDefaultCodes() throws Throwable {
        var response = request(null);
        var jp = controllerJp(new String[]{}, new Object[]{}, new ReturnObject(ReturnNo.OK), null);
        aspect().doAround(jp);
        assertEquals(200, response.getStatus());
    }
}
