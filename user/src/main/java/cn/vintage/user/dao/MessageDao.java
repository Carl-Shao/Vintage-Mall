package cn.vintage.user.dao;

import cn.vintage.user.dao.bo.Message;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class MessageDao {
    private final MongoTemplate mongo;

    public List<Message> retrieveByUserId(Long userId) {
        Criteria participant = new Criteria().orOperator(
                Criteria.where("senderId").is(userId), Criteria.where("receiverId").is(userId));
        return mongo.find(Query.query(participant).with(Sort.by(Sort.Direction.DESC, "gmtCreate", "_id")), Message.class);
    }

    public Message insert(Message message) {
        return mongo.insert(message);
    }
}
