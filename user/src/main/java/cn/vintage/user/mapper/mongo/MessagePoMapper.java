package cn.vintage.user.mapper.mongo;

import cn.vintage.user.mapper.po.MessagePo;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MessagePoMapper extends MongoRepository<MessagePo, String> {
    List<MessagePo> findBySenderIdOrReceiverIdOrderByGmtCreateDescIdDesc(Long senderId, Long receiverId);
}
