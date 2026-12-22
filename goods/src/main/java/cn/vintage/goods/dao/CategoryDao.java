package cn.vintage.goods.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.goods.dao.bo.Category;
import cn.vintage.goods.controller.vo.CategoryVo;
import cn.vintage.goods.mapper.jpa.*;
import cn.vintage.goods.mapper.po.CategoryPo;
import cn.vintage.goods.service.dto.CategoryDto;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import java.util.*;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class CategoryDao {
    private final CategoryPoMapper mapper;
    private final ProductPoMapper products;
    private final GoodsCache cache;

    public Category findById(Long id) {
        Category category = cache.get("C" + id, Category.class, () -> {
            CategoryPo po = mapper.findById(id).filter(c -> c.getDeleted() == 0).orElseThrow(this::missing);
            Category bo = new Category();
            BeanUtils.copyProperties(po, bo);
            return bo;
        });
        category.setCategoryDao(this);
        return category;
    }

    public List<CategoryDto> tree() {
        return cache.list("C_TREE", CategoryDto.class, () -> {
            var byParent = mapper.findByDeletedOrderBySortOrderAscIdAsc(0).stream()
                    .collect(Collectors.groupingBy(CategoryPo::getPid));
            return byParent.getOrDefault(0L, List.of()).stream().map(root -> dto(root,
                    byParent.getOrDefault(root.getId(), List.of()).stream().map(c -> dto(c, List.of())).toList())).toList();
        });
    }

    private CategoryDto dto(CategoryPo po, List<CategoryDto> children) {
        return new CategoryDto(po.getId(), po.getName(), po.getPid(), po.getSortOrder(), children);
    }

    private BusinessException missing() {
        return new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, "分类不存在");
    }

    private CategoryPo lock(Long id) {
        return mapper.lock(id).orElseThrow(this::missing);
    }

    public void requireLeaf(Long id) {
        if (lock(id).getPid() <= 0) throw new BusinessException(ReturnNo.FIELD_NOTVALID, "商品必须属于二级分类");
    }

    public CategoryDto save(Long id, CategoryVo vo, UserDto actor) {
        lock(0L); // 分类层级变更按根节点串行化。
        CategoryPo parent = lock(vo.pid());
        if (parent.getPid() > 0 || Objects.equals(id, vo.pid())) {
            throw new BusinessException(ReturnNo.FIELD_NOTVALID, "仅支持两级分类");
        }
        CategoryPo po = id == null ? new CategoryPo() : lock(id);
        if (id != null && !vo.pid().equals(po.getPid())) requireEmpty(id);
        if (id != null && id == 0) throw new BusinessException(ReturnNo.STATENOTALLOW, "不能修改公共父类");
        po.setName(vo.name());
        po.setPid(vo.pid());
        po.setSortOrder(vo.sortOrder());
        po.setDeleted(0);
        if (id == null) {
            po.setCreatorId(actor.getId());
            po.setCreatorName(actor.getName());
        }
        po.setModifierId(actor.getId());
        po.setModifierName(actor.getName());
        mapper.saveAndFlush(po);
        cache.invalidate("C" + po.getId(), "C_TREE");
        return dto(po, List.of());
    }

    private void requireEmpty(Long id) {
        if (mapper.existsByPidAndDeleted(id, 0) || products.existsByCategoryIdAndDeletedFalse(id)) {
            throw new BusinessException(ReturnNo.STATENOTALLOW, "分类仍有关联商品或子分类");
        }
    }

    public void delete(Long id, UserDto actor) {
        if (id == 0) throw new BusinessException(ReturnNo.STATENOTALLOW, "不能删除公共父类");
        lock(0L);
        CategoryPo po = lock(id);
        requireEmpty(id);
        po.setDeleted(1);
        po.setModifierId(actor.getId());
        po.setModifierName(actor.getName());
        cache.invalidate("C" + id, "C_TREE");
    }
}
