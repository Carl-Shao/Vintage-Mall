package cn.vintage.user.service;

import cn.vintage.core.model.dto.PageDto;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.core.util.JwtHelper;
import cn.vintage.user.controller.vo.*;
import cn.vintage.user.dao.AddressDao;
import cn.vintage.user.dao.UserDao;
import cn.vintage.user.dao.bo.Address;
import cn.vintage.user.dao.bo.User;
import cn.vintage.user.dao.openfeign.RegionDao;
import cn.vintage.user.service.dto.UserInfoDto;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserAndAddressServiceMoreTest {
    private final UserDao users = mock(UserDao.class);
    private final UserService accounts = new UserService(users, new JwtHelper());
    private final UserDto actor = new UserDto(7L, "buyer", 0);

    @Test
    void registerDelegatesToDaoAndMapsInfo() {
        doAnswer(inv -> {
            ((User) inv.getArgument(0)).setId(15L);
            return null;
        }).when(users).insert(any(User.class));
        var info = accounts.register(new RegisterVo("u", "p", "n", "m", "c"));
        assertEquals(Long.valueOf(15L), info.id());
        assertEquals("u", info.username());
        assertEquals(100, info.point());
    }

    @Test
    void publicProfileAndProfileReadStoredUser() {
        var stored = new User("u", "p", "nick", "m", "c");
        stored.setId(3L);
        when(users.findProfileById(3L)).thenReturn(stored);

        var simple = accounts.publicProfile(3L);
        assertEquals(3L, simple.id());
        assertEquals("nick", simple.nickname());
        assertEquals(100, simple.point());

        var info = accounts.profile(3L);
        assertEquals(3L, info.id());
        assertEquals("u", info.username());
        assertEquals("nick", info.nickname());
        assertEquals(100, info.point());
        verify(users, times(2)).findProfileById(3L);
    }

    @Test
    void listMapsUsers() {
        var u = new User("u", "p", "n", "m", "c");
        u.setId(3L);
        when(users.retrieveUsers(1, 10, 0, "kw")).thenReturn(List.of(u));
        PageDto<UserInfoDto> page = accounts.list(1, 10, 0, "kw");
        assertEquals(1, page.getList().size());
        assertEquals("u", page.getList().get(0).username());
        assertEquals(10, page.getPageSize());
    }

    @Test
    void changePasswordDelegates() {
        var user = mock(User.class);
        when(users.findForUpdate(7L)).thenReturn(user);
        accounts.changePassword(actor, new PasswordVo("a", "b"));
        verify(user).changePassword("a", "b", actor);
    }

    @Test
    void addressListUpdateAndDefaultDelegate() {
        var addresses = mock(AddressDao.class);
        var regions = mock(RegionDao.class);
        var service = new AddressService(addresses, regions);
        var region = new cn.vintage.user.dao.openfeign.dto.RegionDto(2L, "宿舍", "主校区/宿舍");
        var bo = new Address(actor, region, "3栋", "小陈", "1");
        bo.setId(8L);
        bo.attach(addresses, regions);
        when(addresses.retrieveByUserId(7L)).thenReturn(List.of(bo));
        assertEquals(1, service.list(7L).size());

        when(regions.findById(2L)).thenReturn(region);
        when(addresses.findById(8L)).thenReturn(bo);
        service.update(actor, 8L, new AddressVo(2L, "4栋", "小陈", "2"));
        assertEquals("4栋", bo.getAddressDetail());
        verify(addresses).lockOwner(7L);
        verify(addresses).save(bo);

        service.setDefault(actor, 8L);
        assertTrue(bo.isDefaultAddress());
        verify(addresses).clearOtherDefaults(7L, 8L, actor);
    }
}
