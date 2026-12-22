package cn.vintage.user.service;

import cn.vintage.core.model.dto.PageDto;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.core.util.JwtHelper;
import cn.vintage.user.controller.vo.*;
import cn.vintage.user.dao.UserDao;
import cn.vintage.user.dao.bo.User;
import cn.vintage.user.service.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {
    private final UserDao userDao;
    private final JwtHelper jwtHelper;

    @Transactional
    public UserInfoDto register(RegisterVo vo) {
        var user = new User(vo.getUsername(), vo.getPassword(), vo.getNickname(), vo.getMobile(), vo.getCampusId());
        userDao.insert(user);
        return UserInfoDto.from(user);
    }

    public LoginRetDto login(LoginVo vo) {
        User user = userDao.findByUsername(vo.getUsername());
        return new LoginRetDto(user.login(vo.getPassword(), jwtHelper), UserInfoDto.from(user));
    }

    public SimpleUserDto publicProfile(Long id) {
        return SimpleUserDto.from(userDao.findProfileById(id));
    }

    public UserInfoDto profile(Long id) {
        return UserInfoDto.from(userDao.findProfileById(id));
    }

    @Transactional
    public void updateProfile(UserDto user, UserModVo vo) {
        userDao.findForUpdate(user.getId()).updateProfile(vo.getNickname(), vo.getAvatar(), vo.getCampusId(), user);
    }

    @Transactional
    public void changePassword(UserDto user, PasswordVo vo) {
        userDao.findForUpdate(user.getId()).changePassword(vo.getOldPassword(), vo.getNewPassword(), user);
    }

    public PageDto<UserInfoDto> list(int page, int pageSize, Integer status, String keyword) {
        var users = userDao.retrieveUsers(page, pageSize, status, keyword).stream().map(UserInfoDto::from).toList();
        return new PageDto<>(users, page, pageSize);
    }

    @Transactional
    public void ban(UserDto admin, Long id) {
        userDao.findForUpdate(id).ban(admin);
    }

    @Transactional
    public void unban(UserDto admin, Long id) {
        userDao.findForUpdate(id).unban(admin);
    }
}
