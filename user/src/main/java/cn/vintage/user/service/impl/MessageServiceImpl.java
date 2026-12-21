package cn.vintage.user.service.impl;

import cn.vintage.core.model.dto.UserDto;
import cn.vintage.user.controller.vo.MessageVo;
import cn.vintage.user.dao.MessageDao;
import cn.vintage.user.dao.UserDao;
import cn.vintage.user.dao.bo.Message;
import cn.vintage.user.service.MessageService;
import cn.vintage.user.service.dto.MessageDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {
    private final MessageDao messageDao;
    private final UserDao userDao;

    @Override
    public List<MessageDto> list(Long userId) {
        return messageDao.retrieveByUserId(userId).stream().map(MessageDto::from).toList();
    }

    @Override
    @Transactional("mongoTransactionManager")
    public MessageDto send(UserDto sender, MessageVo vo) {
        userDao.findById(vo.getReceiverId());
        Message message = Message.compose(sender.getId(), vo.getReceiverId(), vo.getProductId(), vo.getContent());
        return MessageDto.from(messageDao.insert(message));
    }
}
