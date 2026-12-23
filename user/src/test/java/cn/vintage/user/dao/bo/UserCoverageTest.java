package cn.vintage.user.dao.bo;

import cn.vintage.core.model.dto.UserDto;
import cn.vintage.user.dao.UserDao;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserCoverageTest {
    private final Pbkdf2PasswordEncoder encoder = Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();

    @Test
    void initializeSeedAdminIgnoresAccountsThatAreNotSeedAdmin() {
        var dao = mock(UserDao.class);
        var wrongId = User.builder().id(2L).username("admin").role(1).status(1).password("123456").build();
        var wrongName = User.builder().id(1L).username("other").role(1).status(1).password("123456").build();
        var wrongRole = User.builder().id(1L).username("admin").role(0).status(1).password("123456").build();
        for (User user : new User[]{wrongId, wrongName, wrongRole}) {
            user.attach(dao);
            user.initializeSeedAdmin("initial");
            assertEquals("123456", user.getPassword());
        }
        verifyNoInteractions(dao);
    }

    @Test
    void initializeSeedAdminActivatesPendingSeedWithProvidedPassword() {
        var dao = mock(UserDao.class);
        var user = User.builder().id(1L).username("admin").role(1).status(1).password("!").build();
        user.attach(dao);

        user.initializeSeedAdmin("initial-password");

        assertEquals(0, user.getStatus());
        assertTrue(encoder.matches("initial-password", user.getPassword()));
        verify(dao).save(user);
    }

    @Test
    void initializeSeedAdminSkipsPendingSeedWhenInitialPasswordMissing() {
        var dao = mock(UserDao.class);
        var user = User.builder().id(1L).username("admin").role(1).status(1).password("!").build();
        user.attach(dao);

        user.initializeSeedAdmin(null);
        user.initializeSeedAdmin("  ");

        assertEquals(1, user.getStatus());
        assertEquals("!", user.getPassword());
        verifyNoInteractions(dao);
    }

    @Test
    void initializeSeedAdminRehashesLegacyPasswordWithAndWithoutReplacement() {
        var dao = mock(UserDao.class);
        var user = User.builder().id(1L).username("admin").role(1).status(1).password("123456").build();
        user.attach(dao);

        user.initializeSeedAdmin(null);
        assertTrue(encoder.matches("123456", user.getPassword()));
        assertEquals(1, user.getStatus());

        var another = User.builder().id(1L).username("admin").role(1).status(1).password("123456").build();
        another.attach(dao);
        another.initializeSeedAdmin("new-password");
        assertTrue(encoder.matches("new-password", another.getPassword()));

        var blank = User.builder().id(1L).username("admin").role(1).status(1).password("123456").build();
        blank.attach(dao);
        blank.initializeSeedAdmin("  ");
        assertTrue(encoder.matches("123456", blank.getPassword()));
        verify(dao, times(3)).save(any(User.class));
    }

    @Test
    void initializeSeedAdminIgnoresAlreadyHashedPasswords() {
        var dao = mock(UserDao.class);
        var user = User.builder().id(1L).username("admin").role(1).status(1).password("hashed").build();
        user.attach(dao);

        user.initializeSeedAdmin("new-password");

        assertEquals("hashed", user.getPassword());
        verifyNoInteractions(dao);
    }

    @Test
    void updateProfileOverwritesOnlyProvidedFields() {
        var dao = mock(UserDao.class);
        var actor = new UserDto(7L, "buyer", 0);
        var user = User.builder().id(3L).nickname("old-nick").avatar("old-avatar").campusId("OLD")
                .username("u").password("p").build();
        user.attach(dao);

        user.updateProfile(null, null, null, actor);
        assertEquals("old-nick", user.getNickname());
        assertEquals("old-avatar", user.getAvatar());
        assertEquals("OLD", user.getCampusId());

        user.updateProfile("new-nick", "new-avatar", "NEW", actor);
        assertEquals("new-nick", user.getNickname());
        assertEquals("new-avatar", user.getAvatar());
        assertEquals("NEW", user.getCampusId());
        verify(dao, times(2)).save(user);
    }
}
