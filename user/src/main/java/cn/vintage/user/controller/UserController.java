package cn.vintage.user.controller;

import cn.vintage.core.aop.Audit;
import cn.vintage.core.aop.LoginUser;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.ReturnObject;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.user.controller.vo.*;
import cn.vintage.user.service.AddressService;
import cn.vintage.user.service.MessageService;
import cn.vintage.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/users/self", produces = "application/json;charset=UTF-8")
public class UserController {
    private final UserService userService;
    private final AddressService addressService;
    private final MessageService messageService;

    @Audit
    @GetMapping
    public ReturnObject profile(@LoginUser UserDto user) {
        return new ReturnObject(userService.profile(user.getId()));
    }

    @Audit
    @PutMapping
    public ReturnObject updateProfile(@LoginUser UserDto user, @RequestBody UserModVo vo) {
        userService.updateProfile(user, vo);
        return new ReturnObject(ReturnNo.OK);
    }

    @Audit
    @PutMapping("/password")
    public ReturnObject changePassword(@LoginUser UserDto user, @Validated @RequestBody PasswordVo vo) {
        userService.changePassword(user, vo);
        return new ReturnObject(ReturnNo.OK);
    }

    @Audit
    @GetMapping("/addresses")
    public ReturnObject addresses(@LoginUser UserDto user) {
        return new ReturnObject(addressService.list(user.getId()));
    }

    @Audit
    @PostMapping("/addresses")
    public ReturnObject addAddress(@LoginUser UserDto user, @Validated @RequestBody AddressVo vo) {
        return new ReturnObject(ReturnNo.CREATED, addressService.create(user, vo));
    }

    @Audit
    @PutMapping("/addresses/{id}")
    public ReturnObject updateAddress(@LoginUser UserDto user, @PathVariable Long id, @Validated @RequestBody AddressVo vo) {
        addressService.update(user, id, vo);
        return new ReturnObject(ReturnNo.OK);
    }

    @Audit
    @PutMapping("/addresses/{id}/default")
    public ReturnObject defaultAddress(@LoginUser UserDto user, @PathVariable Long id) {
        addressService.setDefault(user, id);
        return new ReturnObject(ReturnNo.OK);
    }

    @Audit
    @DeleteMapping("/addresses/{id}")
    public ReturnObject deleteAddress(@LoginUser UserDto user, @PathVariable Long id) {
        addressService.delete(user, id);
        return new ReturnObject(ReturnNo.OK);
    }

    @Audit
    @GetMapping("/messages")
    public ReturnObject messages(@LoginUser UserDto user) {
        return new ReturnObject(messageService.list(user.getId()));
    }

    @Audit
    @PostMapping("/messages")
    public ReturnObject sendMessage(@LoginUser UserDto user, @Validated @RequestBody MessageVo vo) {
        return new ReturnObject(ReturnNo.CREATED, messageService.send(user, vo));
    }
}
