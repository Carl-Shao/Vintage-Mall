package cn.vintage.goods.mapper.po;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "goods_order_event")
@Getter @Setter @NoArgsConstructor
public class OrderEventPo {
    @Id private String orderSn;
    private Long productId;
    private boolean revoked;
}
