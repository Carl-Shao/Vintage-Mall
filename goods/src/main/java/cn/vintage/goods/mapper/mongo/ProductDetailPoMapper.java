package cn.vintage.goods.mapper.mongo;

import cn.vintage.goods.mapper.po.ProductDetailPo;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ProductDetailPoMapper extends MongoRepository<ProductDetailPo, String> {
}
