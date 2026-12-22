package cn.vintage.goods.mapper.jpa;

import cn.vintage.goods.mapper.po.FavoritePo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import java.util.*;

public interface FavoritePoMapper extends JpaRepository<FavoritePo, Long> {
    Optional<FavoritePo> findByUserIdAndProductId(Long userId, Long productId);
    List<FavoritePo> findByUserIdOrderByIdDesc(Long userId, Pageable page);
    void deleteByUserIdAndProductId(Long userId, Long productId);
}
