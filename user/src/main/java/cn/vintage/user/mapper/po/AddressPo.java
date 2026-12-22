package cn.vintage.user.mapper.po;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "user_address")
@Data
@NoArgsConstructor
public class AddressPo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    private Long regionId;
    private String regionName;
    private String addressDetail;
    private String consignee;
    private String mobile;
    @Column(name = "is_default")
    private boolean defaultAddress;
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
