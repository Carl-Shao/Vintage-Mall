package cn.vintage.user.service.dto;

import cn.vintage.user.dao.bo.Message;

import java.time.Instant;

public record MessageDto(
        String id,
        Long senderId,
        Long receiverId,
        Long productId,
        String content,
        Instant gmtCreate) {
    public static MessageDto from(Message bo) {
        return new MessageDto(bo.id(), bo.senderId(), bo.receiverId(), bo.productId(), bo.content(), bo.gmtCreate());
    }
}
