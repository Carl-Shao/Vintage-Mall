package cn.vintage.user.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.util.RedisUtil;
import cn.vintage.user.dao.bo.User;
import cn.vintage.user.mapper.jpa.UserPoMapper;
import cn.vintage.user.mapper.po.UserPo;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserDaoMoreTest {
    private final UserPoMapper mapper = mock(UserPoMapper.class);
    private final RedisUtil redis = mock(RedisUtil.class);
    private final UserDao dao = new UserDao(mapper, redis);

    private UserPo po(long id) {
        var po = new UserPo();
        po.setId(id);
        po.setUsername("u" + id);
        po.setNickname("n" + id);
        po.setRole(0);
        po.setStatus(0);
        po.setPoint(100);
        return po;
    }

    @Test
    void findByIdAndMissing() {
        when(mapper.findByIdAndDeletedFalse(3L)).thenReturn(Optional.of(po(3L)));
        assertEquals("u3", dao.findById(3L).getUsername());
        when(mapper.findByIdAndDeletedFalse(4L)).thenReturn(Optional.empty());
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST,
                assertThrows(BusinessException.class, () -> dao.findById(4L)).getErrno());
    }

    @Test
    void findForUpdateMissing() {
        when(mapper.findForUpdateById(5L)).thenReturn(Optional.empty());
        assertEquals(ReturnNo.RESOURCE_ID_NOTEXIST,
                assertThrows(BusinessException.class, () -> dao.findForUpdate(5L)).getErrno());
    }

    @Test
    void insertAndSaveTranslateUniqueConstraintViolations() {
        var user = new User("dup", "p", "n", "m", "c");
        var exUsername = constraint("uk_username");
        when(mapper.saveAndFlush(any(UserPo.class))).thenThrow(exUsername);
        assertEquals(ReturnNo.CUSTOMER_NAMEEXIST,
                assertThrows(BusinessException.class, () -> dao.insert(user)).getErrno());

        reset(mapper);
        var exMobile = constraint("uk_mobile");
        when(mapper.saveAndFlush(any(UserPo.class))).thenThrow(exMobile);
        assertEquals(ReturnNo.CUSTOMER_MOBILEEXIST,
                assertThrows(BusinessException.class, () -> dao.save(user)).getErrno());

        reset(mapper);
        var exCampus = constraint("uk_campus_id");
        when(mapper.saveAndFlush(any(UserPo.class))).thenThrow(exCampus);
        assertEquals(ReturnNo.FIELD_NOTVALID,
                assertThrows(BusinessException.class, () -> dao.save(user)).getErrno());

        reset(mapper);
        var exOther = constraint("other");
        when(mapper.saveAndFlush(any(UserPo.class))).thenThrow(exOther);
        assertThrows(DataIntegrityViolationException.class, () -> dao.save(user));

        reset(mapper);
        var exPlain = new DataIntegrityViolationException("plain");
        when(mapper.saveAndFlush(any(UserPo.class))).thenThrow(exPlain);
        assertThrows(DataIntegrityViolationException.class, () -> dao.save(user));
    }

    private DataIntegrityViolationException constraint(String name) {
        var cve = mock(ConstraintViolationException.class);
        when(cve.getConstraintName()).thenReturn(name);
        return new DataIntegrityViolationException("dup", cve);
    }

    @Test
    void retrieveUsersTrimsKeywordAndMaps() {
        when(mapper.retrieveUsers(eq(0), eq("kw"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(po(1L))));
        var users = dao.retrieveUsers(1, 10, 0, "  kw  ");
        assertEquals(1, users.size());
        assertEquals("u1", users.get(0).getUsername());

        when(mapper.retrieveUsers(eq(0), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        assertTrue(dao.retrieveUsers(1, 10, 0, " ").isEmpty());
    }
}
