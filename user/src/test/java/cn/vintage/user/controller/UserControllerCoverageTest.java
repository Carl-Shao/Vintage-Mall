package cn.vintage.user.controller;

import cn.vintage.core.model.ReturnNo;
import cn.vintage.user.service.AddressService;
import cn.vintage.user.service.UserService;
import cn.vintage.user.service.dto.AddressDto;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserControllerCoverageTest {

    @Test
    void internalAddressEndpointReturnsOwnedAddress() {
        var users = mock(UserService.class);
        var addresses = mock(AddressService.class);
        var dto = new AddressDto(3L, 2L, "主校区/宿舍", "3栋", "小陈", "13800000001", true);
        when(addresses.findOwned(8L, 3L)).thenReturn(dto);

        var response = new InternalUserController(users, addresses).address(8L, 3L);

        assertSame(dto, response.getData());
        verify(addresses).findOwned(8L, 3L);
    }

    @Test
    void invalidRequestHandlerReturnsBadRequest() {
        var response = new ControllerExceptionHandler().invalidRequest();

        assertEquals(400, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(ReturnNo.FIELD_NOTVALID.getErrNo(), response.getBody().getErrno());
    }
}
