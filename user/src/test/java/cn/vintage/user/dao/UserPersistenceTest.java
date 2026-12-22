package cn.vintage.user.dao;

import cn.vintage.core.model.dto.UserDto;
import cn.vintage.core.util.RedisUtil;
import cn.vintage.user.dao.bo.User;
import cn.vintage.user.dao.openfeign.RegionDao;
import cn.vintage.user.mapper.jpa.AddressPoMapper;
import cn.vintage.user.mapper.jpa.UserPoMapper;
import cn.vintage.user.mapper.po.AddressPo;
import cn.vintage.user.mapper.po.UserPo;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserPersistenceTest {
    private final UserPoMapper mapper = mock(UserPoMapper.class);
    private final RedisUtil redis = mock(RedisUtil.class);
    private final UserDao users = new UserDao(mapper, redis);

    @Test
    void cacheContainsOnlyProfileAndEvictionWaitsForCommit() {
        UserPo po = new UserPo();
        po.setId(7L);
        po.setNickname("before");
        po.setPassword("stored-hash");
        when(mapper.findByIdAndDeletedFalse(7L)).thenReturn(Optional.of(po));
        when(mapper.findForUpdateById(7L)).thenReturn(Optional.of(po));
        User profile = users.findProfileById(7L);
        assertNull(profile.getPassword());
        String key = "vintage:user:profile:7";
        verify(redis).set(key, profile, 1800L);
        when(redis.get(key)).thenReturn(profile);
        assertSame(profile, users.findProfileById(7L));
        verify(mapper, times(1)).findByIdAndDeletedFalse(7L);

        TransactionSynchronizationManager.initSynchronization();
        try {
            users.findForUpdate(7L).updateProfile("after", null, null, new UserDto(7L, "user", 7L, 0));
            var saved = ArgumentCaptor.forClass(UserPo.class);
            verify(mapper).saveAndFlush(saved.capture());
            assertEquals("stored-hash", saved.getValue().getPassword());
            assertEquals("after", saved.getValue().getNickname());
            verify(redis, never()).del(key);
            TransactionSynchronizationManager.getSynchronizations().forEach(sync -> sync.afterCommit());
            verify(redis).del(key);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void seedAdminIsProvisionedOnceAndLegacyHashingPreservesStatus() {
        var encoder = Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();
        UserPo seed = new UserPo();
        seed.setId(1L);
        seed.setUsername("admin");
        seed.setRole(1);
        seed.setStatus(1);
        seed.setPassword("!");
        when(mapper.findForUpdateById(1L)).thenReturn(Optional.of(seed));
        users.initializeSeedAdmin("");
        verify(mapper, never()).saveAndFlush(any());
        users.initializeSeedAdmin("first-password");
        var saved = ArgumentCaptor.forClass(UserPo.class);
        verify(mapper).saveAndFlush(saved.capture());
        UserPo initialized = saved.getValue();
        assertEquals(0, initialized.getStatus());
        assertTrue(encoder.matches("first-password", initialized.getPassword()));
        when(mapper.findForUpdateById(1L)).thenReturn(Optional.of(initialized));
        users.initializeSeedAdmin("second-password");
        verify(mapper, times(1)).saveAndFlush(any());

        seed.setPassword("123456");
        when(mapper.findForUpdateById(1L)).thenReturn(Optional.of(seed));
        users.initializeSeedAdmin("");
        verify(mapper, times(2)).saveAndFlush(saved.capture());
        assertEquals(1, saved.getValue().getStatus());
        assertTrue(encoder.matches("123456", saved.getValue().getPassword()));
    }

    @Test
    void addressBehaviorsPersistBothBooleanFields() {
        var addresses = mock(AddressPoMapper.class);
        var dao = new AddressDao(addresses, users, mock(RegionDao.class));
        var po = new AddressPo();
        po.setId(8L);
        po.setUserId(7L);
        po.setRegionName("校区");
        when(addresses.findByIdAndDeletedFalse(8L)).thenReturn(Optional.of(po));
        var address = dao.findById(8L);
        var actor = new UserDto(7L, "owner", 7L, 0);
        address.setAsDefault(actor);
        address.delete(actor);
        verify(addresses).clearOtherDefaults(7L, 8L, 7L, "owner");
        var saved = ArgumentCaptor.forClass(AddressPo.class);
        verify(addresses, times(2)).saveAndFlush(saved.capture());
        assertTrue(saved.getAllValues().get(0).isDefaultAddress());
        assertFalse(saved.getValue().isDefaultAddress());
        assertTrue(saved.getValue().isDeleted());
        assertEquals("校区", saved.getValue().getRegionName());
    }
}
