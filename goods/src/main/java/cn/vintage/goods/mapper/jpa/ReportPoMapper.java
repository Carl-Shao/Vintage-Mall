package cn.vintage.goods.mapper.jpa;

import cn.vintage.goods.mapper.po.ReportPo;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface ReportPoMapper extends JpaRepository<ReportPo,Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ReportPo r where r.id=:id and r.deleted=false")
    Optional<ReportPo> lock(@Param("id") Long id);
    List<ReportPo> findByDeletedFalseOrderByIdDesc(Pageable page);
}
