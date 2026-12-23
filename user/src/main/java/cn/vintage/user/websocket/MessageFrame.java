package cn.vintage.user.websocket;

import cn.vintage.user.service.dto.MessageDto;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * WebSocket 下行帧：
 * - type=message, data=消息体
 * - type=error, errno=错误码, message=错误信息
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MessageFrame(String type, MessageDto data, Integer errno, String message) {

    public static MessageFrame ofMessage(MessageDto data) {
        return new MessageFrame("message", data, null, null);
    }

    public static MessageFrame ofError(int errno, String message) {
        return new MessageFrame("error", null, errno, message);
    }
}
