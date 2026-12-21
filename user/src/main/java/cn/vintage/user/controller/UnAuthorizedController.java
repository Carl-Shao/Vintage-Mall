package cn.vintage.user.controller;

import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.ReturnObject;
import cn.vintage.user.controller.vo.LoginVo;
import cn.vintage.user.controller.vo.RegisterVo;
import cn.vintage.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/users", produces = "application/json;charset=UTF-8")
public class UnAuthorizedController {
    private final UserService userService;

    @PostMapping("/register")
    public ReturnObject register(@Validated @RequestBody RegisterVo vo) {
        return new ReturnObject(ReturnNo.CREATED, userService.register(vo));
    }

    @PostMapping("/login")
    public ReturnObject login(@Validated @RequestBody LoginVo vo) {
        return new ReturnObject(ReturnNo.OK, userService.login(vo));
    }

    @GetMapping("/{id}")
    public ReturnObject publicProfile(@PathVariable Long id) {
        return new ReturnObject(ReturnNo.OK, userService.publicProfile(id));
    }
}
