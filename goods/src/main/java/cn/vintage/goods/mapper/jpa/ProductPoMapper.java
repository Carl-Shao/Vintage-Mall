package cn.vintage.goods.mapper.jpa;

import cn.vintage.goods.mapper.po.ProductPo;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface ProductPoMapper extends JpaRepository<ProductPo, Long>, JpaSpecificationExecutor<ProductPo> {
    boolean existsByCategoryIdAndDeletedFalse(Long categoryId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ProductPo p where p.id=:id and p.deleted=false")
    Optional<ProductPo> lock(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ProductPo p where p.id=:id")
    Optional<ProductPo> lockIncludingDeleted(@Param("id") Long id);

    @Query("select p.id from ProductPo p where p.id>:after and p.deleted=false order by p.id")
    List<Long> activeIds(@Param("after") long after, Pageable page);
}
