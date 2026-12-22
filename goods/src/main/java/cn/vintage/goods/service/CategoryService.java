package cn.vintage.goods.service;

import cn.vintage.core.model.dto.UserDto;
import cn.vintage.goods.controller.vo.CategoryVo;
import cn.vintage.goods.dao.CategoryDao;
import cn.vintage.goods.service.dto.CategoryDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {
    private final CategoryDao categories;

    public List<CategoryDto> getTree() { return categories.tree(); }

    @Transactional
    public CategoryDto save(Long id, CategoryVo vo, UserDto actor) { return categories.save(id, vo, actor); }

    @Transactional
    public void delete(Long id, UserDto actor) { categories.delete(id, actor); }
}
