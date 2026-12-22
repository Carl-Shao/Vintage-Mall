package cn.vintage.user.mapper.po;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("message")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MessagePo {
    @Id
    private String id;
    private Long senderId;
    private Long receiverId;
    private Long productId;
    private String sessionId;
    private String content;
    private Instant gmtCreate;
}
