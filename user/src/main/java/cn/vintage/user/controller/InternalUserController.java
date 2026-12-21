package cn.vintage.user.controller;

import cn.vintage.core.model.InternalReturnObject;
import cn.vintage.user.service.AddressService;
import cn.vintage.user.service.UserService;
import cn.vintage.user.service.dto.AddressDto;
import cn.vintage.user.service.dto.SimpleUserDto;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/internal", produces = "application/json;charset=UTF-8")
public class InternalUserController {
    private final UserService userService;
    private final AddressService addressService;

    @GetMapping("/users/{id}")
    public InternalReturnObject<SimpleUserDto> user(@PathVariable Long id) {
        return new InternalReturnObject<>(userService.publicProfile(id));
    }

    @GetMapping("/users/{id}/addresses/{addressId}")
    public InternalReturnObject<AddressDto> address(@PathVariable Long id, @PathVariable Long addressId) {
        return new InternalReturnObject<>(addressService.findOwned(id, addressId));
    }
}
