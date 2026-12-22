package cn.vintage.user.mapper.jpa;

import cn.vintage.user.mapper.po.AddressPo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AddressPoMapper extends JpaRepository<AddressPo, Long> {
    List<AddressPo> findByUserIdAndDeletedFalseOrderByDefaultAddressDescIdDesc(Long userId);

    long countByUserIdAndDeletedFalse(Long userId);

    Optional<AddressPo> findByIdAndDeletedFalse(Long id);

    @Modifying
    @Query("""
            update AddressPo a set a.defaultAddress = false, a.modifierId = :actor, a.modifierName = :name
            where a.userId = :owner and a.id <> :id and a.defaultAddress = true and a.deleted = false
            """)
    void clearOtherDefaults(@Param("owner") Long owner,
                            @Param("id") Long id,
                            @Param("actor") Long actor,
                            @Param("name") String name);
}
