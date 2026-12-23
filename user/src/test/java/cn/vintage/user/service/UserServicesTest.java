package cn.vintage.user.service;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.core.util.JwtHelper;
import cn.vintage.user.controller.vo.*;
import cn.vintage.user.dao.*;
import cn.vintage.user.dao.bo.Address;
import cn.vintage.user.dao.bo.Message;
import cn.vintage.user.dao.bo.User;
import cn.vintage.user.dao.openfeign.RegionDao;
import cn.vintage.user.dao.openfeign.dto.RegionDto;
import cn.vintage.user.websocket.MessageNotifier;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserServicesTest {
    private final UserDao users = mock(UserDao.class);
    private final JwtHelper jwt = new JwtHelper();
    private final UserService accounts = new UserService(users, jwt);
    private final UserDto actor = new UserDto(7L, "buyer", 0);
    private final UserDto admin = new UserDto(1L, "admin", 1);

    @Test
    void accountLifecycleUsesStoredHashAndCorrectTokenClaims() {
        User user = new User("buyer", "old password", "Buyer", "13800000001", "C1");
        user.hashInitialPassword();
        user.attach(users);
        ReflectionTestUtils.setField(user, "id", actor.getId());
        when(users.findForUpdate(7L)).thenReturn(user);
        when(users.findByUsername("buyer")).thenReturn(user);
        assertEquals(Integer.valueOf(0), jwt.verifyTokenAndGetClaims(accounts.login(new LoginVo("buyer", "old password")).token()).getUserLevel());
        accounts.updateProfile(actor, new UserModVo("Updated", null, null));
        assertEquals("C1", user.getCampusId());
        assertEquals("Updated", user.getNickname());
        assertEquals(ReturnNo.CUSTOMER_PASSWORDSAME, assertThrows(BusinessException.class,
                () -> accounts.changePassword(actor, new PasswordVo("old password", "old password"))).getErrno());
        accounts.changePassword(actor, new PasswordVo("old password", "new password"));
        assertEquals(ReturnNo.AUTH_INVALID_ACCOUNT, assertThrows(BusinessException.class,
                () -> accounts.login(new LoginVo("buyer", "old password"))).getErrno());
        accounts.ban(admin, 7L);
        assertEquals(ReturnNo.AUTH_USER_FORBIDDEN, assertThrows(BusinessException.class,
                () -> accounts.login(new LoginVo("buyer", "new password"))).getErrno());
        accounts.unban(admin, 7L);
        ReflectionTestUtils.setField(user, "role", 1);
        assertEquals(Integer.valueOf(1), jwt.verifyTokenAndGetClaims(accounts.login(new LoginVo("buyer", "new password")).token()).getUserLevel());
    }

    @Test
    void nonAdminCannotBanOrUnban() {
        User user = new User("buyer", "old password", "Buyer", "13800000001", "C1");
        user.attach(users);
        ReflectionTestUtils.setField(user, "id", actor.getId());
        when(users.findForUpdate(7L)).thenReturn(user);
        assertEquals(ReturnNo.AUTH_NO_RIGHT, assertThrows(BusinessException.class,
                () -> accounts.ban(actor, 7L)).getErrno());
        assertEquals(ReturnNo.AUTH_NO_RIGHT, assertThrows(BusinessException.class,
                () -> accounts.unban(actor, 7L)).getErrno());
        verify(users, never()).save(any());
    }

    @Test
    void addressSnapshotOwnershipAndLimit() {
        var dao = mock(AddressDao.class);
        var regions = mock(RegionDao.class);
        var service = new AddressService(dao, regions);
        var region = new RegionDto(2L, "宿舍区", "主校区/宿舍区");
        var vo = new AddressVo(2L, "3栋", "小陈", "13800000001");
        when(regions.findById(2L)).thenReturn(region);
        assertEquals(region.fullName(), service.create(actor, vo).regionName());
        when(dao.countByUserId(7L)).thenReturn(20L);
        assertEquals(ReturnNo.ADDRESS_OUTLIMIT, assertThrows(BusinessException.class,
                () -> service.create(actor, vo)).getErrno());
        var address = new Address(actor, region, "3栋", "小陈", "13800000001");
        address.attach(dao, regions);
        when(dao.findById(8L)).thenReturn(address);
        assertEquals(ReturnNo.AUTH_NO_RIGHT, assertThrows(BusinessException.class,
                () -> service.delete(admin, 8L)).getErrno());
        assertFalse(address.isDeleted());
        assertEquals(region.fullName(), service.findOwned(7L, 8L).regionName());
        service.delete(actor, 8L);
        assertTrue(address.isDeleted());
        verify(dao).save(address);
    }

    @Test
    void messageListMapsEntries() {
        var dao = mock(MessageDao.class);
        var service = new MessageService(dao, users, mock(MessageNotifier.class));
        var now = java.time.Instant.parse("2026-12-22T10:00:00Z");
        var message = new Message("m1", 7L, 8L, 9L, "7_8_9", "hi", now);
        when(dao.retrieveByUserId(7L)).thenReturn(java.util.List.of(message));

        var list = service.list(7L);

        assertEquals(1, list.size());
        assertEquals("m1", list.get(0).id());
        assertEquals("hi", list.get(0).content());
        assertEquals(now, list.get(0).gmtCreate());
    }

    @Test
    void messagesUseSameSessionInBothDirectionsAndKeepProductsSeparate() {
        var dao = mock(MessageDao.class);
        var notifier = mock(MessageNotifier.class);
        var service = new MessageService(dao, users, notifier);
        var request = new MessageVo(1L, 3L, "你好");
        when(dao.insert(any())).thenAnswer(inv -> {
            Message m = inv.getArgument(0);
            assertEquals("1_7_3", m.sessionId());
            return new Message("saved", m.senderId(), m.receiverId(), m.productId(), m.sessionId(), m.content(), m.gmtCreate());
        });
        var sent = service.send(actor, request);
        assertEquals("saved", sent.id());
        verify(notifier).push(sent);
        verify(users).findById(1L);
        assertEquals("1_7_3", Message.compose(1L, 7L, 3L, "回复").sessionId());
        assertNotEquals("1_7_3", Message.compose(7L, 1L, null, "你好").sessionId());
        assertThrows(BusinessException.class, () -> service.send(actor, new MessageVo(7L, null, "你好")));
        verify(dao, times(1)).insert(any());
    }
}
