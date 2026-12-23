package cn.vintage.order.controller;

import cn.vintage.core.model.ReturnNo;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OrderControllerExceptionHandlerTest {

    @Test
    void invalidRequestReturnsBadRequestReturnObject() {
        var response = new ControllerExceptionHandler().invalidRequest();

        assertEquals(400, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(ReturnNo.FIELD_NOTVALID.getErrNo(), response.getBody().getErrno());
    }
}
