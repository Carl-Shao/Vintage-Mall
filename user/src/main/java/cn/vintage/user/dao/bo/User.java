package cn.vintage.user.dao.bo;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.Constants;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.core.util.JwtHelper;
import cn.vintage.user.dao.UserDao;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;

@Entity(name = "UserAccount")
@Table(name = "user_account")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {
    private static final PasswordEncoder PASSWORDS = Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String username;
    @Getter(AccessLevel.NONE)
    private String password;
    private String nickname;
    private String avatar;
    private String mobile;
    private String campusId;
    private Integer role = 0;
    private Integer status = 0;
    private Integer point = 100;
    private boolean deleted;
    private Long modifierId;
    private String modifierName;

    @Transient
    @Getter(AccessLevel.NONE)
    private UserDao dao;

    public User(String username, String password, String nickname, String mobile, String campusId) {
        this.username = username;
        this.password = password;
        this.nickname = nickname;
        this.mobile = mobile;
        this.campusId = campusId;
    }

    public void attach(UserDao dao) {
        this.dao = dao;
    }

    public void hashInitialPassword() {
        password = PASSWORDS.encode(password);
    }

    private void checkPassword(String candidate) {
        if ("!".equals(password) || !PASSWORDS.matches(candidate, password)) {
            throw new BusinessException(ReturnNo.AUTH_INVALID_ACCOUNT);
        }
    }

    public String login(String candidate, JwtHelper jwtHelper) {
        checkPassword(candidate);
        if (status != 0) {
            throw new BusinessException(ReturnNo.AUTH_USER_FORBIDDEN);
        }
        return jwtHelper.createToken(id, username, role == 1 ? Constants.PLATFORM : id, role, 3600);
    }

    public void updateProfile(String nickname, String avatar, String campusId, UserDto actor) {
        if (nickname != null) this.nickname = nickname;
        if (avatar != null) this.avatar = avatar;
        if (campusId != null) this.campusId = campusId;
        save(actor);
    }

    public void changePassword(String oldPassword, String newPassword, UserDto actor) {
        checkPassword(oldPassword);
        if (oldPassword.equals(newPassword)) {
            throw new BusinessException(ReturnNo.CUSTOMER_PASSWORDSAME);
        }
        password = PASSWORDS.encode(newPassword);
        save(actor);
    }

    public void ban(UserDto admin) {
        changeStatus(1, admin);
    }

    public void unban(UserDto admin) {
        changeStatus(0, admin);
    }

    private void changeStatus(int status, UserDto admin) {
        if (!Constants.PLATFORM.equals(admin.getDepartId())) {
            throw new BusinessException(ReturnNo.AUTH_NO_RIGHT);
        }
        this.status = status;
        save(admin);
    }

    private void save(UserDto actor) {
        modifierId = actor.getId();
        modifierName = actor.getName();
        dao.save(this);
    }
}
