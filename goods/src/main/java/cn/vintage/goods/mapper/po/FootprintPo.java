package cn.vintage.goods.mapper.po;

import java.time.Instant;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.annotation.Id;

@Document("goods_footprint")
public record FootprintPo(@Id String id,Long userId,Long productId,Instant viewedAt) {}
