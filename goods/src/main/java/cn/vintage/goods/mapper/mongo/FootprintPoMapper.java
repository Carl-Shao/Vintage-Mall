package cn.vintage.goods.mapper.mongo;

import cn.vintage.goods.mapper.po.FootprintPo;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.domain.Pageable;
import java.util.List;

public interface FootprintPoMapper extends MongoRepository<FootprintPo, String> {
    List<FootprintPo> findByUserIdOrderByViewedAtDesc(Long userId, Pageable page);
}
