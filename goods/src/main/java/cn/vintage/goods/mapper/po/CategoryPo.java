package cn.vintage.goods.mapper.po;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 商品分类实体类
 */
@Entity
@Table(name = "goods_category")
@Data
@NoArgsConstructor
public class CategoryPo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private Long pid;
    private Integer sortOrder;
    private Integer deleted;
    private Long creatorId;
    private String creatorName;
    private Long modifierId;
    private String modifierName;
    @Column(insertable = false, updatable = false)
    private LocalDateTime gmtCreate;
    @Column(insertable = false, updatable = false)
    private LocalDateTime gmtModified;
}

