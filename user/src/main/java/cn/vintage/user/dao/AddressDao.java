package cn.vintage.user.dao;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import cn.vintage.core.model.dto.UserDto;
import cn.vintage.user.dao.bo.Address;
import cn.vintage.user.dao.openfeign.RegionDao;
import cn.vintage.user.mapper.jpa.AddressPoMapper;
import cn.vintage.user.mapper.po.AddressPo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.beans.BeanUtils;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class AddressDao {
    private final AddressPoMapper addressPoMapper;
    private final UserDao users;
    private final RegionDao regions;

    // 所有地址写操作按用户串行，确保并发新增和切换默认地址时约束仍成立。
    public void lockOwner(Long userId) {
        users.findForUpdate(userId);
    }

    public List<Address> retrieveByUserId(Long userId) {
        return addressPoMapper.findByUserIdAndDeletedFalseOrderByDefaultAddressDescIdDesc(userId)
                .stream()
                .map(this::fromPo)
                .toList();
    }

    public long countByUserId(Long userId) {
        return addressPoMapper.countByUserIdAndDeletedFalse(userId);
    }

    public Address findById(Long id) {
        AddressPo po = addressPoMapper.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, "地址不存在"));
        return fromPo(po);
    }

    public void insert(Address address) {
        AddressPo saved = addressPoMapper.saveAndFlush(toPo(address));
        address.setId(saved.getId());
        address.attach(this, regions);
    }

    public void save(Address address) {
        addressPoMapper.saveAndFlush(toPo(address));
    }

    public void clearOtherDefaults(Long owner, Long addressId, UserDto actor) {
        addressPoMapper.clearOtherDefaults(owner, addressId, actor.getId(), actor.getName());
    }

    private Address fromPo(AddressPo po) {
        return Address.builder()
                .id(po.getId())
                .userId(po.getUserId())
                .regionId(po.getRegionId())
                .regionName(po.getRegionName())
                .addressDetail(po.getAddressDetail())
                .consignee(po.getConsignee())
                .mobile(po.getMobile())
                .defaultAddress(po.isDefaultAddress())
                .deleted(po.isDeleted())
                .creatorId(po.getCreatorId())
                .creatorName(po.getCreatorName())
                .modifierId(po.getModifierId())
                .gmtCreate(po.getGmtCreate())
                .gmtModified(po.getGmtModified())
                .modifierName(po.getModifierName())
                .dao(this)
                .regions(regions)
                .build();
    }

    private AddressPo toPo(Address bo) {
        AddressPo po = new AddressPo();
        BeanUtils.copyProperties(bo, po, "gmtCreate", "gmtModified");
        return po;
    }
}
