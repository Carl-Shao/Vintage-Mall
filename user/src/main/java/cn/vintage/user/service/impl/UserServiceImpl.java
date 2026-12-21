package cn.vintage.user.service.impl;

import cn.vintage.core.model.dto.PageDto;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.core.util.JwtHelper;
import cn.vintage.user.controller.vo.*;
import cn.vintage.user.dao.UserDao;
import cn.vintage.user.dao.bo.User;
import cn.vintage.user.service.UserService;
import cn.vintage.user.service.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {
    private final UserDao userDao;
    private final JwtHelper jwtHelper;

    @Override
    @Transactional
    public UserInfoDto register(RegisterVo vo) {
        var user = new User(vo.getUsername(), vo.getPassword(), vo.getNickname(), vo.getMobile(), vo.getCampusId());
        userDao.insert(user);
        return UserInfoDto.from(user);
    }

    @Override
    public LoginRetDto login(LoginVo vo) {
        User user = userDao.findByUsername(vo.getUsername());
        return new LoginRetDto(user.login(vo.getPassword(), jwtHelper), UserInfoDto.from(user));
    }

    @Override
    public SimpleUserDto publicProfile(Long id) {
        return SimpleUserDto.from(userDao.findById(id));
    }

    @Override
    public UserInfoDto profile(Long id) {
        return UserInfoDto.from(userDao.findById(id));
    }

    @Override
    @Transactional
    public void updateProfile(UserDto user, UserModVo vo) {
        userDao.findForUpdate(user.getId()).updateProfile(vo.getNickname(), vo.getAvatar(), vo.getCampusId(), user);
    }

    @Override
    @Transactional
    public void changePassword(UserDto user, PasswordVo vo) {
        userDao.findForUpdate(user.getId()).changePassword(vo.getOldPassword(), vo.getNewPassword(), user);
    }

    @Override
    public PageDto<UserInfoDto> list(int page, int pageSize, Integer status, String keyword) {
        var users = userDao.retrieveUsers(page, pageSize, status, keyword).stream().map(UserInfoDto::from).toList();
        return new PageDto<>(users, page, pageSize);
    }

    @Override
    @Transactional
    public void ban(UserDto admin, Long id) {
        userDao.findForUpdate(id).ban(admin);
    }

    @Override
    @Transactional
    public void unban(UserDto admin, Long id) {
        userDao.findForUpdate(id).unban(admin);
    }
}
