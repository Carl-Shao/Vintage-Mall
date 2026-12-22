package cn.vintage.user.controller;

import cn.vintage.core.aop.Audit;
import cn.vintage.core.aop.LoginUser;
import cn.vintage.core.aop.RequireAdmin;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.ReturnObject;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/admin/users", produces = "application/json;charset=UTF-8")
public class AdminUserController {
    private final UserService userService;

    @Audit
    @RequireAdmin
    @GetMapping
    public ReturnObject list(@LoginUser UserDto user,
                             @RequestParam(defaultValue = "1") Integer page,
                             @RequestParam(defaultValue = "10") Integer pageSize,
                             @RequestParam(required = false) Integer status,
                             @RequestParam(required = false) String keyword) {
        return new ReturnObject(userService.list(page, pageSize, status, keyword));
    }

    @Audit
    @RequireAdmin
    @PutMapping("/{id}/ban")
    public ReturnObject ban(@LoginUser UserDto user, @PathVariable Long id) {
        userService.ban(user, id);
        return new ReturnObject(ReturnNo.OK);
    }

    @Audit
    @RequireAdmin
    @PutMapping("/{id}/unban")
    public ReturnObject unban(@LoginUser UserDto user, @PathVariable Long id) {
        userService.unban(user, id);
        return new ReturnObject(ReturnNo.OK);
    }
}
