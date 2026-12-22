package cn.vintage.goods.dao;

import cn.vintage.core.model.dto.UserDto;
import cn.vintage.goods.dao.bo.Favorite;
import cn.vintage.goods.mapper.jpa.FavoritePoMapper;
import cn.vintage.goods.mapper.po.FavoritePo;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class FavoriteDao {
    private final FavoritePoMapper mapper;

    private Favorite domain(FavoritePo po) { return new Favorite(po.getId(), po.getUserId(), po.getProductId()); }

    public Favorite add(UserDto actor, Long product) {
        return domain(mapper.findByUserIdAndProductId(actor.getId(), product).orElseGet(() -> {
            var po = new FavoritePo();
            po.setUserId(actor.getId());
            po.setProductId(product);
            po.setCreatorId(actor.getId());
            po.setCreatorName(actor.getName());
            return mapper.save(po);
        }));
    }

    public List<Favorite> list(Long user, Pageable page) {
        return mapper.findByUserIdOrderByIdDesc(user, page).stream().map(this::domain).toList();
    }

    public void remove(Long user, Long product) { mapper.deleteByUserIdAndProductId(user, product); }
}
