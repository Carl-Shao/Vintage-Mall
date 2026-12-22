package cn.vintage.order.mapper.po;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;

@Entity
@Table(name = "order_info")
@Getter @Setter
public class OrderPo {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String orderSn;
    private Long buyerId;
    private Long sellerId;
    private Long productId;
    private String productName;
    private String productImage;
    private Integer conditionLevel;
    private Integer deliveryType;
    private String consignee;
    private Long regionId;
    private String regionName;
    private String address;
    private String mobile;
    private Long goodsPrice;
    private Long expressFee;
    private Long totalPrice;
    private String message;
    private Integer status;
    private String trackingNo;
    private String handoffNote;
    private Long paymentId;
    private Instant gmtCreate;
    private boolean deleted;
    private Long creatorId;
    private String creatorName;
    private Long modifierId;
    private String modifierName;
}
