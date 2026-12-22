package cn.vintage.user.mapper.jpa;

import cn.vintage.user.mapper.po.UserPo;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserPoMapper extends JpaRepository<UserPo, Long> {
    Optional<UserPo> findByIdAndDeletedFalse(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from UserPo u where u.id = :id and u.deleted = false")
    Optional<UserPo> findForUpdateById(@Param("id") Long id);

    Optional<UserPo> findByUsernameAndDeletedFalse(String username);

    @Query("""
            select u from UserPo u
            where u.deleted = false
              and (:status is null or u.status = :status)
              and (:keyword is null or locate(:keyword, u.username) > 0 or locate(:keyword, u.nickname) > 0)
            order by u.id
            """)
    Page<UserPo> retrieveUsers(@Param("status") Integer status,
                               @Param("keyword") String keyword,
                               Pageable pageable);
}
