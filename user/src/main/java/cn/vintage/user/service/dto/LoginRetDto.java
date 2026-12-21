package cn.vintage.user.service.dto;

public record LoginRetDto(
        String token,
        UserInfoDto user) {
}
