package cn.vintage.user.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.user.dao.bo.Address;
import cn.vintage.user.dao.openfeign.RegionDao;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class AddressDao {
    private final EntityManager em;
    private final UserDao users;
    private final RegionDao regions;

    // 所有地址写操作按用户串行，确保并发新增和切换默认地址时约束仍成立。
    public void lockOwner(Long userId) {
        users.findForUpdate(userId);
    }

    public List<Address> retrieveByUserId(Long userId) {
        var addresses = em.createQuery("""
                select a from Address a where a.userId = :owner and a.deleted = false
                order by a.defaultAddress desc, a.id desc
                """, Address.class).setParameter("owner", userId).getResultList();
        addresses.forEach(a -> a.attach(this, regions));
        return addresses;
    }

    public long countByUserId(Long userId) {
        return em.createQuery("select count(a) from Address a where a.userId = :owner and a.deleted = false", Long.class)
                .setParameter("owner", userId).getSingleResult();
    }

    public Address findById(Long id) {
        Address address = em.find(Address.class, id);
        if (address == null || address.isDeleted()) {
            throw new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, "地址不存在");
        }
        address.attach(this, regions);
        return address;
    }

    public void insert(Address address) {
        em.persist(address);
    }

    public void clearOtherDefaults(Long owner, Long addressId, UserDto actor) {
        em.createQuery("""
                update Address a set a.defaultAddress = false, a.modifierId = :actor, a.modifierName = :name
                where a.userId = :owner and a.id <> :id and a.defaultAddress = true and a.deleted = false
                """).setParameter("actor", actor.getId()).setParameter("name", actor.getName())
                .setParameter("owner", owner).setParameter("id", addressId).executeUpdate();
    }
}
