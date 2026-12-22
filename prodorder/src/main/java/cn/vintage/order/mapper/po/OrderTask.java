package cn.vintage.order.mapper.po;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name="order_task")
@Getter @NoArgsConstructor
public class OrderTask {
    public enum Kind { GUARD, TIMEOUT, REVOKE, REFUND, SOLD }
    @Id private String taskKey;
    @Enumerated(EnumType.STRING) private Kind kind;
    private String orderSn;
    private Long productId;
    private Instant dueAt;
    private Instant expiresAt;

    public OrderTask(Kind kind, String sn, Long product, Instant due, Instant expires) {
        this.kind = kind;
        taskKey = kind + ":" + sn;
        orderSn = sn;
        productId = product;
        dueAt = due;
        expiresAt = expires;
    }

    public void retryLater() { dueAt = Instant.now().plusSeconds(15); }
}
