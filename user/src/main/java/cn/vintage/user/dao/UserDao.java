package cn.vintage.user.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.util.RedisUtil;
import cn.vintage.user.dao.bo.User;
import cn.vintage.user.mapper.jpa.UserPoMapper;
import cn.vintage.user.mapper.po.UserPo;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.beans.BeanUtils;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class UserDao {
    private static final String KEY = "vintage:user:profile:%d";
    private static final long TIMEOUT = 1800L;

    private final UserPoMapper userPoMapper;
    private final RedisUtil redisUtil;

    public User findProfileById(Long id) {
        String key = String.format(KEY, id);
        if (redisUtil.get(key) instanceof User cached) {
            return cached;
        }
        User user = profileFields(requireActive(id)).build();
        redisUtil.set(key, user, TIMEOUT);
        return user;
    }

    public User findById(Long id) {
        return fromPo(requireActive(id));
    }

    private UserPo requireActive(Long id) {
        return userPoMapper.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, "用户不存在"));
    }

    public User findForUpdate(Long id) {
        UserPo po = userPoMapper.findForUpdateById(id)
                .orElseThrow(() -> new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, "用户不存在"));
        return fromPo(po);
    }

    @Transactional
    public void initializeSeedAdmin(String password) {
        userPoMapper.findForUpdateById(1L).map(this::fromPo)
                .ifPresent(admin -> admin.initializeSeedAdmin(password));
    }

    public User findByUsername(String username) {
        UserPo po = userPoMapper.findByUsernameAndDeletedFalse(username)
                .orElseThrow(() -> new BusinessException(ReturnNo.AUTH_INVALID_ACCOUNT));
        return fromPo(po);
    }

    public void insert(User user) {
        user.hashInitialPassword();
        try {
            UserPo saved = userPoMapper.saveAndFlush(toPo(user));
            user.setId(saved.getId());
            user.attach(this);
        } catch (DataIntegrityViolationException ex) {
            throw duplicate(ex);
        }
    }

    public void save(User user) {
        try {
            userPoMapper.saveAndFlush(toPo(user));
        } catch (DataIntegrityViolationException ex) {
            throw duplicate(ex);
        }
        evictCache(user.getId());
    }

    public List<User> retrieveUsers(int page, int pageSize, Integer status, String keyword) {
        String trimmed = (keyword == null || keyword.isBlank()) ? null : keyword.strip();
        return userPoMapper.retrieveUsers(status, trimmed, PageRequest.of(page - 1, pageSize))
                .getContent().stream()
                .map(this::fromPo)
                .toList();
    }

    private void evictCache(Long id) {
        String key = String.format(KEY, id);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    redisUtil.del(key);
                }
            });
        } else {
            redisUtil.del(key);
        }
    }

    private RuntimeException duplicate(DataIntegrityViolationException ex) {
        if (ex.getCause() instanceof ConstraintViolationException cve) {
            String key = String.valueOf(cve.getConstraintName());
            if (key.contains("uk_username")) return new BusinessException(ReturnNo.CUSTOMER_NAMEEXIST);
            if (key.contains("uk_mobile")) return new BusinessException(ReturnNo.CUSTOMER_MOBILEEXIST);
            if (key.contains("uk_campus_id")) return new BusinessException(ReturnNo.FIELD_NOTVALID, "校园标识已被注册");
        }
        return ex;
    }

    private User fromPo(UserPo po) {
        return profileFields(po).password(po.getPassword()).dao(this).build();
    }

    private User.UserBuilder profileFields(UserPo po) {
        return User.builder()
                .id(po.getId())
                .username(po.getUsername())
                .nickname(po.getNickname())
                .avatar(po.getAvatar())
                .mobile(po.getMobile())
                .campusId(po.getCampusId())
                .role(po.getRole())
                .status(po.getStatus())
                .point(po.getPoint())
                .deleted(po.isDeleted())
                .creatorId(po.getCreatorId())
                .creatorName(po.getCreatorName())
                .modifierId(po.getModifierId())
                .gmtCreate(po.getGmtCreate())
                .gmtModified(po.getGmtModified())
                .modifierName(po.getModifierName());
    }

    private UserPo toPo(User bo) {
        UserPo po = new UserPo();
        BeanUtils.copyProperties(bo, po, "gmtCreate", "gmtModified");
        return po;
    }
}
