package cn.vintage.user.service.dto;

import cn.vintage.user.dao.bo.User;

public record UserInfoDto(
        Long id,
        String username,
        String nickname,
        String avatar,
        String mobile,
        String campusId,
        Integer role,
        Integer status,
        Integer point) {
    public static UserInfoDto from(User bo) {
        return new UserInfoDto(bo.getId(), bo.getUsername(), bo.getNickname(), bo.getAvatar(),
                bo.getMobile(), bo.getCampusId(), bo.getRole(), bo.getStatus(), bo.getPoint());
    }
}
