package cn.vintage.goods.service;

import cn.vintage.core.model.dto.*;
import cn.vintage.goods.dao.*;
import cn.vintage.goods.service.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FavoriteService {
    private final FavoriteDao favorites;
    private final ProductDao products;
    private final FootprintDao footprints;

    @Transactional
    public FavoriteDto add(UserDto actor, Long id) {
        products.lock(id);
        var favorite = favorites.add(actor, id);
        return new FavoriteDto(favorite.id(), id);
    }

    @Transactional
    public void remove(Long user, Long id) { favorites.remove(user, id); }

    public PageDto<FavoriteDto> list(Long user, int page, int size) {
        var data = favorites.list(user, PageRequest.of(page - 1, size)).stream()
                .map(f -> new FavoriteDto(f.id(), f.productId())).toList();
        return new PageDto<>(data, page, size);
    }

    public PageDto<FootprintDto> history(Long user, int page, int size) {
        var data = footprints.list(user, PageRequest.of(page - 1, size)).stream()
                .map(f -> new FootprintDto(f.productId(), f.viewedAt())).toList();
        return new PageDto<>(data, page, size);
    }

    public void forget(Long user, Long id) { footprints.remove(user, id); }
}
