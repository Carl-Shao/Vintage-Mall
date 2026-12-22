package cn.vintage.user.dao.bo;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.Constants;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.core.util.JwtHelper;
import cn.vintage.user.dao.UserDao;
import lombok.Builder;
import lombok.AllArgsConstructor;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;

import java.io.Serializable;
import java.time.LocalDateTime;

@Getter
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class User implements Serializable {
    private static final PasswordEncoder PASSWORDS = Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();

    @Setter
    private Long id;
    private String username;
    @JsonIgnore
    private String password;
    private String nickname;
    private String avatar;
    private String mobile;
    private String campusId;
    @Builder.Default
    private Integer role = 0;
    @Builder.Default
    private Integer status = 0;
    @Builder.Default
    private Integer point = 100;
    private boolean deleted;
    private Long creatorId;
    private String creatorName;
    private Long modifierId;
    private String modifierName;
    private LocalDateTime gmtCreate;
    private LocalDateTime gmtModified;

    @JsonIgnore
    @Getter(AccessLevel.NONE)
    private transient UserDao dao;

    public User(String username, String password, String nickname, String mobile, String campusId) {
        this();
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

    public void initializeSeedAdmin(String initialPassword) {
        if (!Long.valueOf(1).equals(id) || !"admin".equals(username) || role != 1) return;
        if ("!".equals(password) && status == 1 && initialPassword != null && !initialPassword.isBlank()) {
            password = PASSWORDS.encode(initialPassword);
            status = 0;
        } else if ("123456".equals(password)) {
            // 旧种子保留封禁状态。配置了初始密码时，同时替换旧口令。
            password = PASSWORDS.encode(initialPassword == null || initialPassword.isBlank() ? password : initialPassword);
        } else {
            return;
        }
        dao.save(this);
    }

    private void checkPassword(String candidate) {
        if (password == null || "!".equals(password) || !PASSWORDS.matches(candidate, password)) {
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
