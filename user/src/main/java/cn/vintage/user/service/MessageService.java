package cn.vintage.user.service;

import cn.vintage.core.model.dto.UserDto;
import cn.vintage.user.controller.vo.MessageVo;
import cn.vintage.user.dao.MessageDao;
import cn.vintage.user.dao.UserDao;
import cn.vintage.user.dao.bo.Message;
import cn.vintage.user.service.dto.MessageDto;
import cn.vintage.user.websocket.MessageNotifier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MessageService {
    private final MessageDao messageDao;
    private final UserDao userDao;
    private final MessageNotifier messageNotifier;

    public List<MessageDto> list(Long userId) {
        return messageDao.retrieveByUserId(userId).stream().map(MessageDto::from).toList();
    }

    @Transactional("mongoTransactionManager")
    public MessageDto send(UserDto sender, MessageVo vo) {
        userDao.findById(vo.getReceiverId());
        Message message = Message.compose(sender.getId(), vo.getReceiverId(), vo.getProductId(), vo.getContent());
        MessageDto saved = MessageDto.from(messageDao.insert(message));
        afterCommit(() -> messageNotifier.push(saved));
        return saved;
    }

    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}
