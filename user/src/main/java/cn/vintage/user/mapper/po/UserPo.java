package cn.vintage.user.mapper.po;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;

@Entity
@Table(name = "user_account")
@Data
@NoArgsConstructor
public class UserPo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String username;
    @ToString.Exclude
    private String password;
    private String nickname;
    private String avatar;
    private String mobile;
    private String campusId;
    private Integer role = 0;
    private Integer status = 0;
    private Integer point = 100;
    private boolean deleted;
    private Long creatorId;
    private String creatorName;
    private Long modifierId;
    private String modifierName;
    @Column(insertable = false, updatable = false)
    private LocalDateTime gmtCreate;
    @Column(insertable = false, updatable = false)
    private LocalDateTime gmtModified;
}
