package cn.vintage.goods.dao.bo;

import cn.vintage.goods.dao.CategoryDao;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.*;

@Getter @Setter @NoArgsConstructor
public class Category {
    private Long id;
    private String name;
    private Long pid;
    private Integer sortOrder;
    @JsonIgnore private Category parent;
    @JsonIgnore private CategoryDao categoryDao;

    @JsonIgnore
    public Category getParent() {
        if (pid >= 0 && parent == null) parent = categoryDao.findById(pid);
        return parent;
    }
}
