package cn.vintage.user.service;

import cn.vintage.core.model.dto.PageDto;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.user.controller.vo.*;
import cn.vintage.user.service.dto.*;

public interface UserService {
    UserInfoDto register(RegisterVo vo);

    LoginRetDto login(LoginVo vo);

    SimpleUserDto publicProfile(Long id);

    UserInfoDto profile(Long id);

    void updateProfile(UserDto user, UserModVo vo);

    void changePassword(UserDto user, PasswordVo vo);

    PageDto<UserInfoDto> list(int page, int pageSize, Integer status, String keyword);

    void ban(UserDto admin, Long id);

    void unban(UserDto admin, Long id);
}
