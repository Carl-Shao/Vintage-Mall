package cn.vintage.user.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.core.util.JwtHelper;
import cn.vintage.core.util.RedisUtil;
import cn.vintage.user.UserTestApplication;
import cn.vintage.user.dao.bo.Address;
import cn.vintage.user.dao.bo.User;
import cn.vintage.user.mapper.jpa.UserPoMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(classes = UserTestApplication.class)
@ActiveProfiles("test")
@Transactional
class UserDaoIntegrationTest {

    @Autowired
    private UserDao users;

    @Autowired
    private AddressDao addresses;

    @Autowired
    private UserPoMapper userMapper;

    @MockBean
    private RedisUtil redis;

    @MockBean
    private cn.vintage.user.dao.openfeign.RegionDao regionFeign;

    @MockBean
    private cn.vintage.user.mapper.mongo.MessagePoMapper messageMapper;

    private User newUser(long id, String username, int role) {
        var user = new User(username, "password-" + username, username, "1380000000" + id, "C" + id);
        org.springframework.test.util.ReflectionTestUtils.setField(user, "role", role);
        return user;
    }

    @Test
    void insertAndFindByUsernameRoundTripsWithHashedPassword() {
        var user = newUser(7L, "buyer", 0);
        users.insert(user);
        assertNotNull(user.getId());

        var loaded = users.findByUsername("buyer");
        assertEquals(user.getId(), loaded.getId());
        assertNotEquals("password-buyer", loaded.getPassword());
        assertEquals(0, loaded.getRole());

        var token = loaded.login("password-buyer", new JwtHelper());
        assertEquals(Integer.valueOf(0), new JwtHelper().verifyTokenAndGetClaims(token).getUserLevel());

        var ex = assertThrows(BusinessException.class, () -> users.findByUsername("ghost"));
        assertEquals(ReturnNo.AUTH_INVALID_ACCOUNT, ex.getErrno());
    }

    @Test
    void adminRoleFlowsIntoLoginTokenLevel() {
        users.insert(newUser(1L, "boss", 1));
        var loaded = users.findByUsername("boss");
        var claims = new JwtHelper().verifyTokenAndGetClaims(loaded.login("password-boss", new JwtHelper()));
        assertEquals(Integer.valueOf(1), claims.getUserLevel());
    }

    @Test
    void profileFromDatabaseCacheMissAndHit() {
        var inserted = newUser(9L, "seller", 0);
        users.insert(inserted);
        var profile = users.findProfileById(inserted.getId());
        assertNull(profile.getPassword());
        assertEquals("seller", profile.getUsername());

        userMapper.deleteAll();
        when(redis.get("vintage:user:profile:" + inserted.getId())).thenReturn(profile);
        assertSame(profile, users.findProfileById(inserted.getId()));
    }

    @Test
    void addressInsertFindAndCount() {
        users.insert(newUser(7L, "buyer", 0));
        var address = Address.builder()
                .userId(7L)
                .regionId(3L)
                .regionName("校区")
                .addressDetail("3栋")
                .consignee("张同学")
                .mobile("12345")
                .build();
        addresses.insert(address);
        assertNotNull(address.getId());

        var loaded = addresses.findById(address.getId());
        assertEquals(Long.valueOf(7L), loaded.getUserId());
        assertEquals("3栋", loaded.getAddressDetail());
        assertEquals(1, addresses.retrieveByUserId(7L).size());
        assertEquals(1L, addresses.countByUserId(7L));
    }
}
