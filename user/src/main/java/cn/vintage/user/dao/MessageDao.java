package cn.vintage.user.dao;

import cn.vintage.user.dao.bo.Message;
import cn.vintage.user.mapper.mongo.MessagePoMapper;
import cn.vintage.user.mapper.po.MessagePo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class MessageDao {
    private final MessagePoMapper messagePoMapper;

    public List<Message> retrieveByUserId(Long userId) {
        return messagePoMapper.findBySenderIdOrReceiverIdOrderByGmtCreateDescIdDesc(userId, userId)
                .stream()
                .map(this::fromPo)
                .toList();
    }

    public Message insert(Message message) {
        MessagePo saved = messagePoMapper.insert(new MessagePo(message.id(), message.senderId(),
                message.receiverId(), message.productId(), message.sessionId(), message.content(), message.gmtCreate()));
        return fromPo(saved);
    }

    private Message fromPo(MessagePo po) {
        return new Message(po.getId(), po.getSenderId(), po.getReceiverId(), po.getProductId(),
                po.getSessionId(), po.getContent(), po.getGmtCreate());
    }
}
