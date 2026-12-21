package cn.vintage.user.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.user.dao.bo.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class UserDao {
    private final EntityManager em;

    public User findById(Long id) {
        return load(id, LockModeType.NONE);
    }

    public User findForUpdate(Long id) {
        return load(id, LockModeType.PESSIMISTIC_WRITE);
    }

    private User load(Long id, LockModeType lock) {
        User user = em.find(User.class, id, lock);
        if (user == null || user.isDeleted()) {
            throw new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, "用户不存在");
        }
        user.attach(this);
        return user;
    }

    public User findByUsername(String username) {
        return em.createQuery("select u from UserAccount u where u.username = :name and u.deleted = false", User.class)
                .setParameter("name", username).getResultList().stream().findFirst()
                .orElseThrow(() -> new BusinessException(ReturnNo.AUTH_INVALID_ACCOUNT));
    }

    public void insert(User user) {
        user.hashInitialPassword();
        try {
            em.persist(user);
            em.flush();
        } catch (ConstraintViolationException ex) {
            throw duplicate(ex);
        }
    }

    private RuntimeException duplicate(ConstraintViolationException ex) {
        String key = String.valueOf(ex.getConstraintName());
        if (key.contains("uk_username")) return new BusinessException(ReturnNo.CUSTOMER_NAMEEXIST);
        if (key.contains("uk_mobile")) return new BusinessException(ReturnNo.CUSTOMER_MOBILEEXIST);
        if (key.contains("uk_campus_id")) return new BusinessException(ReturnNo.FIELD_NOTVALID, "校园标识已被注册");
        return ex;
    }

    public void save(User user) {
        try {
            em.flush();
        } catch (ConstraintViolationException ex) {
            throw duplicate(ex);
        }
        var cache = em.getEntityManagerFactory().getCache();
        Long id = user.getId();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                cache.evict(User.class, id);
            }
        });
    }

    public List<User> retrieveUsers(int page, int pageSize, Integer status, String keyword) {
        String jpql = "select u from UserAccount u where u.deleted = false";
        if (status != null) jpql += " and u.status = :status";
        boolean search = keyword != null && !keyword.isBlank();
        if (search) jpql += " and (locate(:keyword, u.username) > 0 or locate(:keyword, u.nickname) > 0)";
        TypedQuery<User> query = em.createQuery(jpql + " order by u.id", User.class);
        if (status != null) query.setParameter("status", status);
        if (search) query.setParameter("keyword", keyword.strip());
        long offset = (long) (page - 1) * pageSize;
        if (offset > Integer.MAX_VALUE) return List.of();
        return query.setFirstResult((int) offset).setMaxResults(pageSize).getResultList();
    }
}
