package cn.vintage.order.mapper.jpa;

import cn.vintage.order.mapper.po.OrderTask;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Pageable;
import java.time.Instant;
import java.util.*;

public interface OrderTaskMapper extends JpaRepository<OrderTask,String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from OrderTask t where t.taskKey=:key")
    Optional<OrderTask> lock(@Param("key") String key);

    @Query("select t.taskKey from OrderTask t where t.dueAt<=:now order by t.dueAt,t.taskKey")
    List<String> due(@Param("now") Instant now, Pageable page);
}
