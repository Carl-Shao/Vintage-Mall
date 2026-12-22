package cn.vintage.goods.config;

import cn.vintage.goods.dao.ProductBloomFilter;
import cn.vintage.goods.mapper.jpa.ProductPoMapper;
import cn.vintage.goods.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StartupRunner implements ApplicationRunner {
    private final ProductPoMapper products;
    private final ProductBloomFilter bloom;
    private final CategoryService categories;

    @Override public void run(ApplicationArguments args) {
        long after = 0;
        while (true) {
            var ids = products.activeIds(after, PageRequest.of(0, 1000));
            if (ids.isEmpty()) break;
            ids.forEach(bloom::add);
            after = ids.get(ids.size() - 1);
        }
        bloom.ready();
        categories.getTree();
    }
}
