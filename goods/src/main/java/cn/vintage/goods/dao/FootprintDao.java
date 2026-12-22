package cn.vintage.goods.dao;

import cn.vintage.goods.dao.bo.Footprint;
import cn.vintage.goods.mapper.mongo.FootprintPoMapper;
import cn.vintage.goods.mapper.po.FootprintPo;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.*;
import org.springframework.stereotype.Repository;
import java.time.Instant;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class FootprintDao {
    private final MongoTemplate mongo;
    private final FootprintPoMapper footprints;

    public void visit(Long userId, Long productId) {
        String id = userId + "_" + productId;
        mongo.upsert(Query.query(Criteria.where("_id").is(id)), new Update()
                .setOnInsert("userId", userId).setOnInsert("productId", productId)
                .max("viewedAt", Instant.now()), FootprintPo.class);
    }

    public List<Footprint> list(Long user, Pageable page) {
        return footprints.findByUserIdOrderByViewedAtDesc(user, page).stream()
                .map(p -> new Footprint(p.id(), p.userId(), p.productId(), p.viewedAt())).toList();
    }

    public void remove(Long user, Long product) { footprints.deleteById(user + "_" + product); }
}
