package cn.vintage.order.mapper.jpa;

import cn.vintage.order.mapper.po.OrderPo;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface OrderPoMapper extends JpaRepository<OrderPo, Long> {
    Optional<OrderPo> findByOrderSnAndDeletedFalse(String sn);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<OrderPo> findByIdAndDeletedFalse(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from OrderPo o where o.orderSn=:sn and o.deleted=false")
    Optional<OrderPo> lock(@Param("sn") String sn);

    @Query("""
           select o from OrderPo o where o.deleted=false and (:buyer is null or o.buyerId=:buyer)
           and (:seller is null or o.sellerId=:seller) and (:status is null or o.status=:status) order by o.id desc
           """)
    List<OrderPo> list(@Param("buyer") Long buyer, @Param("seller") Long seller,
                       @Param("status") Integer status, Pageable page);
}
