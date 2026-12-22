package cn.vintage.user.dao.bo;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.user.dao.AddressDao;
import cn.vintage.user.dao.openfeign.RegionDao;
import cn.vintage.user.dao.openfeign.dto.RegionDto;
import lombok.Builder;
import lombok.AllArgsConstructor;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

@Getter
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class Address implements Serializable {
    @Setter
    private Long id;
    private Long userId;
    private Long regionId;
    private String regionName;
    private String addressDetail;
    private String consignee;
    private String mobile;
    private boolean defaultAddress;
    private boolean deleted;
    private Long creatorId;
    private String creatorName;
    private Long modifierId;
    private String modifierName;
    private LocalDateTime gmtCreate;
    private LocalDateTime gmtModified;

    @JsonIgnore
    @Getter(AccessLevel.NONE)
    private transient AddressDao dao;
    @JsonIgnore
    @Getter(AccessLevel.NONE)
    private transient RegionDao regions;

    public Address(UserDto owner, RegionDto region, String detail, String consignee, String mobile) {
        userId = owner.getId();
        creatorId = owner.getId();
        creatorName = owner.getName();
        setDetails(region, detail, consignee, mobile);
    }

    public static void checkLimit(long count) {
        if (count >= 20) throw new BusinessException(ReturnNo.ADDRESS_OUTLIMIT);
    }

    public void attach(AddressDao dao, RegionDao regions) {
        this.dao = dao;
        this.regions = regions;
    }

    public String getRegionName() {
        if (regionName == null || regionName.isBlank()) {
            return regions.findById(regionId).fullName();
        }
        return regionName;
    }

    public void checkOwner(Long ownerId) {
        if (!userId.equals(ownerId)) throw new BusinessException(ReturnNo.AUTH_NO_RIGHT);
    }

    private void setDetails(RegionDto region, String detail, String consignee, String mobile) {
        regionId = region.id();
        regionName = region.fullName();
        addressDetail = detail;
        this.consignee = consignee;
        this.mobile = mobile;
    }

    public void update(RegionDto region, String detail, String consignee, String mobile, UserDto actor) {
        setDetails(region, detail, consignee, mobile);
        save(actor);
    }

    public void setAsDefault(UserDto actor) {
        dao.clearOtherDefaults(userId, id, actor);
        defaultAddress = true;
        save(actor);
    }

    public void delete(UserDto actor) {
        deleted = true;
        defaultAddress = false;
        save(actor);
    }

    private void save(UserDto actor) {
        modifierId = actor.getId();
        modifierName = actor.getName();
        dao.save(this);
    }
}
