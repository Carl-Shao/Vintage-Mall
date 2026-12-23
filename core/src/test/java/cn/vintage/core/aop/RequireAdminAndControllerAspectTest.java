package cn.vintage.core.aop;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RequireAdminAndControllerAspectTest {

    private ProceedingJoinPoint jpWith(Object... args) throws Throwable {
        var jp = mock(ProceedingJoinPoint.class);
        when(jp.getArgs()).thenReturn(args);
        when(jp.proceed()).thenReturn("ok");
        return jp;
    }

    @Test
    void adminUserPasses() throws Throwable {
        var admin = new UserDto(1L, "admin", 1);
        assertEquals("ok", new RequireAdminAspect().around(jpWith(admin)));
    }

    @Test
    void ordinaryAndMissingUserAreRejected() throws Throwable {
        var ex = assertThrows(BusinessException.class,
                () -> new RequireAdminAspect().around(jpWith(new UserDto(7L, "buyer", 0))));
        assertEquals(ReturnNo.AUTH_NO_RIGHT, ex.getErrno());

        ex = assertThrows(BusinessException.class,
                () -> new RequireAdminAspect().around(jpWith(new UserDto(7L, "buyer", null))));
        assertEquals(ReturnNo.AUTH_NO_RIGHT, ex.getErrno());

        assertThrows(BusinessException.class,
                () -> new RequireAdminAspect().around(jpWith("not-a-user")));
    }

    @Test
    void httpStatusMapping() {
        assertEquals(HttpStatus.CREATED, ControllerAspect.httpStatus(ReturnNo.CREATED));
        assertEquals(HttpStatus.NOT_FOUND, ControllerAspect.httpStatus(ReturnNo.RESOURCE_ID_NOTEXIST));
        assertEquals(HttpStatus.UNAUTHORIZED, ControllerAspect.httpStatus(ReturnNo.AUTH_NEED_LOGIN));
        assertEquals(HttpStatus.UNAUTHORIZED, ControllerAspect.httpStatus(ReturnNo.AUTH_INVALID_JWT));
        assertEquals(HttpStatus.FORBIDDEN, ControllerAspect.httpStatus(ReturnNo.AUTH_NO_RIGHT));
        assertEquals(HttpStatus.FORBIDDEN, ControllerAspect.httpStatus(ReturnNo.RESOURCE_ID_OUTSCOPE));
        assertEquals(HttpStatus.BAD_REQUEST, ControllerAspect.httpStatus(ReturnNo.FIELD_NOTVALID));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ControllerAspect.httpStatus(ReturnNo.INTERNAL_SERVER_ERR));
        assertEquals(HttpStatus.OK, ControllerAspect.httpStatus(ReturnNo.OK));
    }
}
