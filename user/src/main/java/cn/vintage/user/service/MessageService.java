package cn.vintage.user.service;

import cn.vintage.core.model.dto.UserDto;
import cn.vintage.user.controller.vo.MessageVo;
import cn.vintage.user.service.dto.MessageDto;
import java.util.List;

public interface MessageService {
    List<MessageDto> list(Long userId);

    MessageDto send(UserDto sender, MessageVo vo);
}
