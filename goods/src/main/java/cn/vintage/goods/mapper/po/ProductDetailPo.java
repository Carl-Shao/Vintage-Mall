package cn.vintage.goods.mapper.po;

import java.util.List;
import java.util.Map;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.annotation.Id;

@Document("goods_product_detail")
public record ProductDetailPo(@Id String id, List<String> images, String description, Map<String,Object> extraAttrs) {}
