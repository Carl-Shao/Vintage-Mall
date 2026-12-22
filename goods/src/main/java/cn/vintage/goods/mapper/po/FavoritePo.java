package cn.vintage.goods.mapper.po;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "goods_favorite")
@Getter
@Setter
public class FavoritePo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    private Long productId;
    private Long creatorId;
    private String creatorName;
    private Long modifierId;
    private String modifierName;
}
