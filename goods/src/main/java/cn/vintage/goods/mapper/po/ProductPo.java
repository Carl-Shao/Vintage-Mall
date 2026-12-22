package cn.vintage.goods.mapper.po;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "goods_product")
@Getter
@Setter
public class ProductPo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long sellerId;
    private Long categoryId;
    private String title;
    private Long price;
    private Long originalPrice;
    private Integer conditionLevel;
    private Integer deliveryType;
    private Long freightFee;
    private String place;
    private Long regionId;
    private String coverImage;
    private Integer status;
    private String objectId;
    private Integer views;
    private boolean deleted;
    private Long creatorId;
    private String creatorName;
    private Long modifierId;
    private String modifierName;
}
