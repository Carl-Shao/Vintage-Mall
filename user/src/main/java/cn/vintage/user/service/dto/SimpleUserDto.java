package cn.vintage.user.service.dto;

import cn.vintage.user.dao.bo.User;

public record SimpleUserDto(
        Long id,
        String nickname,
        String avatar,
        Integer point) {
    public static SimpleUserDto from(User bo) {
        return new SimpleUserDto(bo.getId(), bo.getNickname(), bo.getAvatar(), bo.getPoint());
    }
}
