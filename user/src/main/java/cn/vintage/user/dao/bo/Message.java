package cn.vintage.user.dao.bo;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;

import java.time.Instant;

public record Message(String id, Long senderId, Long receiverId, Long productId,
                      String sessionId, String content, Instant gmtCreate) {

    public static Message compose(Long sender, Long receiver, Long product, String content) {
        if (sender.equals(receiver)) {
            throw new BusinessException(ReturnNo.FIELD_NOTVALID, "不能给自己发送私信");
        }
        String session = Math.min(sender, receiver) + "_" + Math.max(sender, receiver)
                + "_" + (product == null ? "none" : product);
        return new Message(null, sender, receiver, product, session, content, Instant.now());
    }
}
