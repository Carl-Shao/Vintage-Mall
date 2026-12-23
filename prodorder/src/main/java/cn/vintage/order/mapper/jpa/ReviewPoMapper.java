package cn.vintage.order.mapper.jpa;

import cn.vintage.order.mapper.po.ReviewPo;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReviewPoMapper extends JpaRepository<ReviewPo, Long> {
    boolean existsByOrder_IdAndReviewerRole(Long orderId, byte reviewerRole);

    @Query("""
            select r from ReviewPo r join fetch r.order o
            where r.deleted = false and o.deleted = false
              and ((r.reviewerRole = 1 and o.sellerId = :recipient)
                or (r.reviewerRole = 2 and o.buyerId = :recipient))
            order by r.gmtCreate desc, r.id desc
            """)
    List<ReviewPo> received(@Param("recipient") Long userId, Pageable page);
}
