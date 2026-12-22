package cn.vintage.goods.mapper.jpa;

import cn.vintage.goods.mapper.po.CategoryPo;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface CategoryPoMapper extends JpaRepository<CategoryPo,Long> {
    List<CategoryPo> findByDeletedOrderBySortOrderAscIdAsc(int deleted);
    boolean existsByPidAndDeleted(Long pid, int deleted);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CategoryPo c where c.id=:id and c.deleted=0")
    Optional<CategoryPo> lock(@Param("id") Long id);
}
